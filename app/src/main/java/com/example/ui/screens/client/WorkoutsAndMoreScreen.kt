package com.example.ui.screens.client

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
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
import com.example.viewmodel.MemberViewModel
import kotlinx.coroutines.delay

@Composable
fun WorkoutsAndMoreScreen(
    viewModel: MemberViewModel,
    isSuperAdminEmail: Boolean,
    isPreviewMode: Boolean = false,
    onSwitchToOwner: () -> Unit,
    onSwitchToSuperAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val gymBundle by viewModel.linkedGymBundle.collectAsStateWithLifecycle()

    var subTab by remember { mutableIntStateOf(0) } // 0=Workouts, 1=My Gym, 2=Profile
    var showLogWorkout by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var joinCodeInput by remember { mutableStateOf("") }

    // Live rest countdown timer
    var restSecondsLeft by remember { mutableIntStateOf(0) }
    LaunchedEffect(restSecondsLeft) {
        if (restSecondsLeft > 0) {
            delay(1000L)
            restSecondsLeft -= 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text("Train, Gym & Profile", style = MaterialTheme.typography.headlineLarge, color = CharcoalInk)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Workouts", "My Gym", "Profile").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = subTab == idx,
                        onClick = { subTab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestSage,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.testTag("more_tab_$idx")
                    )
                }
            }
        }

        when (subTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Built-in Rest Timer
                    item {
                        VitalCard(containerColor = SoftSageSurface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Timer, contentDescription = null, tint = ForestSage)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("Rest Timer", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (restSecondsLeft > 0) "${restSecondsLeft}s remaining" else "Tap to start rest interval",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ForestSage
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(45, 60, 90).forEach { sec ->
                                        OutlinedButton(
                                            onClick = { restSecondsLeft = sec },
                                            modifier = Modifier.height(48.dp)
                                        ) { Text("${sec}s", style = MaterialTheme.typography.labelSmall, color = ForestSage) }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { showLogWorkout = true },
                            colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("log_workout_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = PureWhite)
                            Spacer(Modifier.width(6.dp))
                            Text("Log Workout Session", color = PureWhite)
                        }
                    }

                    item { Text("Quick Workout Templates", style = MaterialTheme.typography.titleMedium) }
                    items(IndianFoodCatalog.exerciseTemplates.entries.toList(), key = { it.key }) { (title, list) ->
                        VitalCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(title, style = MaterialTheme.typography.titleSmall, color = CharcoalInk)
                                    OutlinedButton(
                                        onClick = { viewModel.logWorkout(title, "STRENGTH", 45, 3200, list, "Completed from template") },
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = ForestSage, modifier = Modifier.size(16.dp))
                                        Text("Log", color = ForestSage)
                                    }
                                }
                                list.forEach { ex ->
                                    Text("• $ex", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                            }
                        }
                    }

                    item { Text("Workout History", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 6.dp)) }
                    if (workouts.isEmpty()) {
                        item {
                            VitalCard {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.FitnessCenter,
                                    title = "No sessions logged yet",
                                    subtitle = "Complete a template above or log your custom training session."
                                )
                            }
                        }
                    } else {
                        items(workouts, key = { it.id }) { wk ->
                            VitalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(wk.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${wk.dateKey} · ${wk.durationMinutes} min · ${wk.totalVolumeKg} kg vol",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MutedSlate
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteWorkout(wk.id) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete workout", tint = MutedSlate)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(148.dp)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_gym_banner),
                                contentDescription = "VitalSync gym studio banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    if (gymBundle.gym == null) {
                        item {
                            VitalCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Connect to Your Gym", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Enter the join code shared by your gym owner to sync membership status, announcements, receipts, and payment reminders.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSlate
                                    )
                                    OutlinedTextField(
                                        value = joinCodeInput,
                                        onValueChange = { joinCodeInput = it.uppercase() },
                                        label = { Text("Gym Join Code") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("join_gym_code_input")
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.joinGym(joinCodeInput)
                                            joinCodeInput = ""
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("join_gym_button")
                                    ) { Text("Connect Gym", color = PureWhite) }
                                }
                            }
                        }
                    } else {
                        val gym = gymBundle.gym!!
                        val mem = gymBundle.membership
                        item {
                            VitalCard {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(gym.name, style = MaterialTheme.typography.titleLarge, color = CharcoalInk)
                                        StatusPill(mem?.status ?: "ACTIVE")
                                    }
                                    if (gym.city.isNotBlank()) Text("${gym.city} · ${gym.contactPhone}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    if (gym.upiId.isNotBlank()) Text("UPI Payment ID: ${gym.upiId}", style = MaterialTheme.typography.bodySmall, color = ForestSage, fontWeight = FontWeight.Medium)
                                    if (mem != null) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Plan: ${mem.planName}", style = MaterialTheme.typography.bodyMedium)
                                            Text("Expires: ${mem.expiryDateKey.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        }
                                        if (mem.amountDueInr > 0) {
                                            VitalCard(containerColor = TerracottaContainer) {
                                                Text(
                                                    "Pending Balance: ${formatInr(mem.amountDueInr.toInt())} · Please settle via UPI/Cash at desk.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = TerracottaAlert,
                                                    modifier = Modifier.padding(10.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (gymBundle.reminders.isNotEmpty()) {
                            item { Text("Payment Reminders", style = MaterialTheme.typography.titleMedium) }
                            items(gymBundle.reminders, key = { it.id }) { rem ->
                                VitalCard(containerColor = TerracottaContainer) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(rem.title, style = MaterialTheme.typography.titleSmall, color = TerracottaAlert)
                                        Text(rem.message, style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                                    }
                                }
                            }
                        }

                        item { Text("Gym Announcements", style = MaterialTheme.typography.titleMedium) }
                        if (gymBundle.announcements.isEmpty()) {
                            item { Text("No announcements yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate) }
                        } else {
                            items(gymBundle.announcements, key = { it.id }) { ann ->
                                VitalCard {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(ann.title, style = MaterialTheme.typography.titleSmall)
                                            StatusPill(ann.category)
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(ann.body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                }
                            }
                        }

                        item { Text("Payment Receipts", style = MaterialTheme.typography.titleMedium) }
                        if (gymBundle.payments.isEmpty()) {
                            item { Text("No recorded payments yet.", style = MaterialTheme.typography.bodySmall, color = MutedSlate) }
                        } else {
                            items(gymBundle.payments, key = { it.id }) { pay ->
                                VitalCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = ForestSage)
                                            Spacer(Modifier.width(8.dp))
                                            Column {
                                                Text(pay.receiptNo, style = MaterialTheme.typography.titleSmall)
                                                Text("${pay.dateKey} · ${pay.method}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                            }
                                        }
                                        Text(formatInr(pay.amountInr.toInt()), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ForestSage)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        VitalCard {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_member_avatar),
                                    contentDescription = "Member avatar",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(64.dp).clip(CircleShape)
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(profile?.displayName ?: "Member", style = MaterialTheme.typography.titleLarge)
                                    Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    Spacer(Modifier.height(4.dp))
                                    StatusPill(profile?.role ?: "CLIENT")
                                }
                            }
                        }
                    }

                    item {
                        VitalCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Privacy & Consent", style = MaterialTheme.typography.titleSmall)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Share nutrition with gym coach", style = MaterialTheme.typography.bodyMedium)
                                        Text("Your food diary stays private unless enabled.", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                    Switch(
                                        checked = profile?.shareNutritionWithGym ?: false,
                                        onCheckedChange = { viewModel.toggleConsentShareNutrition(it) }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        VitalCard {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSwitchToOwner,
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("switch_owner_mode_button")
                                ) {
                                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = PureWhite)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Open Gym Owner Console", color = PureWhite)
                                }
                                if (isSuperAdminEmail || isPreviewMode) {
                                    OutlinedButton(
                                        onClick = onSwitchToSuperAdmin,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("switch_super_admin_button")
                                    ) {
                                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, tint = CharcoalInk)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isPreviewMode) "Preview Super Admin Console" else "Open Super Admin Console",
                                            color = CharcoalInk
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showSupportDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp)
                                ) {
                                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ForestSage)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Contact Support", color = ForestSage)
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                                ) {
                                    Icon(
                                        if (isPreviewMode) Icons.Rounded.Login else Icons.Rounded.Logout,
                                        contentDescription = null,
                                        tint = if (isPreviewMode) ForestSage else TerracottaAlert
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (isPreviewMode) "Sign In with Google" else "Sign Out",
                                        color = if (isPreviewMode) ForestSage else TerracottaAlert
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }
        }
    }

    if (showLogWorkout) {
        var title by remember { mutableStateOf("") }
        var duration by remember { mutableStateOf("45") }
        var volume by remember { mutableStateOf("2500") }
        var notes by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogWorkout = false },
            title = { Text("Log Workout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Session title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = volume, onValueChange = { volume = it.filter(Char::isDigit) }, label = { Text("Volume kg") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("PRs / Notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logWorkout(title.ifBlank { "Training Session" }, "STRENGTH", duration.toIntOrNull() ?: 45, volume.toIntOrNull() ?: 0, emptyList(), notes)
                        showLogWorkout = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Save", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showLogWorkout = false }) { Text("Cancel") } }
        )
    }

    if (showSupportDialog) {
        var subject by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Submit Support Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("How can we help?") }, modifier = Modifier.fillMaxWidth().height(110.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (subject.isNotBlank() && body.length >= 4) {
                            viewModel.submitSupport(subject, body)
                            showSupportDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Submit", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") } }
        )
    }
}
