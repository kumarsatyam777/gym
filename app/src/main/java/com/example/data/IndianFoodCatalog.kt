package com.example.data

/**
 * Editable reference catalog of locally relevant Indian high-protein foods with estimated INR prices.
 * Used for offline manual diary search and fallback when camera permission is denied or AI is unreachable.
 */
object IndianFoodCatalog {
    val defaultFoods: List<CatalogFoodItem> = listOf(
        CatalogFoodItem("Soya Chunks (boiled)", "LUNCH", "50g dry (~150g cooked)", 172, 26.0, 16.5, 0.3, 6.5, 10, "VEGAN"),
        CatalogFoodItem("Paneer (low-fat)", "LUNCH", "100g", 265, 18.3, 3.4, 20.0, 0.0, 48, "VEG"),
        CatalogFoodItem("Boiled Eggs (whole)", "BREAKFAST", "3 large eggs", 234, 18.9, 1.7, 15.9, 0.0, 21, "EGGETARIAN"),
        CatalogFoodItem("Egg Whites (boiled)", "BREAKFAST", "4 egg whites", 68, 14.4, 0.9, 0.2, 0.0, 28, "EGGETARIAN"),
        CatalogFoodItem("Chicken Breast (grilled)", "DINNER", "120g cooked", 198, 37.0, 0.0, 4.3, 0.0, 52, "NON_VEG"),
        CatalogFoodItem("Toned Milk", "SNACK", "250ml glass", 150, 7.8, 12.0, 7.5, 0.0, 15, "VEG"),
        CatalogFoodItem("Fresh Curd (Dahi)", "LUNCH", "200g bowl", 122, 7.0, 9.4, 6.0, 0.0, 16, "VEG"),
        CatalogFoodItem("Greek / Hung Curd", "SNACK", "150g bowl", 110, 13.5, 6.0, 3.0, 0.0, 42, "VEG"),
        CatalogFoodItem("Moong Dal Tadka", "LUNCH", "1 medium bowl (200g)", 212, 11.5, 31.0, 4.5, 7.2, 18, "VEGAN"),
        CatalogFoodItem("Chana Masala (Chickpeas)", "LUNCH", "1 bowl (200g)", 260, 12.0, 38.0, 6.5, 9.0, 22, "VEGAN"),
        CatalogFoodItem("Roasted Peanuts", "SNACK", "30g handful", 176, 7.8, 5.2, 14.9, 2.5, 8, "VEGAN"),
        CatalogFoodItem("Roasted Chana (Sattu base)", "SNACK", "50g", 184, 10.2, 29.0, 2.8, 7.5, 10, "VEGAN"),
        CatalogFoodItem("Whole Wheat Roti", "LUNCH", "2 medium rotis", 204, 6.8, 41.0, 1.8, 5.4, 8, "VEGAN"),
        CatalogFoodItem("Dal + Rice (Homestyle)", "LUNCH", "1 plate (300g)", 385, 13.0, 68.0, 6.0, 6.5, 25, "VEGAN"),
        CatalogFoodItem("Besan Chilla (2 pcs)", "BREAKFAST", "2 medium chillas", 290, 14.0, 36.0, 9.5, 6.0, 20, "VEGAN"),
        CatalogFoodItem("Rajma Chawal", "LUNCH", "1 bowl (300g)", 410, 14.5, 69.0, 7.5, 9.8, 30, "VEGAN"),
        CatalogFoodItem("Sprouted Moong Salad", "SNACK", "1 large bowl (150g)", 145, 9.5, 22.0, 1.2, 6.4, 15, "VEGAN"),
        CatalogFoodItem("Oats with Milk & Banana", "BREAKFAST", "1 bowl", 340, 12.5, 56.0, 7.2, 6.0, 26, "VEG"),
        CatalogFoodItem("Fish Curry (Rohu)", "DINNER", "150g serving", 240, 26.0, 5.0, 12.5, 0.5, 65, "NON_VEG"),
        CatalogFoodItem("Whey Protein Scoop", "SNACK", "1 scoop (30g)", 120, 24.0, 2.5, 1.5, 0.0, 75, "VEG")
    )

    val exerciseTemplates: Map<String, List<String>> = mapOf(
        "Push (Chest / Shoulders / Triceps)" to listOf(
            "Barbell Bench Press · 4×8",
            "Incline Dumbbell Press · 3×10",
            "Overhead Shoulder Press · 3×10",
            "Lateral Raises · 3×15",
            "Tricep Rope Pushdown · 3×12"
        ),
        "Pull (Back / Biceps)" to listOf(
            "Lat Pulldown / Pull-ups · 4×10",
            "Seated Cable Row · 3×12",
            "Single-Arm Dumbbell Row · 3×10",
            "Face Pulls · 3×15",
            "Hammer Curls · 3×12"
        ),
        "Legs & Core" to listOf(
            "Back Squat / Goblet Squat · 4×8",
            "Romanian Deadlift · 3×10",
            "Walking Lunges · 3×12/leg",
            "Standing Calf Raises · 4×15",
            "Plank Hold · 3×60s"
        ),
        "Full Body Express (30 min)" to listOf(
            "Goblet Squats · 3×12",
            "Push-Ups · 3×15",
            "Dumbbell Rows · 3×12",
            "Shoulder Press · 3×10",
            "Dead Bug Core · 3×12"
        )
    )
}
