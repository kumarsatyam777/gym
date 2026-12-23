package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiUsageLog
import com.example.data.Gym
import com.example.data.GymRepository
import com.example.data.PreviewSeedData
import com.example.data.SupportTicket
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SuperAdminViewModel(
    private val gymRepo: GymRepository,
    val isPreviewMode: Boolean = false
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val previewGyms = MutableStateFlow(PreviewSeedData.allGyms())
    private val previewAiLogs = MutableStateFlow(PreviewSeedData.aiLogs())
    private val previewTickets = MutableStateFlow(PreviewSeedData.supportTickets())

    val allGyms: StateFlow<List<Gym>> = if (isPreviewMode) {
        previewGyms.asStateFlow()
    } else {
        gymRepo.observeAllGyms()
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                Log.w(TAG, "Error loading gyms for super admin", fsError ?: e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val aiLogs: StateFlow<List<AiUsageLog>> = if (isPreviewMode) {
        previewAiLogs.asStateFlow()
    } else {
        gymRepo.observeAllAiLogs()
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                Log.w(TAG, "Error loading AI logs", fsError ?: e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val tickets: StateFlow<List<SupportTicket>> = if (isPreviewMode) {
        previewTickets.asStateFlow()
    } else {
        gymRepo.observeAllSupportTickets()
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                Log.w(TAG, "Error loading support tickets", fsError ?: e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun updateGymStatus(gym: Gym, newStatus: String) {
        if (isPreviewMode) {
            previewGyms.value = previewGyms.value.map { if (it.id == gym.id) it.copy(status = newStatus) else it }
            _toastMessage.value = "${gym.name} set to $newStatus (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.updateGymSubscription(gym.id, gym.subscriptionPlan, newStatus)
            _toastMessage.value = if (res.isSuccess) "${gym.name} set to $newStatus." else "Failed to update status."
        }
    }

    fun updateGymPlan(gym: Gym, newPlan: String) {
        if (isPreviewMode) {
            previewGyms.value = previewGyms.value.map { if (it.id == gym.id) it.copy(subscriptionPlan = newPlan) else it }
            _toastMessage.value = "${gym.name} plan updated to $newPlan (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.updateGymSubscription(gym.id, newPlan, gym.status)
            _toastMessage.value = if (res.isSuccess) "${gym.name} plan updated to $newPlan." else "Failed to update plan."
        }
    }

    fun updateTicketStatus(ticket: SupportTicket, newStatus: String) {
        if (isPreviewMode) {
            previewTickets.value = previewTickets.value.map { if (it.id == ticket.id) it.copy(status = newStatus) else it }
            _toastMessage.value = "Ticket marked $newStatus (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.updateTicketStatus(ticket.id, newStatus)
            _toastMessage.value = if (res.isSuccess) "Ticket marked $newStatus." else "Could not update ticket."
        }
    }

    private companion object {
        const val TAG = "SuperAdminVM"
    }
}
