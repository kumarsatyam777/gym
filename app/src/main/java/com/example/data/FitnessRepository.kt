package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.core.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FitnessRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before saving data.")

    fun observeProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }

    fun observeMeals(userId: String): Flow<List<MealEntry>> =
        db.collection("users").document(userId).collection("meals")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(150)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    MealEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeWaterLogs(userId: String): Flow<List<WaterLog>> =
        db.collection("users").document(userId).collection("water_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(120)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    WaterLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeWeightLogs(userId: String): Flow<List<WeightLog>> =
        db.collection("users").document(userId).collection("weight_logs")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(90)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    WeightLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    fun observeWorkouts(userId: String): Flow<List<WorkoutLog>> =
        db.collection("users").document(userId).collection("workouts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    WorkoutLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }

    suspend fun createOrUpdateProfile(
        displayName: String,
        email: String,
        role: String,
        age: Int,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        activityLevel: String,
        fitnessGoal: String,
        dietPreference: String,
        dailyBudgetInr: Int,
        proteinTargetG: Int,
        calorieTargetKcal: Int,
        waterTargetMl: Int,
        allergies: String,
        shareNutritionWithGym: Boolean,
        onboardingDone: Boolean,
        gymId: String = "",
        gymName: String = "",
        isExisting: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val safeRole = if (role == "SUPER_ADMIN") "CLIENT" else role
            val docRef = db.collection("users").document(uid)
            val baseMap = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to displayName.trim().take(100).ifEmpty { "Member" },
                "role" to safeRole,
                "age" to age.coerceIn(10, 120),
                "heightCm" to heightCm.coerceIn(80.0, 250.0),
                "currentWeightKg" to currentWeightKg.coerceIn(20.0, 300.0),
                "targetWeightKg" to targetWeightKg.coerceIn(20.0, 300.0),
                "activityLevel" to activityLevel,
                "fitnessGoal" to fitnessGoal,
                "dietPreference" to dietPreference,
                "dailyBudgetInr" to dailyBudgetInr.coerceIn(50, 5000),
                "proteinTargetG" to proteinTargetG.coerceIn(20, 450),
                "calorieTargetKcal" to calorieTargetKcal.coerceIn(800, 8000),
                "waterTargetMl" to waterTargetMl.coerceIn(500, 10000),
                "allergies" to allergies.trim().take(300),
                "shareNutritionWithGym" to shareNutritionWithGym,
                "onboardingDone" to onboardingDone,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (email.isNotBlank()) baseMap["email"] = email.trim().take(160)
            if (gymId.isNotBlank()) baseMap["gymId"] = gymId.take(128)
            if (gymName.isNotBlank()) baseMap["gymName"] = gymName.take(120)

            if (isExisting) {
                baseMap.remove("userId")
                docRef.update(baseMap).await()
            } else {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isExisting) OperationType.UPDATE else OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val payload = fields.toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            db.collection("users").document(uid).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMeal(
        category: String,
        name: String,
        servingLabel: String,
        servings: Double,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        fiberG: Double,
        source: String,
        confidence: String = "",
        ingredients: List<String> = emptyList(),
        favorite: Boolean = false,
        notes: String = "",
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("meals").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "dateKey" to dateKey.take(10),
                "category" to category.takeIf { it in listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK") }.orEmpty().ifEmpty { "LUNCH" },
                "name" to name.trim().take(120).ifEmpty { "Meal" },
                "servingLabel" to servingLabel.trim().take(80).ifEmpty { "1 serving" },
                "servings" to servings.coerceIn(0.1, 50.0),
                "calories" to calories.coerceIn(0, 10000),
                "proteinG" to proteinG.coerceIn(0.0, 500.0),
                "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                "fatG" to fatG.coerceIn(0.0, 500.0),
                "fiberG" to fiberG.coerceIn(0.0, 200.0),
                "source" to source.takeIf { it in listOf("AI_SCAN", "MANUAL", "DATABASE", "FAVORITE") }.orEmpty().ifEmpty { "MANUAL" },
                "confidence" to confidence.trim().take(40),
                "ingredients" to ingredients.take(20).map { it.trim().take(120) },
                "favorite" to favorite,
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMeal(
        mealId: String,
        name: String,
        category: String,
        calories: Int,
        proteinG: Double,
        carbsG: Double,
        fatG: Double,
        favorite: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
        return try {
            require(mealId.isNotBlank())
            docRef.update(
                mapOf(
                    "name" to name.trim().take(120),
                    "category" to category,
                    "calories" to calories.coerceIn(0, 10000),
                    "proteinG" to proteinG.coerceIn(0.0, 500.0),
                    "carbsG" to carbsG.coerceIn(0.0, 1000.0),
                    "fatG" to fatG.coerceIn(0.0, 500.0),
                    "favorite" to favorite,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMeal(mealId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("meals").document(mealId)
        return try {
            require(mealId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addWaterLog(amountMl: Int, containerLabel: String = "Glass"): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("water_logs").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayDateKey(),
                    "amountMl" to amountMl.coerceIn(50, 5000),
                    "containerLabel" to containerLabel.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWaterLog(logId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("water_logs").document(logId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addWeightLog(weightKg: Double, note: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("weight_logs").document()
        return try {
            val safeWeight = weightKg.coerceIn(20.0, 300.0)
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayDateKey(),
                    "weightKg" to safeWeight,
                    "note" to note.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "currentWeightKg" to safeWeight,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addWorkout(
        title: String,
        category: String,
        durationMinutes: Int,
        totalVolumeKg: Int,
        exercises: List<String>,
        notes: String = "",
        completed: Boolean = true
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("workouts").document()
        return try {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to todayDateKey(),
                    "title" to title.trim().take(120).ifEmpty { "Workout" },
                    "category" to category.takeIf { it in listOf("STRENGTH", "HYPERTROPHY", "CARDIO", "MOBILITY", "HIIT") }.orEmpty().ifEmpty { "STRENGTH" },
                    "durationMinutes" to durationMinutes.coerceIn(0, 600),
                    "totalVolumeKg" to totalVolumeKg.coerceIn(0, 500000),
                    "exercises" to exercises.take(25).map { it.trim().take(140) },
                    "completed" to completed,
                    "notes" to notes.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteWorkout(workoutId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("workouts").document(workoutId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logAiUsage(feature: String, modelUsed: String, success: Boolean, gymId: String = ""): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("ai_usage_logs").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "feature" to feature,
                "modelUsed" to modelUsed.take(80),
                "success" to success,
                "dateKey" to todayDateKey(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (gymId.isNotBlank()) payload["gymId"] = gymId.take(128)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun submitSupportTicket(gymName: String, subject: String, body: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("support_tickets").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "subject" to subject.trim().take(120),
                "body" to body.trim().take(1000),
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (gymName.isNotBlank()) payload["gymName"] = gymName.trim().take(120)
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }
}
