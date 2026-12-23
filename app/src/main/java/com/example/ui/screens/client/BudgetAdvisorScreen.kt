package com.example.ui.screens.client

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.formatInr
import com.example.data.IndianFoodCatalog
import com.example.data.UiState
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.StatusPill
import com.example.ui.components.VitalCard
import com.example.ui.theme.CanvasOffWhite
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ForestSage
import com.example.ui.theme.LightSageContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSageSurface
import com.example.ui.theme.TerracottaAlert
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.viewmodel.MemberViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetAdvisorScreen(
    viewModel: MemberViewModel
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val summary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val budgetState by viewModel.budgetState.collectAsStateWithLifecycle()

    val target = (profile?.proteinTargetG ?: 120L).toInt()
    val remaining = (target - summary.proteinG).coerceAtLeast(0.0)

    var budgetText by remember(profile?.dailyBudgetInr) { mutableStateOf((profile?.dailyBudgetInr ?: 250L).toString()) }
    var selectedDiet by remember(profile?.dietPreference) { mutableStateOf(profile?.dietPreference ?: "VEG") }

    val referenceAffordable = remember(selectedDiet) {
        IndianFoodCatalog.defaultFoods.filter { item ->
            when (selectedDiet) {
                "VEGAN" -> item.dietType == "VEGAN"
                "VEG" -> item.dietType == "VEG" || item.dietType == "VEGAN"
                "EGGETARIAN" -> item.dietType != "NON_VEG"
                else -> true
            }
        }.sortedBy { if (it.proteinG > 0) it.estimatedPriceInr / it.proteinG else 999.0 }.take(6)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Budget Protein Advisor", style = MaterialTheme.typography.headlineLarge, color = CharcoalInk)
            Text(
                "Smart Indian whole-food combinations built around your remaining protein and daily INR budget.",
                style = MaterialTheme.typography.bodySmall,
                color = MutedSlate
            )
        }

        item {
            VitalCard(containerColor = SoftSageSurface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Remaining Protein Today", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text("${"%.0f".format(remaining)} g", style = MaterialTheme.typography.displayMedium, color = ForestSage)
                        }
                        StatusPill(label = "Target ${target}g")
                    }

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("VEG" to "Veg", "EGGETARIAN" to "Egg + Veg", "NON_VEG" to "Non-Veg", "VEGAN" to "Vegan").forEach { (k, label) ->
                            FilterChip(
                                selected = selectedDiet == k,
                                onClick = { selectedDiet = k },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestSage,
                                    selectedLabelColor = PureWhite
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Daily food budget (₹ INR)") },
                        leadingIcon = { Icon(Icons.Rounded.CurrencyRupee, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Button(
                        onClick = {
                            viewModel.fetchBudgetRecommendations(
                                customBudgetInr = budgetText.toIntOrNull()?.coerceIn(50, 5000),
                                customDiet = selectedDiet
                            )
                        },
                        enabled = budgetState !is UiState.Loading,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("generate_budget_plan_button")
                    ) {
                        if (budgetState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate AI Meal Recommendations", color = PureWhite)
                        }
                    }
                }
            }
        }

        when (val state = budgetState) {
            is UiState.Error -> {
                item {
                    VitalCard(containerColor = TerracottaContainer) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = TerracottaAlert)
                            Spacer(Modifier.width(10.dp))
                            Text(state.message, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                        }
                    }
                }
            }

            is UiState.Success -> {
                val res = state.data
                item {
                    VitalCard {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ForestSage, modifier = Modifier.size(16.dp))
                                Text("AI Plan (${res.modelUsed})", style = MaterialTheme.typography.labelMedium, color = ForestSage)
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(res.summary, style = MaterialTheme.typography.bodyMedium, color = CharcoalInk)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Prices shown are approximate local INR estimates; whole foods prioritized over supplements.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }
                }

                items(res.options) { opt ->
                    val tierColor = when (opt.tier) {
                        "LOW" -> ForestSage
                        "MEDIUM" -> WarmAmber
                        else -> CharcoalInk
                    }
                    val tierBg = when (opt.tier) {
                        "LOW" -> LightSageContainer
                        "MEDIUM" -> WarmAmberContainer
                        else -> SoftSageSurface
                    }
                    VitalCard {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill("${opt.tier} BUDGET", containerColor = tierBg, contentColor = tierColor)
                                Text(
                                    "Est. ${formatInr(opt.estimatedCostInr)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CharcoalInk
                                )
                            }
                            Text(opt.foodName, style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                            Text("${opt.portion} · ${"%.1f".format(opt.proteinG)}g protein · ${opt.calories} kcal", style = MaterialTheme.typography.bodySmall, color = ForestSage)
                            Text("Prep: ${opt.prepMethod}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            Text("Alt: ${opt.budgetAlternative}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            OutlinedButton(
                                onClick = {
                                    viewModel.logMeal(
                                        category = "SNACK",
                                        name = opt.foodName,
                                        servingLabel = opt.portion,
                                        servings = 1.0,
                                        calories = opt.calories,
                                        proteinG = opt.proteinG,
                                        carbsG = 12.0,
                                        fatG = 6.0,
                                        fiberG = 3.0,
                                        source = "MANUAL",
                                        notes = "Logged from AI Budget Advisor (est. ${formatInr(opt.estimatedCostInr)})"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = ForestSage, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Log to Diary", color = ForestSage)
                            }
                        }
                    }
                }
            }

            is UiState.Idle -> {
                item {
                    VitalCard {
                        EmptyStateBlock(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "Tap above for personalized options",
                            subtitle = "Gemini will craft Low, Medium, and High budget Indian combinations respecting your diet & allergies."
                        )
                    }
                }
            }

            is UiState.Loading -> Unit
        }

        // Offline cost-per-protein reference list
        item {
            Text(
                "Lowest-Cost Indian Protein Reference (Est.)",
                style = MaterialTheme.typography.titleMedium,
                color = CharcoalInk,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        items(referenceAffordable, key = { it.name }) { item ->
            VitalCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                        Text(
                            "${item.servingLabel} · ${"%.0f".format(item.proteinG)}g P · Est. ${formatInr(item.estimatedPriceInr)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MutedSlate
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.logMeal(
                                item.category, item.name, item.servingLabel, 1.0,
                                item.calories, item.proteinG, item.carbsG, item.fatG, item.fiberG, "DATABASE"
                            )
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Log", color = ForestSage) }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
