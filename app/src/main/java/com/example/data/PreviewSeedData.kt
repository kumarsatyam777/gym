package com.example.data

import com.example.core.addDaysToDateKey
import com.example.core.dateKeyOffsetDays
import com.example.core.todayDateKey
import com.google.firebase.Timestamp

/**
 * Local in-memory preview dataset used ONLY when browsing before Google Sign-In.
 * Never written to Firestore; live signed-in sessions use Firestore exclusively.
 */
object PreviewSeedData {
    const val PREVIEW_UID = "preview_guest"
    const val PREVIEW_GYM_ID = "preview_gym_ironleaf"

    fun profile(): UserProfile = UserProfile(
        id = PREVIEW_UID,
        userId = PREVIEW_UID,
        displayName = "Satyam (Preview)",
        email = "preview@vitalsync.app",
        role = "CLIENT",
        gymId = PREVIEW_GYM_ID,
        gymName = "Ironleaf Fitness",
        age = 24L,
        heightCm = 175.0,
        currentWeightKg = 74.2,
        targetWeightKg = 70.0,
        activityLevel = "MODERATE",
        fitnessGoal = "MUSCLE_GAIN",
        dietPreference = "EGGETARIAN",
        dailyBudgetInr = 250L,
        proteinTargetG = 130L,
        calorieTargetKcal = 2350L,
        waterTargetMl = 3200L,
        allergies = "",
        shareNutritionWithGym = true,
        onboardingDone = true,
        createdAt = Timestamp.now(),
        updatedAt = Timestamp.now()
    )

    fun meals(): List<MealEntry> {
        val today = todayDateKey()
        val list = mutableListOf(
            MealEntry(
                id = "pm_1", userId = PREVIEW_UID, dateKey = today, category = "BREAKFAST",
                name = "3 Boiled Eggs & 2 Brown Bread Toast", servingLabel = "1 plate", servings = 1.0,
                calories = 370L, proteinG = 23.0, carbsG = 32.0, fatG = 15.0, fiberG = 4.0,
                source = "AI_SCAN", confidence = "HIGH", ingredients = listOf("3 Eggs", "2 Whole wheat toast"),
                favorite = true, createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            ),
            MealEntry(
                id = "pm_2", userId = PREVIEW_UID, dateKey = today, category = "LUNCH",
                name = "Paneer Bhurji with 2 Roti & Dal", servingLabel = "1 thali", servings = 1.0,
                calories = 640L, proteinG = 36.0, carbsG = 62.0, fatG = 26.0, fiberG = 9.0,
                source = "AI_SCAN", confidence = "HIGH", ingredients = listOf("120g Paneer", "2 Phulka", "1 bowl Moong dal"),
                favorite = true, createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            ),
            MealEntry(
                id = "pm_3", userId = PREVIEW_UID, dateKey = today, category = "SNACK",
                name = "Roasted Chana & Whey Protein Shake", servingLabel = "1 scoop + 30g", servings = 1.0,
                calories = 240L, proteinG = 30.0, carbsG = 22.0, fatG = 3.5, fiberG = 5.0,
                source = "DATABASE", confidence = "HIGH",
                createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            )
        )
        // Seed 6 prior days so 7-day nutrition charts are populated
        val histProtein = listOf(112.0, 98.0, 128.0, 105.0, 134.0, 118.0)
        val histCalories = listOf(2180L, 1980L, 2320L, 2110L, 2410L, 2240L)
        for (i in 1..6) {
            val dk = dateKeyOffsetDays(-i)
            list += MealEntry(
                id = "pm_hist_$i", userId = PREVIEW_UID, dateKey = dk, category = "LUNCH",
                name = "Daily Logged Meals (Day -$i)", servingLabel = "Full day", servings = 1.0,
                calories = histCalories[i - 1], proteinG = histProtein[i - 1],
                carbsG = 210.0, fatG = 64.0, fiberG = 24.0,
                source = "DATABASE", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            )
        }
        return list
    }

    fun waterLogs(): List<WaterLog> {
        val today = todayDateKey()
        return listOf(
            WaterLog(id = "pw_1", userId = PREVIEW_UID, dateKey = today, amountMl = 500L, containerLabel = "Bottle", createdAt = Timestamp.now()),
            WaterLog(id = "pw_2", userId = PREVIEW_UID, dateKey = today, amountMl = 500L, containerLabel = "Shaker", createdAt = Timestamp.now()),
            WaterLog(id = "pw_3", userId = PREVIEW_UID, dateKey = today, amountMl = 250L, containerLabel = "Glass", createdAt = Timestamp.now()),
            WaterLog(id = "pw_4", userId = PREVIEW_UID, dateKey = today, amountMl = 500L, containerLabel = "Bottle", createdAt = Timestamp.now())
        )
    }

    fun weightLogs(): List<WeightLog> = listOf(
        WeightLog(id = "pwl_1", userId = PREVIEW_UID, dateKey = todayDateKey(), weightKg = 74.2, note = "Morning check-in", createdAt = Timestamp.now()),
        WeightLog(id = "pwl_2", userId = PREVIEW_UID, dateKey = dateKeyOffsetDays(-3), weightKg = 74.6, note = "After leg day", createdAt = Timestamp.now()),
        WeightLog(id = "pwl_3", userId = PREVIEW_UID, dateKey = dateKeyOffsetDays(-7), weightKg = 75.1, note = "Weekly weigh-in", createdAt = Timestamp.now()),
        WeightLog(id = "pwl_4", userId = PREVIEW_UID, dateKey = dateKeyOffsetDays(-14), weightKg = 75.8, note = "Baseline", createdAt = Timestamp.now())
    )

    fun workouts(): List<WorkoutLog> = listOf(
        WorkoutLog(
            id = "pwk_1", userId = PREVIEW_UID, dateKey = todayDateKey(),
            title = "Push Day (Chest & Shoulders)", category = "HYPERTROPHY",
            durationMinutes = 55L, totalVolumeKg = 4850L,
            exercises = listOf("Barbell Bench Press 4x8", "Incline DB Press 3x10", "Overhead Press 3x10"),
            completed = true, notes = "PR on bench press!", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        ),
        WorkoutLog(
            id = "pwk_2", userId = PREVIEW_UID, dateKey = dateKeyOffsetDays(-2),
            title = "Pull Day (Back & Biceps)", category = "STRENGTH",
            durationMinutes = 50L, totalVolumeKg = 5200L,
            exercises = listOf("Weighted Pull-ups 4x8", "Barbell Rows 4x10", "Hammer Curls 3x12"),
            completed = true, createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        )
    )

    fun gym(): Gym = Gym(
        id = PREVIEW_GYM_ID,
        ownerUid = PREVIEW_UID,
        name = "Ironleaf Fitness",
        joinCode = "IRON42",
        city = "Bengaluru",
        contactPhone = "+91 98765 43210",
        contactEmail = "desk@ironleaffitness.in",
        address = "Indiranagar 100ft Rd, Bengaluru",
        upiId = "ironleaf@upi",
        subscriptionPlan = "PRO",
        status = "ACTIVE",
        remindersEnabled = true,
        createdAt = Timestamp.now(),
        updatedAt = Timestamp.now()
    )

    fun plans(): List<MembershipPlan> = listOf(
        MembershipPlan(
            id = "plan_monthly", ownerUid = PREVIEW_UID, name = "Monthly Standard",
            durationDays = 30L, priceInr = 1500L, joiningFeeInr = 300L, discountInr = 0L,
            description = "Full gym floor access and onboarding.", active = true,
            createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        ),
        MembershipPlan(
            id = "plan_quarterly", ownerUid = PREVIEW_UID, name = "Quarterly Strength",
            durationDays = 90L, priceInr = 3999L, joiningFeeInr = 0L, discountInr = 500L,
            description = "90 days full access with trainer check-in.", active = true,
            createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        ),
        MembershipPlan(
            id = "plan_annual", ownerUid = PREVIEW_UID, name = "Annual Pro",
            durationDays = 365L, priceInr = 12999L, joiningFeeInr = 0L, discountInr = 2000L,
            description = "Unlimited classes, PT assessment & diet guidance.", active = true,
            createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        )
    )

    fun members(): List<GymMember> {
        val today = todayDateKey()
        return listOf(
            GymMember(
                id = "gm_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID, linkedUserId = PREVIEW_UID,
                fullName = "Satyam Kumar", phone = "+91 98111 22334", email = "preview@vitalsync.app",
                planId = "plan_quarterly", planName = "Quarterly Strength",
                startDateKey = dateKeyOffsetDays(-30), expiryDateKey = addDaysToDateKey(today, 60),
                status = "ACTIVE", paymentStatus = "PAID", amountDueInr = 0L,
                assignedTrainer = "Coach Arjun", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            ),
            GymMember(
                id = "gm_2", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
                fullName = "Ananya Verma", phone = "+91 98222 33445",
                planId = "plan_monthly", planName = "Monthly Standard",
                startDateKey = dateKeyOffsetDays(-27), expiryDateKey = addDaysToDateKey(today, 3),
                status = "ACTIVE", paymentStatus = "PENDING", amountDueInr = 1500L,
                assignedTrainer = "Coach Priya", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            ),
            GymMember(
                id = "gm_3", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
                fullName = "Rohan Mehta", phone = "+91 98333 44556",
                planId = "plan_monthly", planName = "Monthly Standard",
                startDateKey = dateKeyOffsetDays(-35), expiryDateKey = dateKeyOffsetDays(-5),
                status = "EXPIRED", paymentStatus = "OVERDUE", amountDueInr = 1500L,
                assignedTrainer = "Coach Arjun", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            ),
            GymMember(
                id = "gm_4", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
                fullName = "Sneha Patel", phone = "+91 98444 55667",
                planId = "plan_annual", planName = "Annual Pro",
                startDateKey = dateKeyOffsetDays(-60), expiryDateKey = addDaysToDateKey(today, 305),
                status = "ACTIVE", paymentStatus = "PAID", amountDueInr = 0L,
                assignedTrainer = "Coach Priya", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
            )
        )
    }

    fun payments(): List<PaymentRecord> = listOf(
        PaymentRecord(
            id = "pay_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            memberId = "gm_1", memberName = "Satyam Kumar", linkedUserId = PREVIEW_UID,
            planName = "Quarterly Strength", amountInr = 3999L, method = "UPI",
            status = "COMPLETED", receiptNo = "VS-2026-1042", dateKey = todayDateKey(),
            createdAt = Timestamp.now()
        ),
        PaymentRecord(
            id = "pay_2", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            memberId = "gm_4", memberName = "Sneha Patel",
            planName = "Annual Pro", amountInr = 12999L, method = "BANK",
            status = "COMPLETED", receiptNo = "VS-2026-1039", dateKey = dateKeyOffsetDays(-4),
            createdAt = Timestamp.now()
        )
    )

    fun attendance(): List<AttendanceRecord> = listOf(
        AttendanceRecord(
            id = "att_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            memberId = "gm_1", memberName = "Satyam Kumar", linkedUserId = PREVIEW_UID,
            dateKey = todayDateKey(), checkInLabel = "07:15 AM", checkOutLabel = "",
            mode = "QR", createdAt = Timestamp.now()
        ),
        AttendanceRecord(
            id = "att_2", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            memberId = "gm_4", memberName = "Sneha Patel",
            dateKey = todayDateKey(), checkInLabel = "06:40 AM", checkOutLabel = "08:00 AM",
            mode = "MANUAL", createdAt = Timestamp.now()
        )
    )

    fun announcements(): List<Announcement> = listOf(
        Announcement(
            id = "ann_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            title = "Sunday Mobility & Core Workshop",
            body = "Join Coach Arjun at 9:00 AM for a free 45-minute hip & shoulder mobility session.",
            category = "SCHEDULE", createdAt = Timestamp.now()
        ),
        Announcement(
            id = "ann_2", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            title = "New Squat Rack Installed",
            body = "Rack #3 and calibrated bumper plates are now ready in the free-weights zone.",
            category = "GENERAL", createdAt = Timestamp.now()
        )
    )

    fun reminders(): List<ReminderRecord> = listOf(
        ReminderRecord(
            id = "rem_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            memberId = "gm_2", memberName = "Ananya Verma",
            title = "Membership Expiring Soon",
            message = "Hi Ananya, your Monthly Standard expires in 3 days. Pending: ₹1,500.",
            amountDueInr = 1500L, expiryDateKey = addDaysToDateKey(todayDateKey(), 3),
            kind = "EXPIRING_3D", status = "SENT", createdAt = Timestamp.now()
        )
    )

    fun staff(): List<StaffMember> = listOf(
        StaffMember(
            id = "st_1", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            fullName = "Coach Arjun Nair", phone = "+91 98000 11223",
            roleTitle = "Head Strength Trainer", permissions = listOf("ATTENDANCE", "WORKOUTS", "MEMBERS"),
            active = true, createdAt = Timestamp.now()
        ),
        StaffMember(
            id = "st_2", ownerUid = PREVIEW_UID, gymId = PREVIEW_GYM_ID,
            fullName = "Priya Deshmukh", phone = "+91 98000 44556",
            roleTitle = "Nutrition & Floor Coach", permissions = listOf("ATTENDANCE", "WORKOUTS"),
            active = true, createdAt = Timestamp.now()
        )
    )

    fun allGyms(): List<Gym> = listOf(
        gym(),
        Gym(
            id = "preview_gym_pulse", ownerUid = "owner_2", name = "Pulse Strength Club",
            joinCode = "PULSE7", city = "Mumbai", subscriptionPlan = "ENTERPRISE",
            status = "ACTIVE", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        ),
        Gym(
            id = "preview_gym_zen", ownerUid = "owner_3", name = "CoreZen Studio",
            joinCode = "ZEN108", city = "Pune", subscriptionPlan = "FREE",
            status = "ACTIVE", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        )
    )

    fun aiLogs(): List<AiUsageLog> = listOf(
        AiUsageLog(id = "ail_1", userId = PREVIEW_UID, gymId = PREVIEW_GYM_ID, feature = "FOOD_SCAN", modelUsed = "gemini-4-hydrogen", success = true, dateKey = todayDateKey(), createdAt = Timestamp.now()),
        AiUsageLog(id = "ail_2", userId = PREVIEW_UID, gymId = PREVIEW_GYM_ID, feature = "MEAL_RECOMMEND", modelUsed = "gemini-4-hydrogen", success = true, dateKey = todayDateKey(), createdAt = Timestamp.now()),
        AiUsageLog(id = "ail_3", userId = "u_2", gymId = "preview_gym_pulse", feature = "FOOD_SCAN", modelUsed = "gemini-3.5-flash-lite", success = true, dateKey = dateKeyOffsetDays(-1), createdAt = Timestamp.now())
    )

    fun supportTickets(): List<SupportTicket> = listOf(
        SupportTicket(
            id = "tkt_1", userId = "owner_2", gymName = "Pulse Strength Club",
            subject = "Bulk CSV member import",
            body = "Can we get support for importing 250 existing members?",
            status = "OPEN", createdAt = Timestamp.now(), updatedAt = Timestamp.now()
        )
    )
}
