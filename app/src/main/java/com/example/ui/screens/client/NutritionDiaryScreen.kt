package com.example.ui.screens.client

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.addDaysToDateKey
import com.example.core.formatInr
import com.example.core.shortDayLabel
import com.example.data.IndianFoodCatalog
import com.example.data.MealEntry
import com.example.data.UiState
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.MiniBarChart
import com.example.ui.components.StatMiniTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VitalCard
import com.example.ui.theme.CanvasOffWhite
import com.example.ui.theme.CarbsGold
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.FatPlum
import com.example.ui.theme.ForestSage
import com.example.ui.theme.LightSageContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.TerracottaAlert
import com.example.viewmodel.MemberViewModel

@Composable
fun NutritionDiaryScreen(
    viewModel: MemberViewModel
) {
    val meals by viewModel.meals.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val todaySummary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val weekSummaries by viewModel.last7DaysSummaries.collectAsStateWithLifecycle()
    val avg30Protein by viewModel.last30DaysAvgProtein.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogs.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val proteinTarget = (profileState as? UiState.Success)?.data?.proteinTargetG?.toInt() ?: 120

    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Diary, 1 = Analytics
    var showAddDialog by remember { mutableStateOf(false) }
    var showCatalogDialog by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }

    val dayMeals = meals.filter { it.dateKey == selectedDate }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Diary & Analytics", style = MaterialTheme.typography.headlineLarge, color = CharcoalInk)
                Row {
                    IconButton(onClick = { showCatalogDialog = true }, modifier = Modifier.testTag("open_catalog_button")) {
                        Icon(Icons.Rounded.Search, contentDescription = "Search Indian food database", tint = ForestSage)
                    }
                    IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_manual_meal_button")) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add manual meal", tint = ForestSage)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0 },
                    label = { Text("Food Diary") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForestSage, selectedLabelColor = PureWhite)
                )
                FilterChip(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1 },
                    label = { Text("Nutrition Analytics") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForestSage, selectedLabelColor = PureWhite)
                )
            }
        }

        if (activeSubTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date switcher
                item {
                    VitalCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.selectDate(addDaysToDateKey(selectedDate, -1)) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day", tint = CharcoalInk)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(shortDayLabel(selectedDate), style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                                Text(
                                    "${"%.0f".format(todaySummary.proteinG)}g P · ${todaySummary.calories} kcal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ForestSage
                                )
                            }
                            IconButton(onClick = { viewModel.selectDate(addDaysToDateKey(selectedDate, 1)) }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day", tint = CharcoalInk)
                            }
                        }
                    }
                }

                // Quick action row
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { showCatalogDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Food DB", color = PureWhite)
                        }
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = CharcoalInk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Custom Meal", color = CharcoalInk)
                        }
                    }
                }

                if (dayMeals.isEmpty()) {
                    item {
                        VitalCard {
                            EmptyStateBlock(
                                icon = Icons.Rounded.Restaurant,
                                title = "No entries for ${shortDayLabel(selectedDate)}",
                                subtitle = "Search the Indian high-protein catalog, add a custom meal, or use the AI Food Scanner."
                            )
                        }
                    }
                } else {
                    val categories = listOf("BREAKFAST", "LUNCH", "DINNER", "SNACK")
                    categories.forEach { cat ->
                        val catMeals = dayMeals.filter { it.category == cat }
                        if (catMeals.isNotEmpty()) {
                            item {
                                Text(
                                    text = "${cat.lowercase().replaceFirstChar { it.uppercase() }} · ${"%.0f".format(catMeals.sumOf { it.proteinG })}g P",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MutedSlate,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                            items(catMeals, key = { it.id }) { meal ->
                                MealDiaryCard(
                                    meal = meal,
                                    onFavorite = { viewModel.toggleFavoriteMeal(meal) },
                                    onDuplicate = {
                                        viewModel.logMeal(
                                            category = meal.category,
                                            name = meal.name,
                                            servingLabel = meal.servingLabel,
                                            servings = meal.servings,
                                            calories = meal.calories.toInt(),
                                            proteinG = meal.proteinG,
                                            carbsG = meal.carbsG,
                                            fatG = meal.fatG,
                                            fiberG = meal.fiberG,
                                            source = "FAVORITE"
                                        )
                                    },
                                    onDelete = { viewModel.deleteMeal(meal.id) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        } else {
            // Analytics view using REAL Firestore data
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val hitDays = weekSummaries.count { it.proteinG >= proteinTarget }
                val weekAvgProt = if (weekSummaries.isEmpty()) 0.0 else weekSummaries.sumOf { it.proteinG } / weekSummaries.size
                val weekAvgCal = if (weekSummaries.isEmpty()) 0 else weekSummaries.sumOf { it.calories } / weekSummaries.size

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniTile("7-Day Avg Protein", "${"%.0f".format(weekAvgProt)}g", ForestSage, Modifier.weight(1f))
                        StatMiniTile("30-Day Avg", "${"%.0f".format(avg30Protein)}g", CharcoalInk, Modifier.weight(1f))
                    }
                }
                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatMiniTile("Goal Hits (7d)", "$hitDays / 7", ForestSage, Modifier.weight(1f))
                        StatMiniTile("Avg Calories", "$weekAvgCal kcal", CarbsGold, Modifier.weight(1f))
                    }
                }

                item {
                    VitalCard {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weekly Protein Trend (g)", style = MaterialTheme.typography.titleMedium)
                                StatusPill(label = "Target ${proteinTarget}g")
                            }
                            Spacer(Modifier.height(14.dp))
                            MiniBarChart(
                                labels = weekSummaries.map { shortDayLabel(it.dateKey).take(6) },
                                values = weekSummaries.map { it.proteinG.toFloat() },
                                targetValue = proteinTarget.toFloat(),
                                barColor = ForestSage
                            )
                        }
                    }
                }

                item {
                    VitalCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Today's Macro Distribution", style = MaterialTheme.typography.titleMedium)
                            val pCal = todaySummary.proteinG * 4
                            val cCal = todaySummary.carbsG * 4
                            val fCal = todaySummary.fatG * 9
                            val totalMacroCal = (pCal + cCal + fCal).coerceAtLeast(1.0)
                            MacroDistRow("Protein", (pCal / totalMacroCal).toFloat(), ForestSage)
                            MacroDistRow("Carbs", (cCal / totalMacroCal).toFloat(), CarbsGold)
                            MacroDistRow("Fat", (fCal / totalMacroCal).toFloat(), FatPlum)
                        }
                    }
                }

                item {
                    VitalCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Weight Progress", style = MaterialTheme.typography.titleMedium)
                                OutlinedButton(
                                    onClick = { showWeightDialog = true },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("Log Weight", color = ForestSage)
                                }
                            }
                            if (weightLogs.isEmpty()) {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.Insights,
                                    title = "No weight logs yet",
                                    subtitle = "Log your weight weekly to track trend lines over time."
                                )
                            } else {
                                MiniBarChart(
                                    labels = weightLogs.take(7).reversed().map { shortDayLabel(it.dateKey).take(6) },
                                    values = weightLogs.take(7).reversed().map { it.weightKg.toFloat() },
                                    targetValue = (profileState as? UiState.Success)?.data?.targetWeightKg?.toFloat() ?: 70f,
                                    barColor = CharcoalInk
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAddDialog) {
        AddCustomMealDialog(
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, serving, cal, prot, carbs, fat ->
                viewModel.logMeal(cat, name, serving, 1.0, cal, prot, carbs, fat, 0.0, "MANUAL")
                showAddDialog = false
            }
        )
    }

    if (showCatalogDialog) {
        FoodCatalogDialog(
            onDismiss = { showCatalogDialog = false },
            onSelect = { item ->
                viewModel.logMeal(
                    category = item.category,
                    name = item.name,
                    servingLabel = item.servingLabel,
                    servings = 1.0,
                    calories = item.calories,
                    proteinG = item.proteinG,
                    carbsG = item.carbsG,
                    fatG = item.fatG,
                    fiberG = item.fiberG,
                    source = "DATABASE",
                    notes = "Approx. est. price ${formatInr(item.estimatedPriceInr)}"
                )
                showCatalogDialog = false
            }
        )
    }

    if (showWeightDialog) {
        var wtText by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            title = { Text("Log Body Weight") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = wtText,
                        onValueChange = { wtText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        wtText.toDoubleOrNull()?.let { viewModel.logWeight(it, note) }
                        showWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Save", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MealDiaryCard(
    meal: MealEntry,
    onFavorite: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    VitalCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(meal.name, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                    if (meal.source == "AI_SCAN") {
                        StatusPill("AI", containerColor = LightSageContainer, contentColor = ForestSage)
                    }
                }
                Text(
                    "${meal.servingLabel} · ${meal.calories} kcal · C:${"%.0f".format(meal.carbsG)}g F:${"%.0f".format(meal.fatG)}g",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )
            }
            Text(
                "${"%.1f".format(meal.proteinG)}g",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ForestSage,
                modifier = Modifier.padding(end = 4.dp)
            )
            IconButton(onClick = onFavorite) {
                Icon(
                    imageVector = if (meal.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite meal",
                    tint = if (meal.favorite) TerracottaAlert else MutedSlate,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(onClick = onDuplicate) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = "Duplicate meal", tint = MutedSlate, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete meal", tint = MutedSlate, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun MacroDistRow(label: String, fraction: Float, color: androidx.compose.ui.graphics.Color) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
            Text("${(fraction * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = LightSageContainer
        )
    }
}

@Composable
private fun AddCustomMealDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, cat: String, serving: String, cal: Int, prot: Double, carbs: Double, fat: Double) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LUNCH") }
    var serving by remember { mutableStateOf("1 bowl") }
    var cal by remember { mutableStateOf("300") }
    var prot by remember { mutableStateOf("18") }
    var carbs by remember { mutableStateOf("30") }
    var fat by remember { mutableStateOf("10") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Custom Meal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Meal name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = serving, onValueChange = { serving = it }, label = { Text("Serving size") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("BREAKFAST" to "B", "LUNCH" to "L", "DINNER" to "D", "SNACK" to "S").forEach { (k, l) ->
                        FilterChip(selected = category == k, onClick = { category = k }, label = { Text(l) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = prot, onValueChange = { prot = it }, label = { Text("Protein g") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = cal, onValueChange = { cal = it }, label = { Text("Calories") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = carbs, onValueChange = { carbs = it }, label = { Text("Carbs g") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = fat, onValueChange = { fat = it }, label = { Text("Fat g") }, singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name, category, serving,
                            cal.toIntOrNull() ?: 0,
                            prot.toDoubleOrNull() ?: 0.0,
                            carbs.toDoubleOrNull() ?: 0.0,
                            fat.toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
            ) { Text("Add", color = PureWhite) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FoodCatalogDialog(
    onDismiss: () -> Unit,
    onSelect: (com.example.data.CatalogFoodItem) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        IndianFoodCatalog.defaultFoods.filter {
            query.isBlank() || it.name.contains(query, ignoreCase = true) || it.dietType.contains(query, ignoreCase = true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Indian High-Protein Database") },
        text = {
            Column(modifier = Modifier.height(380.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search soya, paneer, eggs...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.name }) { item ->
                        VitalCard(containerColor = CanvasOffWhite) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${item.servingLabel} · Est. ${formatInr(item.estimatedPriceInr)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                }
                                TextButton(onClick = { onSelect(item) }) {
                                    Text("+${"%.0f".format(item.proteinG)}g P", color = ForestSage, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
