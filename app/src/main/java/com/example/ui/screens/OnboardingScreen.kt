package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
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
import com.example.core.calculateFitnessTargets
import com.example.data.UserProfile
import com.example.ui.components.VitalCard
import com.example.ui.theme.CanvasOffWhite
import com.example.ui.theme.CharcoalInk
import com.example.ui.theme.ForestSage
import com.example.ui.theme.LightSageContainer
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftSageSurface

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    existingProfile: UserProfile?,
    defaultName: String,
    isBusy: Boolean,
    onSave: (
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
        shareWithGym: Boolean,
        joinCode: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(existingProfile?.displayName?.ifBlank { defaultName } ?: defaultName) }
    var role by remember { mutableStateOf(existingProfile?.role?.takeIf { it == "CLIENT" || it == "OWNER" } ?: "CLIENT") }
    var ageText by remember { mutableStateOf((existingProfile?.age ?: 24L).toString()) }
    var heightText by remember { mutableStateOf((existingProfile?.heightCm ?: 172.0).toInt().toString()) }
    var weightText by remember { mutableStateOf((existingProfile?.currentWeightKg ?: 70.0).toInt().toString()) }
    var targetWeightText by remember { mutableStateOf((existingProfile?.targetWeightKg ?: 68.0).toInt().toString()) }
    var activityLevel by remember { mutableStateOf(existingProfile?.activityLevel ?: "MODERATE") }
    var fitnessGoal by remember { mutableStateOf(existingProfile?.fitnessGoal ?: "MUSCLE_GAIN") }
    var dietPref by remember { mutableStateOf(existingProfile?.dietPreference ?: "VEG") }
    var budgetText by remember { mutableStateOf((existingProfile?.dailyBudgetInr ?: 250L).toString()) }
    var allergies by remember { mutableStateOf(existingProfile?.allergies.orEmpty()) }
    var joinCode by remember { mutableStateOf("") }

    val age = ageText.toIntOrNull() ?: 24
    val height = heightText.toDoubleOrNull() ?: 172.0
    val weight = weightText.toDoubleOrNull() ?: 70.0
    val calc = remember(age, height, weight, activityLevel, fitnessGoal) {
        calculateFitnessTargets(age, height, weight, activityLevel, fitnessGoal)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 560.dp)) {
            Text(
                text = "Personalize VitalSync",
                style = MaterialTheme.typography.displayMedium,
                color = CharcoalInk
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Choose your experience and set transparent, editable daily fitness targets.",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )

            Spacer(Modifier.height(18.dp))

            VitalCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Account Mode", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        RoleChip("CLIENT", "Gym Member", role == "CLIENT") { role = "CLIENT" }
                        RoleChip("OWNER", "Gym Owner / Admin", role == "OWNER") { role = "OWNER" }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                    )
                    if (role == "CLIENT") {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it.uppercase() },
                            label = { Text("Gym Join Code (optional)") },
                            placeholder = { Text("e.g. IRON2026") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            VitalCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Body Metrics & Goal", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { ageText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Age") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { heightText = it.filter(Char::isDigit).take(3) },
                            label = { Text("Height (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Weight (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = targetWeightText,
                            onValueChange = { targetWeightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) },
                            label = { Text("Target (kg)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text("Fitness Goal", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("FAT_LOSS" to "Fat Loss", "MUSCLE_GAIN" to "Muscle Gain", "STRENGTH" to "Strength", "MAINTENANCE" to "Maintain").forEach { (key, label) ->
                            FilterChip(
                                selected = fitnessGoal == key,
                                onClick = { fitnessGoal = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LightSageContainer,
                                    selectedLabelColor = ForestSage
                                )
                            )
                        }
                    }

                    Text("Activity Level", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("LIGHT" to "Light", "MODERATE" to "Moderate", "ACTIVE" to "Active", "ATHLETE" to "Athlete").forEach { (key, label) ->
                            FilterChip(
                                selected = activityLevel == key,
                                onClick = { activityLevel = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LightSageContainer,
                                    selectedLabelColor = ForestSage
                                )
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            VitalCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Indian Diet & Budget", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("VEG" to "Veg", "EGGETARIAN" to "Egg + Veg", "NON_VEG" to "Non-Veg", "VEGAN" to "Vegan").forEach { (key, label) ->
                            FilterChip(
                                selected = dietPref == key,
                                onClick = { dietPref = key },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LightSageContainer,
                                    selectedLabelColor = ForestSage
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it.filter(Char::isDigit).take(4) },
                        label = { Text("Daily food budget (₹ INR)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = allergies,
                        onValueChange = { allergies = it },
                        label = { Text("Allergies / restrictions (optional)") },
                        placeholder = { Text("e.g. Lactose, peanuts") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Transparent calculated target preview
            VitalCard(containerColor = SoftSageSurface) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estimated Daily Targets (Mifflin-St Jeor)", style = MaterialTheme.typography.titleSmall, color = ForestSage)
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Protein", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text("${calc.proteinTargetG} g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = CharcoalInk)
                        }
                        Column {
                            Text("Calories", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text("${calc.calorieTargetKcal} kcal", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = CharcoalInk)
                        }
                        Column {
                            Text("Water", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text("${"%.1f".format(calc.waterTargetMl / 1000.0)} L", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = CharcoalInk)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Transparent baseline formula — you can customize these targets anytime in Profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedSlate
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            Button(
                onClick = {
                    onSave(
                        name.ifBlank { defaultName.ifBlank { "Member" } },
                        role,
                        age.coerceIn(14, 95),
                        height.coerceIn(120.0, 230.0),
                        weight.coerceIn(30.0, 220.0),
                        targetWeightText.toDoubleOrNull()?.coerceIn(30.0, 220.0) ?: weight,
                        activityLevel,
                        fitnessGoal,
                        dietPref,
                        (budgetText.toIntOrNull() ?: 250).coerceIn(50, 5000),
                        calc.proteinTargetG,
                        calc.calorieTargetKcal,
                        calc.waterTargetMl,
                        allergies,
                        existingProfile?.shareNutritionWithGym ?: false,
                        joinCode.trim()
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_continue_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = PureWhite, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (role == "OWNER") "Launch Owner Console" else "Open AI Food Scanner",
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun RoleChip(
    key: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = ForestSage,
            selectedLabelColor = PureWhite
        ),
        modifier = Modifier.testTag("role_chip_$key")
    )
}
