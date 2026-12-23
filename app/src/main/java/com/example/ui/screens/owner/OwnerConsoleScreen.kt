package com.example.ui.screens.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.daysUntilDateKey
import com.example.core.formatInr
import com.example.core.todayDateKey
import com.example.data.GymMember
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.StatMiniTile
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
import com.example.viewmodel.OwnerViewModel

@Composable
fun OwnerConsoleScreen(
    viewModel: OwnerViewModel,
    onSwitchToClient: () -> Unit
) {
    val activeGym by viewModel.activeGym.collectAsStateWithLifecycle()
    val metrics by viewModel.metrics.collectAsStateWithLifecycle()
    val members by viewModel.members.collectAsStateWithLifecycle()
    val plans by viewModel.plans.collectAsStateWithLifecycle()
    val payments by viewModel.payments.collectAsStateWithLifecycle()
    val attendance by viewModel.attendance.collectAsStateWithLifecycle()
    val announcements by viewModel.announcements.collectAsStateWithLifecycle()
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val staff by viewModel.staff.collectAsStateWithLifecycle()

    if (activeGym == null) {
        CreateGymSetupView(viewModel = viewModel, onBackToClient = onSwitchToClient)
        return
    }

    val gym = activeGym!!
    var tab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Members, 2=Payments, 3=Attend, 4=Ops
    var search by remember { mutableStateOf("") }
    var showAddMember by remember { mutableStateOf(false) }
    var paymentTarget by remember { mutableStateOf<GymMember?>(null) }
    var showAddPlan by remember { mutableStateOf(false) }
    var showAddAnnouncement by remember { mutableStateOf(false) }
    var showAddStaff by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(gym.name, style = MaterialTheme.typography.headlineMedium, color = CharcoalInk)
                    Text("Owner Console · Join Code: ${gym.joinCode}", style = MaterialTheme.typography.bodySmall, color = ForestSage, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(onClick = onSwitchToClient, modifier = Modifier.height(48.dp).testTag("switch_client_mode_button")) {
                    Text("Member", color = ForestSage)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Overview", "Members", "Payments", "Attendance", "Plans & Ops").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestSage,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.testTag("owner_tab_$idx")
                    )
                }
            }
        }

        when (tab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        VitalCard(containerColor = SoftSageSurface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = ForestSage)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("Member Invite Code", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                                        Text(gym.joinCode, style = MaterialTheme.typography.headlineMedium, color = ForestSage, fontWeight = FontWeight.Bold)
                                    }
                                }
                                StatusPill("${gym.subscriptionPlan} PLAN")
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniTile("Total Members", "${metrics.totalMembers}", CharcoalInk, Modifier.weight(1f))
                            StatMiniTile("Active", "${metrics.activeMembers}", ForestSage, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniTile("Today Collection", formatInr(metrics.todayCollectionsInr), ForestSage, Modifier.weight(1f))
                            StatMiniTile("Monthly Revenue", formatInr(metrics.monthlyCollectionsInr), CharcoalInk, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniTile("Pending Dues", formatInr(metrics.pendingDuesInr), TerracottaAlert, Modifier.weight(1f))
                            StatMiniTile("Today Check-ins", "${metrics.todayAttendanceCount}", ForestSage, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniTile("Expiring (7d)", "${metrics.expiringSoonCount}", WarmAmber, Modifier.weight(1f))
                            StatMiniTile("Overdue / Expired", "${metrics.overdueCount + metrics.expiredCount}", TerracottaAlert, Modifier.weight(1f))
                        }
                    }

                    val dueMembers = members.filter {
                        it.amountDueInr > 0L || (daysUntilDateKey(it.expiryDateKey) ?: 99) <= 7
                    }
                    if (dueMembers.isNotEmpty()) {
                        item { Text("Action Needed · Reminders", style = MaterialTheme.typography.titleMedium) }
                        items(dueMembers.take(5), key = { "due_${it.id}" }) { m ->
                            VitalCard(containerColor = WarmAmberContainer) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(m.fullName, style = MaterialTheme.typography.titleSmall)
                                        Text("Due: ${formatInr(m.amountDueInr.toInt())} · Exp: ${m.expiryDateKey}", style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                                    }
                                    OutlinedButton(onClick = { viewModel.sendReminder(m) }, modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remind", color = WarmAmber)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showAddMember = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = PureWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Add Member", color = PureWhite)
                            }
                            OutlinedButton(
                                onClick = { showAddAnnouncement = true },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = ForestSage, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Announce", color = ForestSage)
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            1 -> {
                val filtered = members.filter { search.isBlank() || it.fullName.contains(search, true) || it.phone.contains(search) }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = search,
                                onValueChange = { search = it },
                                placeholder = { Text("Search members...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { showAddMember = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                modifier = Modifier.height(54.dp).testTag("owner_add_member_button")
                            ) { Icon(Icons.Rounded.PersonAdd, contentDescription = "Add member", tint = PureWhite) }
                        }
                    }

                    if (filtered.isEmpty()) {
                        item {
                            VitalCard {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.People,
                                    title = "No members yet",
                                    subtitle = "Add your first member or share code ${gym.joinCode} so clients link automatically."
                                )
                            }
                        }
                    } else {
                        items(filtered, key = { it.id }) { m ->
                            VitalCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(m.fullName, style = MaterialTheme.typography.titleMedium)
                                            Text("${m.planName} · Exp: ${m.expiryDateKey.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                            if (m.phone.isNotBlank()) Text(m.phone, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                        }
                                        StatusPill(
                                            label = m.status,
                                            containerColor = if (m.status == "ACTIVE") LightSageContainer else TerracottaContainer,
                                            contentColor = if (m.status == "ACTIVE") ForestSage else TerracottaAlert
                                        )
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Payment: ${m.paymentStatus}", style = MaterialTheme.typography.bodySmall, color = CharcoalInk)
                                        Text("Due: ${formatInr(m.amountDueInr.toInt())}", style = MaterialTheme.typography.titleSmall, color = if (m.amountDueInr > 0) TerracottaAlert else ForestSage)
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(onClick = { paymentTarget = m }, modifier = Modifier.height(48.dp)) {
                                            Text("Collect", color = ForestSage)
                                        }
                                        OutlinedButton(onClick = { viewModel.renewMember(m, 30, 1500) }, modifier = Modifier.height(48.dp)) {
                                            Text("+30d Renew", color = CharcoalInk)
                                        }
                                        OutlinedButton(onClick = { viewModel.sendReminder(m) }, modifier = Modifier.height(48.dp)) {
                                            Text("Remind", color = WarmAmber)
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.setMemberStatus(m, if (m.status == "FROZEN") "ACTIVE" else "FROZEN") },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(if (m.status == "FROZEN") "Unfreeze" else "Freeze", color = MutedSlate)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(14.dp)) }
                }
            }

            2 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatMiniTile("Monthly Total", formatInr(metrics.monthlyCollectionsInr), ForestSage, Modifier.weight(1f))
                            StatMiniTile("Pending Dues", formatInr(metrics.pendingDuesInr), TerracottaAlert, Modifier.weight(1f))
                        }
                    }
                    item { Text("Payment Ledger & Receipts", style = MaterialTheme.typography.titleMedium) }
                    if (payments.isEmpty()) {
                        item {
                            VitalCard {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.Payments,
                                    title = "No payments logged",
                                    subtitle = "Open Members tab and tap Collect to record Cash, UPI, Bank, or Online payments."
                                )
                            }
                        }
                    } else {
                        items(payments.sortedByDescending { it.dateKey }, key = { it.id }) { p ->
                            VitalCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(p.memberName, style = MaterialTheme.typography.titleSmall)
                                        Text("${p.receiptNo} · ${p.dateKey} · ${p.method}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                    Text(formatInr(p.amountInr.toInt()), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ForestSage)
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                val today = todayDateKey()
                val todayRecords = attendance.filter { it.dateKey == today }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Text("Quick Check-In (${todayRecords.size} today)", style = MaterialTheme.typography.titleMedium) }
                    items(members.filter { it.status == "ACTIVE" }, key = { "ci_${it.id}" }) { m ->
                        val activeRec = todayRecords.firstOrNull { it.memberId == m.id && it.checkOutLabel.isBlank() }
                        VitalCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(m.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (activeRec != null) "Checked in at ${activeRec.checkInLabel}" else "Not currently inside",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (activeRec != null) ForestSage else MutedSlate
                                    )
                                }
                                if (activeRec != null) {
                                    OutlinedButton(onClick = { viewModel.checkOut(activeRec) }, modifier = Modifier.height(48.dp)) {
                                        Text("Check Out", color = TerracottaAlert)
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.checkInMember(m) },
                                        colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = PureWhite, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Check In", color = PureWhite)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Membership Plans", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showAddPlan = true }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Add Plan", color = ForestSage)
                            }
                        }
                    }
                    items(plans, key = { it.id }) { pl ->
                        VitalCard {
                            Row(modifier = Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text(pl.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${pl.durationDays} days · ${pl.description}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                                Text(formatInr(pl.priceInr.toInt()), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ForestSage)
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Trainers & Staff", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showAddStaff = true }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Add Staff", color = ForestSage)
                            }
                        }
                    }
                    items(staff, key = { it.id }) { s ->
                        VitalCard {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${s.fullName} · ${s.roleTitle}", style = MaterialTheme.typography.titleSmall)
                                Text("Permissions: ${s.permissions.joinToString()}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Announcements (${announcements.size})", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = { showAddAnnouncement = true }, modifier = Modifier.height(48.dp)) {
                                Text("New Post", color = ForestSage)
                            }
                        }
                    }
                    items(announcements, key = { it.id }) { a ->
                        VitalCard {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(a.title, style = MaterialTheme.typography.titleSmall)
                                Text(a.body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                        }
                    }

                    item { Text("Sent Reminders Log (${reminders.size})", style = MaterialTheme.typography.titleMedium) }
                    items(reminders.take(6), key = { it.id }) { r ->
                        VitalCard {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("${r.memberName} · ${r.kind}", style = MaterialTheme.typography.titleSmall)
                                Text(r.message, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMember) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var fee by remember { mutableStateOf(plans.firstOrNull()?.priceInr?.toString() ?: "1500") }
        var payStatus by remember { mutableStateOf("PENDING") }
        AlertDialog(
            onDismissRequest = { showAddMember = false },
            title = { Text("Add Gym Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = fee, onValueChange = { fee = it.filter(Char::isDigit) }, label = { Text("Plan fee (₹ INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("PAID", "PENDING", "PARTIAL").forEach { st ->
                            FilterChip(selected = payStatus == st, onClick = { payStatus = st }, label = { Text(st) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addMember(name, phone, email, plans.firstOrNull(), fee.toIntOrNull() ?: 1500, payStatus, "", "")
                            showAddMember = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Add", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showAddMember = false }) { Text("Cancel") } }
        )
    }

    paymentTarget?.let { target ->
        var amount by remember { mutableStateOf(target.amountDueInr.takeIf { it > 0 }?.toString() ?: "1500") }
        var method by remember { mutableStateOf("UPI") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { paymentTarget = null },
            title = { Text("Record Payment · ${target.fullName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter(Char::isDigit) }, label = { Text("Amount (₹ INR)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("UPI", "CASH", "BANK").forEach { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Reference / note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amount.toIntOrNull() ?: 0
                        if (amt > 0) {
                            viewModel.recordPayment(target, amt, method, note)
                            paymentTarget = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Save Receipt", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { paymentTarget = null }) { Text("Cancel") } }
        )
    }

    if (showAddPlan) {
        var name by remember { mutableStateOf("") }
        var days by remember { mutableStateOf("90") }
        var price by remember { mutableStateOf("3999") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddPlan = false },
            title = { Text("New Membership Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Plan name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = days, onValueChange = { days = it.filter(Char::isDigit) }, label = { Text("Days") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = price, onValueChange = { price = it.filter(Char::isDigit) }, label = { Text("Price ₹") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Benefits / notes") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addPlan(name, days.toIntOrNull() ?: 30, price.toIntOrNull() ?: 1500, 0, 0, desc)
                            showAddPlan = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Create", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showAddPlan = false }) { Text("Cancel") } }
        )
    }

    if (showAddAnnouncement) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddAnnouncement = false },
            title = { Text("Post Gym Announcement") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Message to members") }, modifier = Modifier.fillMaxWidth().height(110.dp))
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() && body.isNotBlank()) {
                            viewModel.postAnnouncement(title, body, "GENERAL")
                            showAddAnnouncement = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Publish", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showAddAnnouncement = false }) { Text("Cancel") } }
        )
    }

    if (showAddStaff) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var roleTitle by remember { mutableStateOf("Strength Coach") }
        AlertDialog(
            onDismissRequest = { showAddStaff = false },
            title = { Text("Add Trainer / Staff") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Role title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            viewModel.addStaff(name, phone, roleTitle, listOf("ATTENDANCE", "WORKOUTS", "VIEW_MEMBERS"))
                            showAddStaff = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestSage)
                ) { Text("Add", color = PureWhite) }
            },
            dismissButton = { TextButton(onClick = { showAddStaff = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun CreateGymSetupView(
    viewModel: OwnerViewModel,
    onBackToClient: () -> Unit
) {
    var gymName by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var upiId by remember { mutableStateOf("") }
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Rounded.FitnessCenter, contentDescription = null, tint = ForestSage, modifier = Modifier.size(36.dp))
        Text("Create Your Gym Workspace", style = MaterialTheme.typography.headlineLarge, color = CharcoalInk)
        Text("Set up your multi-tenant gym account, generate a unique member join code, and seed starter plans.", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)

        OutlinedTextField(value = gymName, onValueChange = { gymName = it }, label = { Text("Gym name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Contact email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = upiId, onValueChange = { upiId = it }, label = { Text("Gym UPI ID (for member payment instructions)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

        Button(
            onClick = { if (gymName.length >= 2) viewModel.createGym(gymName, city, phone, email, address, upiId) },
            enabled = !isBusy && gymName.length >= 2,
            colors = ButtonDefaults.buttonColors(containerColor = ForestSage),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("create_gym_submit_button")
        ) { Text("Create Gym Workspace", color = PureWhite) }

        OutlinedButton(onClick = onBackToClient, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Back to Member Mode", color = CharcoalInk)
        }
    }
}
