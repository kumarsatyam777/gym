package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: String = "CLIENT",
    val gymId: String = "",
    val gymName: String = "",
    val age: Long = 25L,
    val heightCm: Double = 172.0,
    val currentWeightKg: Double = 70.0,
    val targetWeightKg: Double = 68.0,
    val activityLevel: String = "MODERATE",
    val fitnessGoal: String = "MUSCLE_GAIN",
    val dietPreference: String = "VEG",
    val dailyBudgetInr: Long = 250L,
    val proteinTargetG: Long = 120L,
    val calorieTargetKcal: Long = 2200L,
    val waterTargetMl: Long = 3000L,
    val allergies: String = "",
    val shareNutritionWithGym: Boolean = false,
    val onboardingDone: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MealEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val category: String = "LUNCH",
    val name: String = "",
    val servingLabel: String = "1 serving",
    val servings: Double = 1.0,
    val calories: Long = 0L,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val source: String = "MANUAL",
    val confidence: String = "",
    val ingredients: List<String> = emptyList(),
    val favorite: Boolean = false,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WaterLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val amountMl: Long = 250L,
    val containerLabel: String = "Glass",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WeightLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val weightKg: Double = 70.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkoutLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val title: String = "",
    val category: String = "STRENGTH",
    val durationMinutes: Long = 45L,
    val totalVolumeKg: Long = 0L,
    val exercises: List<String> = emptyList(),
    val completed: Boolean = true,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Gym(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val joinCode: String = "",
    val city: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val address: String = "",
    val upiId: String = "",
    val subscriptionPlan: String = "FREE",
    val status: String = "ACTIVE",
    val remindersEnabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymCode(
    @DocumentId val id: String = "",
    val gymId: String = "",
    val gymName: String = "",
    val city: String = "",
    val ownerUid: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MembershipPlan(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val durationDays: Long = 30L,
    val priceInr: Long = 1500L,
    val joiningFeeInr: Long = 0L,
    val discountInr: Long = 0L,
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GymMember(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val linkedUserId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val email: String = "",
    val planId: String = "",
    val planName: String = "Monthly Standard",
    val startDateKey: String = "",
    val expiryDateKey: String = "",
    val status: String = "ACTIVE",
    val paymentStatus: String = "PAID",
    val amountDueInr: Long = 0L,
    val assignedTrainer: String = "",
    val emergencyContact: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val linkedUserId: String = "",
    val planName: String = "",
    val amountInr: Long = 0L,
    val method: String = "UPI",
    val status: String = "COMPLETED",
    val receiptNo: String = "",
    val dateKey: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val linkedUserId: String = "",
    val dateKey: String = "",
    val checkInLabel: String = "",
    val checkOutLabel: String = "",
    val mode: String = "MANUAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "GENERAL",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val memberId: String = "",
    val memberName: String = "",
    val linkedUserId: String = "",
    val title: String = "",
    val message: String = "",
    val amountDueInr: Long = 0L,
    val expiryDateKey: String = "",
    val kind: String = "EXPIRING_3D",
    val status: String = "SENT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StaffMember(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val gymId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val roleTitle: String = "Trainer",
    val permissions: List<String> = listOf("ATTENDANCE", "WORKOUTS"),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiUsageLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gymId: String = "",
    val feature: String = "FOOD_SCAN",
    val modelUsed: String = "",
    val success: Boolean = true,
    val dateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val gymName: String = "",
    val subject: String = "",
    val body: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// AI structured output models (in-memory domain objects)
data class FoodIngredientEstimate(
    val name: String,
    val portion: String,
    val proteinG: Double,
    val calories: Int
)

data class FoodAnalysisResult(
    val foodName: String,
    val category: String,
    val servingLabel: String,
    val servings: Double,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val confidence: String,
    val notes: String,
    val ingredients: List<FoodIngredientEstimate>,
    val modelUsed: String
)

data class BudgetFoodOption(
    val tier: String,
    val foodName: String,
    val portion: String,
    val proteinG: Double,
    val calories: Int,
    val estimatedCostInr: Int,
    val prepMethod: String,
    val budgetAlternative: String
)

data class BudgetRecommendationResult(
    val summary: String,
    val options: List<BudgetFoodOption>,
    val modelUsed: String
)

data class CatalogFoodItem(
    val name: String,
    val category: String,
    val servingLabel: String,
    val calories: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val estimatedPriceInr: Int,
    val dietType: String // VEG, EGGETARIAN, NON_VEG, VEGAN
)
