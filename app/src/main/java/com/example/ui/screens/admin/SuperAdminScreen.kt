package com.example.ui.screens.admin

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.ui.theme.TerracottaAlert
import com.example.ui.theme.TerracottaContainer
import com.example.viewmodel.SuperAdminViewModel

@Composable
fun SuperAdminScreen(
    viewModel: SuperAdminViewModel,
    onBack: () -> Unit
) {
    val gyms by viewModel.allGyms.collectAsStateWithLifecycle()
    val aiLogs by viewModel.aiLogs.collectAsStateWithLifecycle()
    val tickets by viewModel.tickets.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CanvasOffWhite)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Super Admin", style = MaterialTheme.typography.headlineLarge, color = CharcoalInk)
                    Text("Platform tenants, AI usage & support", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                }
                OutlinedButton(onClick = onBack, modifier = Modifier.height(48.dp)) {
                    Text("Exit", color = CharcoalInk)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Gyms (${gyms.size})", "AI Logs (${aiLogs.size})", "Tickets (${tickets.size})").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = tab == idx,
                        onClick = { tab = idx },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = ForestSage, selectedLabelColor = PureWhite)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatMiniTile("Active Gyms", "${gyms.count { it.status == "ACTIVE" }}", ForestSage, Modifier.weight(1f))
                    StatMiniTile("AI Calls (OK)", "${aiLogs.count { it.success }} / ${aiLogs.size}", CharcoalInk, Modifier.weight(1f))
                }
            }

            when (tab) {
                0 -> {
                    if (gyms.isEmpty()) {
                        item {
                            VitalCard {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.AdminPanelSettings,
                                    title = "No registered gyms yet",
                                    subtitle = "Gyms created in Owner Console appear here immediately."
                                )
                            }
                        }
                    } else {
                        items(gyms, key = { it.id }) { gym ->
                            VitalCard {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column {
                                            Text(gym.name, style = MaterialTheme.typography.titleMedium)
                                            Text("Code: ${gym.joinCode} · ${gym.city.ifBlank { "India" }}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                        }
                                        StatusPill(
                                            gym.status,
                                            containerColor = if (gym.status == "ACTIVE") LightSageContainer else TerracottaContainer,
                                            contentColor = if (gym.status == "ACTIVE") ForestSage else TerracottaAlert
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("FREE", "PRO", "ENTERPRISE").forEach { plan ->
                                            FilterChip(
                                                selected = gym.subscriptionPlan == plan,
                                                onClick = { viewModel.updateGymPlan(gym, plan) },
                                                label = { Text(plan) }
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { viewModel.updateGymStatus(gym, if (gym.status == "ACTIVE") "SUSPENDED" else "ACTIVE") },
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(
                                                if (gym.status == "ACTIVE") "Suspend" else "Activate",
                                                color = if (gym.status == "ACTIVE") TerracottaAlert else ForestSage
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    items(aiLogs.take(40), key = { it.id }) { log ->
                        VitalCard {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("${log.feature} · ${log.modelUsed}", style = MaterialTheme.typography.titleSmall)
                                    Text("${log.dateKey} · uid: ${log.userId.take(8)}", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                                StatusPill(
                                    if (log.success) "OK" else "ERR",
                                    containerColor = if (log.success) LightSageContainer else TerracottaContainer,
                                    contentColor = if (log.success) ForestSage else TerracottaAlert
                                )
                            }
                        }
                    }
                }

                else -> {
                    items(tickets, key = { it.id }) { t ->
                        VitalCard {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(t.subject, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(t.status)
                                }
                                Text(t.body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { viewModel.updateTicketStatus(t, "IN_PROGRESS") }, modifier = Modifier.height(48.dp)) {
                                        Text("In Progress")
                                    }
                                    OutlinedButton(onClick = { viewModel.updateTicketStatus(t, "RESOLVED") }, modifier = Modifier.height(48.dp)) {
                                        Text("Resolve", color = ForestSage)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}
