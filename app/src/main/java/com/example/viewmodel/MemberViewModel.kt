package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.dateKeyOffsetDays
import com.example.core.friendlyFirestoreMessage
import com.example.core.todayDateKey
import com.example.data.AiNutritionService
import com.example.data.Announcement
import com.example.data.BudgetRecommendationResult
import com.example.data.FitnessRepository
import com.example.data.FoodAnalysisResult
import com.example.data.Gym
import com.example.data.GymMember
import com.example.data.GymRepository
import com.example.data.MealEntry
import com.example.data.PaymentRecord
import com.example.data.PreviewSeedData
import com.example.data.ReminderRecord
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WaterLog
import com.example.data.WeightLog
import com.example.data.WorkoutLog
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class DayNutritionSummary(
    val dateKey: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val mealsCount: Int
)

data class ClientGymBundle(
    val gym: Gym? = null,
    val membership: GymMember? = null,
    val payments: List<PaymentRecord> = emptyList(),
    val announcements: List<Announcement> = emptyList(),
    val reminders: List<ReminderRecord> = emptyList()
)

@OptIn(ExperimentalCoroutinesApi::class)
class MemberViewModel(
    private val fitnessRepo: FitnessRepository,
    private val gymRepo: GymRepository,
    private val aiService: AiNutritionService,
    private val currentUserId: String,
    private val userEmail: String,
    val isPreviewMode: Boolean = false
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _scanState = MutableStateFlow<UiState<FoodAnalysisResult>>(UiState.Idle)
    val scanState: StateFlow<UiState<FoodAnalysisResult>> = _scanState.asStateFlow()

    private val _budgetState = MutableStateFlow<UiState<BudgetRecommendationResult>>(UiState.Idle)
    val budgetState: StateFlow<UiState<BudgetRecommendationResult>> = _budgetState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // In-memory backing stores used ONLY in preview mode
    private val previewProfile = MutableStateFlow(PreviewSeedData.profile())
    private val previewMeals = MutableStateFlow(PreviewSeedData.meals())
    private val previewWater = MutableStateFlow(PreviewSeedData.waterLogs())
    private val previewWeight = MutableStateFlow(PreviewSeedData.weightLogs())
    private val previewWorkouts = MutableStateFlow(PreviewSeedData.workouts())
    private val previewGymBundle = MutableStateFlow(
        ClientGymBundle(
            gym = PreviewSeedData.gym(),
            membership = PreviewSeedData.members().first(),
            payments = PreviewSeedData.payments().filter { it.linkedUserId == PreviewSeedData.PREVIEW_UID },
            announcements = PreviewSeedData.announcements(),
            reminders = emptyList()
        )
    )

    val profileState: StateFlow<UiState<UserProfile?>> = if (isPreviewMode) {
        previewProfile.map<UserProfile, UiState<UserProfile?>> { UiState.Success(it) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(previewProfile.value))
    } else {
        fitnessRepo.observeProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing profile", fsError ?: error)
                emit(UiState.Error(friendlyFirestoreMessage(fsError ?: error, "Unable to load profile.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
    }

    val meals: StateFlow<List<MealEntry>> = if (isPreviewMode) {
        previewMeals.asStateFlow()
    } else {
        fitnessRepo.observeMeals(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing meals", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val waterLogs: StateFlow<List<WaterLog>> = if (isPreviewMode) {
        previewWater.asStateFlow()
    } else {
        fitnessRepo.observeWaterLogs(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing water logs", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val weightLogs: StateFlow<List<WeightLog>> = if (isPreviewMode) {
        previewWeight.asStateFlow()
    } else {
        fitnessRepo.observeWeightLogs(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing weight logs", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val workouts: StateFlow<List<WorkoutLog>> = if (isPreviewMode) {
        previewWorkouts.asStateFlow()
    } else {
        fitnessRepo.observeWorkouts(currentUserId)
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                Log.w(TAG, "Error observing workouts", fsError ?: error)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val linkedGymBundle: StateFlow<ClientGymBundle> = if (isPreviewMode) {
        previewGymBundle.asStateFlow()
    } else {
        profileState
            .flatMapLatest { state ->
                val gymId = (state as? UiState.Success)?.data?.gymId.orEmpty()
                if (gymId.isBlank()) {
                    flowOf(ClientGymBundle())
                } else {
                    combine(
                        gymRepo.observeGymById(gymId).catch { e ->
                            if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                            emit(null)
                        },
                        gymRepo.observeClientMembership(gymId, currentUserId).catch { e ->
                            if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                            emit(emptyList())
                        },
                        gymRepo.observeClientPayments(gymId, currentUserId).catch { e ->
                            if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                            emit(emptyList())
                        },
                        gymRepo.observeGymAnnouncements(gymId).catch { e ->
                            if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                            emit(emptyList())
                        },
                        gymRepo.observeClientReminders(gymId, currentUserId).catch { e ->
                            if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                            emit(emptyList())
                        }
                    ) { gym, mems, pays, anns, rems ->
                        ClientGymBundle(
                            gym = gym,
                            membership = mems.firstOrNull(),
                            payments = pays.sortedByDescending { it.dateKey },
                            announcements = anns.sortedByDescending { it.createdAt?.seconds ?: 0L },
                            reminders = rems.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        )
                    }
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ClientGymBundle())
    }

    val todaySummary: StateFlow<DayNutritionSummary> = combine(meals, _selectedDateKey) { list, date ->
        summarizeForDate(list, date)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        DayNutritionSummary(todayDateKey(), 0, 0.0, 0.0, 0.0, 0.0, 0)
    )

    val last7DaysSummaries: StateFlow<List<DayNutritionSummary>> = meals.map { list ->
        (6 downTo 0).map { offset ->
            summarizeForDate(list, dateKeyOffsetDays(-offset))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val last30DaysAvgProtein: StateFlow<Double> = meals.map { list ->
        val keys = (29 downTo 0).map { dateKeyOffsetDays(-it) }.toSet()
        val byDay = list.filter { it.dateKey in keys }.groupBy { it.dateKey }
        if (byDay.isEmpty()) 0.0 else byDay.values.sumOf { dayMeals -> dayMeals.sumOf { it.proteinG } } / byDay.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0.0)

    val todayWaterMl: StateFlow<Int> = combine(waterLogs, _selectedDateKey) { logs, date ->
        logs.filter { it.dateKey == date }.sumOf { it.amountMl.toInt() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private fun summarizeForDate(list: List<MealEntry>, dateKey: String): DayNutritionSummary {
        val dayMeals = list.filter { it.dateKey == dateKey }
        return DayNutritionSummary(
            dateKey = dateKey,
            calories = dayMeals.sumOf { it.calories.toInt() },
            proteinG = dayMeals.sumOf { it.proteinG },
            carbsG = dayMeals.sumOf { it.carbsG },
            fatG = dayMeals.sumOf { it.fatG },
            fiberG = dayMeals.sumOf { it.fiberG },
            mealsCount = dayMeals.size
        )
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearScanState() {
        _scanState.value = UiState.Idle
    }

    fun saveProfile(
        displayName: String,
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
        joinCode: String = "",
        isExisting: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (isPreviewMode) {
            previewProfile.value = previewProfile.value.copy(
                displayName = displayName.ifBlank { previewProfile.value.displayName },
                role = role,
                age = age.toLong(),
                heightCm = heightCm,
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg,
                activityLevel = activityLevel,
                fitnessGoal = fitnessGoal,
                dietPreference = dietPreference,
                dailyBudgetInr = dailyBudgetInr.toLong(),
                proteinTargetG = proteinTargetG.toLong(),
                calorieTargetKcal = calorieTargetKcal.toLong(),
                waterTargetMl = waterTargetMl.toLong(),
                allergies = allergies,
                shareNutritionWithGym = shareNutritionWithGym,
                onboardingDone = true
            )
            _toastMessage.value = "Profile updated (preview mode)."
            onComplete()
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val currentGymId = (profileState.value as? UiState.Success)?.data?.gymId.orEmpty()
            val currentGymName = (profileState.value as? UiState.Success)?.data?.gymName.orEmpty()
            val res = fitnessRepo.createOrUpdateProfile(
                displayName = displayName,
                email = userEmail,
                role = role,
                age = age,
                heightCm = heightCm,
                currentWeightKg = currentWeightKg,
                targetWeightKg = targetWeightKg,
                activityLevel = activityLevel,
                fitnessGoal = fitnessGoal,
                dietPreference = dietPreference,
                dailyBudgetInr = dailyBudgetInr,
                proteinTargetG = proteinTargetG,
                calorieTargetKcal = calorieTargetKcal,
                waterTargetMl = waterTargetMl,
                allergies = allergies,
                shareNutritionWithGym = shareNutritionWithGym,
                onboardingDone = true,
                gymId = currentGymId,
                gymName = currentGymName,
                isExisting = isExisting
            )
            if (res.isSuccess && joinCode.isNotBlank()) {
                val joinRes = gymRepo.joinGymByCode(joinCode, displayName, userEmail)
                if (joinRes.isFailure) {
                    _toastMessage.value = joinRes.exceptionOrNull()?.message ?: "Profile saved, but gym code not found."
                } else {
                    _toastMessage.value = "Linked to ${joinRes.getOrNull()?.gymName ?: "gym"}!"
                }
            } else if (res.isSuccess) {
                _toastMessage.value = "Profile saved."
            } else {
                _toastMessage.value = friendlyFirestoreMessage(res.exceptionOrNull()!!, "Could not save profile.")
            }
            _isBusy.value = false
            if (res.isSuccess) onComplete()
        }
    }

    fun joinGym(code: String) {
        if (isPreviewMode) {
            _toastMessage.value = "Already viewing preview gym Ironleaf Fitness. Sign in to link your real gym."
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = gymRepo.joinGymByCode(code, profile.displayName, profile.email.ifBlank { userEmail })
            _toastMessage.value = if (res.isSuccess) {
                "Connected to ${res.getOrNull()?.gymName ?: "gym"}!"
            } else {
                res.exceptionOrNull()?.message ?: "Could not connect to gym."
            }
            _isBusy.value = false
        }
    }

    fun toggleConsentShareNutrition(share: Boolean) {
        if (isPreviewMode) {
            previewProfile.value = previewProfile.value.copy(shareNutritionWithGym = share)
            _toastMessage.value = if (share) "Nutrition sharing enabled (preview)." else "Nutrition set to private (preview)."
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.updateProfileFields(mapOf("shareNutritionWithGym" to share))
            _toastMessage.value = if (res.isSuccess) {
                if (share) "Nutrition sharing enabled with your gym." else "Nutrition records set to private."
            } else {
                "Failed to update privacy setting."
            }
        }
    }

    fun analyzeFoodBitmap(bitmap: Bitmap) {
        val gymId = (profileState.value as? UiState.Success)?.data?.gymId.orEmpty()
        viewModelScope.launch {
            _scanState.value = UiState.Loading
            try {
                val result = aiService.analyzeFoodImage(bitmap)
                _scanState.value = UiState.Success(result)
                if (!isPreviewMode) fitnessRepo.logAiUsage("FOOD_SCAN", result.modelUsed, true, gymId)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI food scan timed out", e)
                _scanState.value = UiState.Error("Analysis timed out. Check connection and try again or log manually.")
                if (!isPreviewMode) fitnessRepo.logAiUsage("FOOD_SCAN", "timeout", false, gymId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI food scan failed", e)
                val msg = when {
                    "403" in e.message.orEmpty() || "app check" in e.message.orEmpty().lowercase() ->
                        "AI verification unavailable (App Check). Please retry or log manually."
                    "quota" in e.message.orEmpty().lowercase() || "429" in e.message.orEmpty() ->
                        "AI quota reached temporarily. Please try manual food search."
                    else -> e.localizedMessage ?: "Could not analyze this photo. Retake in good lighting or enter manually."
                }
                _scanState.value = UiState.Error(msg)
                if (!isPreviewMode) fitnessRepo.logAiUsage("FOOD_SCAN", "error", false, gymId)
            }
        }
    }

    fun fetchBudgetRecommendations(customBudgetInr: Int? = null, customDiet: String? = null) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val consumed = todaySummary.value.proteinG
        val budget = customBudgetInr ?: profile.dailyBudgetInr.toInt()
        val diet = customDiet ?: profile.dietPreference
        viewModelScope.launch {
            _budgetState.value = UiState.Loading
            try {
                val result = aiService.getBudgetRecommendations(
                    proteinTargetG = profile.proteinTargetG.toInt(),
                    proteinConsumedG = consumed,
                    dietPreference = diet,
                    dailyBudgetInr = budget,
                    allergies = profile.allergies,
                    fitnessGoal = profile.fitnessGoal
                )
                _budgetState.value = UiState.Success(result)
                if (!isPreviewMode) fitnessRepo.logAiUsage("MEAL_RECOMMEND", result.modelUsed, true, profile.gymId)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Budget recommendations timed out", e)
                _budgetState.value = UiState.Error("Request timed out. Please try again.")
                if (!isPreviewMode) fitnessRepo.logAiUsage("MEAL_RECOMMEND", "timeout", false, profile.gymId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Budget recommendations failed", e)
                _budgetState.value = UiState.Error(
                    e.localizedMessage ?: "Could not load AI recommendations right now."
                )
                if (!isPreviewMode) fitnessRepo.logAiUsage("MEAL_RECOMMEND", "error", false, profile.gymId)
            }
        }
    }

    fun logMeal(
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
        notes: String = ""
    ) {
        if (isPreviewMode) {
            val entry = MealEntry(
                id = "pm_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                dateKey = _selectedDateKey.value,
                category = category,
                name = name,
                servingLabel = servingLabel,
                servings = servings,
                calories = calories.toLong(),
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                source = source,
                confidence = confidence,
                ingredients = ingredients,
                favorite = favorite,
                notes = notes,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            previewMeals.value = listOf(entry) + previewMeals.value
            _toastMessage.value = "Added $name (preview)."
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.addMeal(
                category = category,
                name = name,
                servingLabel = servingLabel,
                servings = servings,
                calories = calories,
                proteinG = proteinG,
                carbsG = carbsG,
                fatG = fatG,
                fiberG = fiberG,
                source = source,
                confidence = confidence,
                ingredients = ingredients,
                favorite = favorite,
                notes = notes,
                dateKey = _selectedDateKey.value
            )
            _toastMessage.value = if (res.isSuccess) "Added $name to food diary." else "Failed to log meal."
        }
    }

    fun toggleFavoriteMeal(meal: MealEntry) {
        if (isPreviewMode) {
            previewMeals.value = previewMeals.value.map {
                if (it.id == meal.id) it.copy(favorite = !it.favorite) else it
            }
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.updateMeal(
                mealId = meal.id,
                name = meal.name,
                category = meal.category,
                calories = meal.calories.toInt(),
                proteinG = meal.proteinG,
                carbsG = meal.carbsG,
                fatG = meal.fatG,
                favorite = !meal.favorite
            )
            if (res.isFailure) _toastMessage.value = "Could not update meal."
        }
    }

    fun deleteMeal(mealId: String) {
        if (isPreviewMode) {
            previewMeals.value = previewMeals.value.filterNot { it.id == mealId }
            _toastMessage.value = "Meal removed (preview)."
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.deleteMeal(mealId)
            _toastMessage.value = if (res.isSuccess) "Meal removed." else "Could not remove meal."
        }
    }

    fun addWater(amountMl: Int, label: String = "Glass") {
        if (isPreviewMode) {
            val entry = WaterLog(
                id = "pw_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                dateKey = _selectedDateKey.value,
                amountMl = amountMl.toLong(),
                containerLabel = label,
                createdAt = Timestamp.now()
            )
            previewWater.value = listOf(entry) + previewWater.value
            _toastMessage.value = "+${amountMl}ml logged (preview)."
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.addWaterLog(amountMl, label)
            _toastMessage.value = if (res.isSuccess) "+${amountMl}ml logged." else "Could not log water."
        }
    }

    fun deleteWaterLog(logId: String) {
        if (isPreviewMode) {
            previewWater.value = previewWater.value.filterNot { it.id == logId }
            return
        }
        viewModelScope.launch {
            fitnessRepo.deleteWaterLog(logId)
        }
    }

    fun logWeight(weightKg: Double, note: String = "") {
        if (isPreviewMode) {
            val entry = WeightLog(
                id = "pwl_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                dateKey = todayDateKey(),
                weightKg = weightKg,
                note = note,
                createdAt = Timestamp.now()
            )
            previewWeight.value = listOf(entry) + previewWeight.value
            previewProfile.value = previewProfile.value.copy(currentWeightKg = weightKg)
            _toastMessage.value = "Weight updated to ${"%.1f".format(weightKg)} kg (preview)."
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.addWeightLog(weightKg, note)
            _toastMessage.value = if (res.isSuccess) "Weight updated to ${"%.1f".format(weightKg)} kg." else "Could not log weight."
        }
    }

    fun logWorkout(title: String, category: String, durationMinutes: Int, volumeKg: Int, exercises: List<String>, notes: String) {
        if (isPreviewMode) {
            val entry = WorkoutLog(
                id = "pwk_${UUID.randomUUID().toString().take(8)}",
                userId = currentUserId,
                dateKey = todayDateKey(),
                title = title,
                category = category,
                durationMinutes = durationMinutes.toLong(),
                totalVolumeKg = volumeKg.toLong(),
                exercises = exercises,
                completed = true,
                notes = notes,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            previewWorkouts.value = listOf(entry) + previewWorkouts.value
            _toastMessage.value = "Workout saved (preview)!"
            return
        }
        viewModelScope.launch {
            val res = fitnessRepo.addWorkout(title, category, durationMinutes, volumeKg, exercises, notes, true)
            _toastMessage.value = if (res.isSuccess) "Workout saved!" else "Could not save workout."
        }
    }

    fun deleteWorkout(workoutId: String) {
        if (isPreviewMode) {
            previewWorkouts.value = previewWorkouts.value.filterNot { it.id == workoutId }
            return
        }
        viewModelScope.launch {
            fitnessRepo.deleteWorkout(workoutId)
        }
    }

    fun submitSupport(subject: String, body: String) {
        if (isPreviewMode) {
            _toastMessage.value = "Support request noted (preview). Sign in to submit live tickets."
            return
        }
        val gymName = (profileState.value as? UiState.Success)?.data?.gymName.orEmpty()
        viewModelScope.launch {
            val res = fitnessRepo.submitSupportTicket(gymName, subject, body)
            _toastMessage.value = if (res.isSuccess) "Support ticket submitted." else "Could not submit ticket."
        }
    }

    private companion object {
        const val TAG = "MemberVM"
    }
}
