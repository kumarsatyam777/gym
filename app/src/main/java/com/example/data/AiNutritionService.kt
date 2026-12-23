package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiNutritionService"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiNutritionService {

    private val foodScanSchema = Schema.obj(
        properties = mapOf(
            "foodName" to Schema.string(description = "Clear name of the identified dish or food"),
            "category" to Schema.enumeration(
                values = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK"),
                description = "Suggested meal category"
            ),
            "servingLabel" to Schema.string(description = "Estimated serving size description, e.g. 1 medium bowl (~250g)"),
            "servings" to Schema.double(description = "Estimated number of servings"),
            "calories" to Schema.integer(description = "Estimated total kilocalories"),
            "proteinG" to Schema.double(description = "Estimated protein in grams"),
            "carbsG" to Schema.double(description = "Estimated carbohydrates in grams"),
            "fatG" to Schema.double(description = "Estimated fat in grams"),
            "fiberG" to Schema.double(description = "Estimated dietary fiber in grams"),
            "confidence" to Schema.enumeration(
                values = listOf("HIGH", "MEDIUM", "LOW"),
                description = "Visual estimation confidence"
            ),
            "notes" to Schema.string(description = "Short transparent note about portion estimate uncertainty"),
            "ingredients" to Schema.array(
                description = "Ingredient-level nutritional breakdown for mixed dishes",
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(),
                        "portion" to Schema.string(),
                        "proteinG" to Schema.double(),
                        "calories" to Schema.integer()
                    )
                )
            )
        )
    )

    private val budgetSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Concise explanation of how options bridge remaining protein within budget"),
            "options" to Schema.array(
                description = "Affordable locally available Indian high-protein food options across LOW, MEDIUM, and HIGH budget tiers",
                items = Schema.obj(
                    properties = mapOf(
                        "tier" to Schema.enumeration(values = listOf("LOW", "MEDIUM", "HIGH")),
                        "foodName" to Schema.string(),
                        "portion" to Schema.string(),
                        "proteinG" to Schema.double(),
                        "calories" to Schema.integer(),
                        "estimatedCostInr" to Schema.integer(description = "Approximate INR cost estimate"),
                        "prepMethod" to Schema.string(),
                        "budgetAlternative" to Schema.string()
                    )
                )
            )
        )
    )

    private fun createFoodModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = foodScanSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are a careful sports nutrition vision assistant specializing in Indian and global foods. " +
                        "Identify food honestly, estimate realistic portions and macronutrients, never invent fake precision, " +
                        "and note visual uncertainty transparently. If the image does not clearly contain food, mark confidence LOW and state that clearly in notes."
                )
            }
        )

    private fun createBudgetModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = budgetSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are a practical Indian nutrition coach. Recommend safe, affordable whole-food options " +
                        "(like soya chunks, eggs, milk, curd, paneer, dal, chickpeas, peanuts, sattu, chicken, fish) " +
                        "strictly respecting dietary preferences and allergies. Do not recommend supplements as compulsory. " +
                        "Always label INR prices as approximate estimates. Provide 2 options each for LOW, MEDIUM, and HIGH budget tiers."
                )
            }
        )

    private val primaryFoodModel by lazy { createFoodModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW) }
    private val fallbackFoodModel by lazy { createFoodModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL) }
    private val primaryBudgetModel by lazy { createBudgetModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW) }
    private val fallbackBudgetModel by lazy { createBudgetModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL) }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL_NAME) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient error; switching to fallback", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL_NAME) }
    }

    suspend fun analyzeFoodImage(bitmap: Bitmap): FoodAnalysisResult {
        val scaled = scaleBitmapSafely(bitmap, maxSide = 1024)
        val prompt = content {
            image(scaled)
            text(
                "Analyze this food photo. Identify the dish, break down visible ingredients (especially Indian mixed meals like dal, rice, paneer, roti, eggs, soya, curd, chicken, fruits), " +
                    "estimate serving size, calories, protein, carbs, fat, fiber, and honesty confidence."
            )
        }
        return runWithFallback(primaryFoodModel, fallbackFoodModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val raw = buffer.toString()
            if (raw.isBlank()) throw IllegalStateException("AI returned an empty analysis.")
            val json = JSONObject(raw)
            val ingArr = json.optJSONArray("ingredients")
            val ingredients = buildList {
                if (ingArr != null) {
                    for (i in 0 until ingArr.length()) {
                        val obj = ingArr.optJSONObject(i) ?: continue
                        add(
                            FoodIngredientEstimate(
                                name = obj.optString("name", "Item"),
                                portion = obj.optString("portion", "est."),
                                proteinG = obj.optDouble("proteinG", 0.0),
                                calories = obj.optInt("calories", 0)
                            )
                        )
                    }
                }
            }
            FoodAnalysisResult(
                foodName = json.optString("foodName", "Estimated Meal"),
                category = json.optString("category", "LUNCH"),
                servingLabel = json.optString("servingLabel", "1 serving"),
                servings = json.optDouble("servings", 1.0).coerceAtLeast(0.25),
                calories = json.optInt("calories", 0).coerceAtLeast(0),
                proteinG = json.optDouble("proteinG", 0.0).coerceAtLeast(0.0),
                carbsG = json.optDouble("carbsG", 0.0).coerceAtLeast(0.0),
                fatG = json.optDouble("fatG", 0.0).coerceAtLeast(0.0),
                fiberG = json.optDouble("fiberG", 0.0).coerceAtLeast(0.0),
                confidence = json.optString("confidence", "MEDIUM"),
                notes = json.optString("notes", "Values are visual estimates; adjust portions as needed."),
                ingredients = ingredients,
                modelUsed = modelName
            )
        }
    }

    suspend fun getBudgetRecommendations(
        proteinTargetG: Int,
        proteinConsumedG: Double,
        dietPreference: String,
        dailyBudgetInr: Int,
        allergies: String,
        fitnessGoal: String
    ): BudgetRecommendationResult {
        val remaining = (proteinTargetG - proteinConsumedG).coerceAtLeast(0.0)
        val prompt = buildString {
            appendLine("Daily protein target: ${proteinTargetG}g")
            appendLine("Protein consumed so far today: ${"%.1f".format(proteinConsumedG)}g")
            appendLine("Remaining protein target: ${"%.1f".format(remaining)}g")
            appendLine("Diet preference: $dietPreference")
            appendLine("Daily food budget: INR $dailyBudgetInr")
            appendLine("Fitness goal: $fitnessGoal")
            appendLine("Allergies / restrictions: ${allergies.ifBlank { "None" }}")
            appendLine("Recommend practical Indian food combinations across LOW, MEDIUM, and HIGH budget tiers (2 per tier = 6 options) that help cover the remaining protein safely.")
        }
        return runWithFallback(primaryBudgetModel, fallbackBudgetModel) { model, modelName ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            val raw = buffer.toString()
            if (raw.isBlank()) throw IllegalStateException("AI returned an empty recommendation.")
            val json = JSONObject(raw)
            val arr = json.optJSONArray("options")
            val options = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            BudgetFoodOption(
                                tier = obj.optString("tier", "LOW"),
                                foodName = obj.optString("foodName", "Protein Food"),
                                portion = obj.optString("portion", "1 serving"),
                                proteinG = obj.optDouble("proteinG", 0.0),
                                calories = obj.optInt("calories", 0),
                                estimatedCostInr = obj.optInt("estimatedCostInr", 0),
                                prepMethod = obj.optString("prepMethod", "Simple home preparation"),
                                budgetAlternative = obj.optString("budgetAlternative", "Roasted chana or soya chunks")
                            )
                        )
                    }
                }
            }
            BudgetRecommendationResult(
                summary = json.optString("summary", "Estimated Indian whole-food options tailored to your remaining protein target."),
                options = options,
                modelUsed = modelName
            )
        }
    }

    private fun scaleBitmapSafely(src: Bitmap, maxSide: Int): Bitmap {
        val w = src.width
        val h = src.height
        val largest = maxOf(w, h)
        if (largest <= maxSide) return src
        val ratio = maxSide.toFloat() / largest.toFloat()
        return Bitmap.createScaledBitmap(
            src,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true
        )
    }
}
