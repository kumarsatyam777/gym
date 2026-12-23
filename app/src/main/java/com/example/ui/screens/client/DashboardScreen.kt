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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.formatInr
import com.example.core.shortDayLabel
import com.example.data.UiState
import com.example.ui.components.CircularMacroRing
import com.example.ui.components.EmptyStateBlock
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
import com.example.ui.theme.SoftSageSurface
import com.example.ui.theme.TerracottaAlert
import com.example.ui.theme.TerracottaContainer
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WaterContainerBlue
import com.example.ui.theme.WaterSlateBlue
import com.example.viewmodel.MemberViewModel

@Composable
fun DashboardScreen(
    viewModel: MemberViewModel,
    onOpenScanner: () -> Unit,
    onOpenBudget: () -> Unit,
    onOpenDiary: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val summary by viewModel.todaySummary.collectAsStateWithLifecycle()
    val waterMl by viewModel.todayWaterMl.collectAsStateWithLifecycle()
    val meals by viewModel.meals.collectAsStateWithLifecycle()
    val selectedDate by viewModel.selectedDateKey.collectAsStateWithLifecycle()
    val gymBundle by viewModel.linkedGymBundle.collectAsStateWithLifecycle()

    val proteinTarget = (profile?.proteinTargetG ?: 120L).toInt().coerceAtLeast(1)
    val calorieTarget = (profile?.calorieTargetKcal ?: 2200L).toInt().coerceAtLeast(1)
    val waterTarget = (profile?.waterTargetMl ?: 3000L).toInt().coerceAtLeast(1)
    val proteinRemaining = (proteinTarget - summary.proteinG).coerceAtLeast(0.0)
    val proteinPct = ((summary.proteinG / proteinTarget) * 100).toInt().coerceIn(0, 200)
    val todayMeals = meals.filter { it.dateKey == selectedDate }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Hi, ${profile?.displayName?.split(" ")?.firstOrNull() ?: "Athlete"}",
                        style = MaterialTheme.typography.headlineLarge,
                        color = CharcoalInk
                    )
                    Text(
                        text = "${shortDayLabel(selectedDate)} · ${profile?.gymName?.ifBlank { "Personal Fitness" } ?: "Personal Fitness"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
                StatusPill(label = "$proteinPct% Protein")
            }
        }

        // Urgent Gym Payment Reminder Banner (when owner sends reminder or dues exist)
        val latestReminder = gymBundle.reminders.firstOrNull()
        val pendingAmount = gymBundle.membership?.amountDueInr?.toInt() ?: 0
        if (latestReminder != null || pendingAmount > 0) {
            item {
                VitalCard(containerColor = TerracottaContainer, borderColor = TerracottaAlert.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "Gym payment reminder",
                            tint = TerracottaAlert,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = latestReminder?.title ?: "Membership Due Pending",
                                style = MaterialTheme.typography.titleSmall,
                                color = TerracottaAlert
                            )
                            Text(
                                text = latestReminder?.message
                                    ?: "Pending amount: ${formatInr(pendingAmount)}. Check Gym tab for UPI/payment details.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CharcoalInk
                            )
                        }
                    }
                }
            }
        }

        // Hero Protein Ring Card
        item {
            VitalCard {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CircularMacroRing(
                            progress = (summary.proteinG / proteinTarget).toFloat(),
                            ringColor = ForestSage,
                            size = 138.dp,
                            strokeWidth = 13.dp
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${"%.0f".format(summary.proteinG)}g",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = CharcoalInk
                                )
                                Text(
                                    text = "of ${proteinTarget}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate
                                )
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            MacroRow("Remaining", "${"%.0f".format(proteinRemaining)} g", ForestSage)
                            MacroRow("Goal Completion", "$proteinPct%", CharcoalInk)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = "${summary.calories} / $calorieTarget kcal",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CharcoalInk
                                )
                            }
                            Text(
                                text = "${summary.mealsCount} meals logged today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MacroBar("Carbs", summary.carbsG, 250.0, CarbsGold, Modifier.weight(1f))
                        MacroBar("Fat", summary.fatG, 75.0, FatPlum, Modifier.weight(1f))
                        MacroBar("Fiber", summary.fiberG, 30.0, ForestSage, Modifier.weight(1f))
                    }

                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onOpenScanner,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_scan_button")
                        ) {
                            Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Scan Meal", color = PureWhite)
                        }
                        FilledTonalButton(
                            onClick = onOpenBudget,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = LightSageContainer, contentColor = ForestSage),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("dashboard_budget_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Bridge Gap")
                        }
                    }
                }
            }
        }

        // Water Tracker Quick Widget
        item {
            VitalCard(containerColor = WaterContainerBlue.copy(alpha = 0.55f), borderColor = WaterSlateBlue.copy(alpha = 0.2f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.WaterDrop, contentDescription = "Water tracker", tint = WaterSlateBlue)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Hydration", style = MaterialTheme.typography.titleMedium, color = CharcoalInk)
                                Text(
                                    "${waterMl} ml / $waterTarget ml",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WaterSlateBlue
                                )
                            }
                        }
                        StatusPill(
                            label = "${((waterMl.toDouble() / waterTarget) * 100).toInt().coerceAtMost(150)}%",
                            containerColor = PureWhite,
                            contentColor = WaterSlateBlue
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (waterMl.toFloat() / waterTarget.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                        color = WaterSlateBlue,
                        trackColor = PureWhite.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(250 to "Glass", 500 to "Bottle", 750 to "Shaker").forEach { (ml, lbl) ->
                            OutlinedButton(
                                onClick = { viewModel.addWater(ml, lbl) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("add_water_${ml}_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = WaterSlateBlue, modifier = Modifier.size(16.dp))
                                Text("${ml}ml", style = MaterialTheme.typography.labelMedium, color = WaterSlateBlue)
                            }
                        }
                    }
                }
            }
        }

        // Today's Meals Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Meals", style = MaterialTheme.typography.titleLarge, color = CharcoalInk)
                OutlinedButton(
                    onClick = onOpenDiary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Full Diary", color = ForestSage)
                }
            }
        }

        if (todayMeals.isEmpty()) {
            item {
                VitalCard {
                    EmptyStateBlock(
                        icon = Icons.Rounded.CameraAlt,
                        title = "No meals logged yet",
                        subtitle = "Tap Scan Meal to photograph your plate or open Full Diary to add Indian foods manually."
                    )
                }
            }
        } else {
            items(todayMeals.take(5), key = { it.id }) { meal ->
                VitalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meal.name, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                            Text(
                                "${meal.category.lowercase().replaceFirstChar { it.uppercase() }} · ${meal.servingLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "${"%.1f".format(meal.proteinG)}g P",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = ForestSage
                            )
                            Text("${meal.calories} kcal", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        }
                    }
                }
            }
        }

        // Quick Gym Status Strip
        if (gymBundle.gym != null) {
            item {
                VitalCard(containerColor = SoftSageSurface) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(gymBundle.gym?.name.orEmpty(), style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                            Text(
                                "Plan: ${gymBundle.membership?.planName ?: "Active"} · Exp: ${gymBundle.membership?.expiryDateKey?.ifBlank { "—" } ?: "—"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate
                            )
                        }
                        StatusPill(label = gymBundle.membership?.status ?: "ACTIVE")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun MacroRow(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun MacroBar(
    label: String,
    value: Double,
    goal: Double,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            Text("${"%.0f".format(value)}g", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = CharcoalInk)
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { (value / goal).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
            color = color,
            trackColor = LightSageContainer
        )
    }
}
