package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.addDaysToDateKey
import com.example.core.daysUntilDateKey
import com.example.core.friendlyFirestoreMessage
import com.example.core.todayDateKey
import com.example.data.Announcement
import com.example.data.AttendanceRecord
import com.example.data.Gym
import com.example.data.GymMember
import com.example.data.GymRepository
import com.example.data.MembershipPlan
import com.example.data.PaymentRecord
import com.example.data.PreviewSeedData
import com.example.data.ReminderRecord
import com.example.data.StaffMember
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class OwnerMetrics(
    val totalMembers: Int = 0,
    val activeMembers: Int = 0,
    val expiringSoonCount: Int = 0,
    val expiredCount: Int = 0,
    val todayCollectionsInr: Int = 0,
    val monthlyCollectionsInr: Int = 0,
    val pendingDuesInr: Int = 0,
    val overdueCount: Int = 0,
    val todayAttendanceCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class OwnerViewModel(
    private val gymRepo: GymRepository,
    private val ownerUid: String,
    val isPreviewMode: Boolean = false
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val previewGyms = MutableStateFlow(listOf(PreviewSeedData.gym()))
    private val previewMembers = MutableStateFlow(PreviewSeedData.members())
    private val previewPlans = MutableStateFlow(PreviewSeedData.plans())
    private val previewPayments = MutableStateFlow(PreviewSeedData.payments())
    private val previewAttendance = MutableStateFlow(PreviewSeedData.attendance())
    private val previewAnnouncements = MutableStateFlow(PreviewSeedData.announcements())
    private val previewReminders = MutableStateFlow(PreviewSeedData.reminders())
    private val previewStaff = MutableStateFlow(PreviewSeedData.staff())

    val ownedGyms: StateFlow<List<Gym>> = if (isPreviewMode) {
        previewGyms.asStateFlow()
    } else {
        gymRepo.observeOwnedGyms(ownerUid)
            .catch { e ->
                val fsError = generateSequence(e) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsError == null && e is CancellationException) throw e
                Log.w(TAG, "Error loading owned gyms", fsError ?: e)
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val activeGym: StateFlow<Gym?> = ownedGyms.flatMapLatest { list ->
        flowOf(list.firstOrNull())
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), if (isPreviewMode) previewGyms.value.firstOrNull() else null)

    val members: StateFlow<List<GymMember>> = if (isPreviewMode) {
        previewMembers.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymMembers(gym.id, ownerUid).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val plans: StateFlow<List<MembershipPlan>> = if (isPreviewMode) {
        previewPlans.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymPlans(gym.id).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val payments: StateFlow<List<PaymentRecord>> = if (isPreviewMode) {
        previewPayments.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymPayments(gym.id, ownerUid).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val attendance: StateFlow<List<AttendanceRecord>> = if (isPreviewMode) {
        previewAttendance.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymAttendance(gym.id, ownerUid).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val announcements: StateFlow<List<Announcement>> = if (isPreviewMode) {
        previewAnnouncements.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymAnnouncements(gym.id).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val reminders: StateFlow<List<ReminderRecord>> = if (isPreviewMode) {
        previewReminders.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymReminders(gym.id, ownerUid).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val staff: StateFlow<List<StaffMember>> = if (isPreviewMode) {
        previewStaff.asStateFlow()
    } else {
        activeGym.flatMapLatest { gym ->
            if (gym == null) flowOf(emptyList())
            else gymRepo.observeGymStaff(gym.id, ownerUid).catch { e ->
                if (e is CancellationException && e.cause !is FirebaseFirestoreException) throw e
                emit(emptyList())
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    val metrics: StateFlow<OwnerMetrics> = combine(members, payments, attendance) { mems, pays, atts ->
        val today = todayDateKey()
        val monthPrefix = today.take(7)
        val expiringSoon = mems.count { m ->
            val days = daysUntilDateKey(m.expiryDateKey)
            days != null && days in 0..7 && m.status != "FROZEN"
        }
        val expired = mems.count { m ->
            val days = daysUntilDateKey(m.expiryDateKey)
            m.status == "EXPIRED" || (days != null && days < 0)
        }
        val completedPays = pays.filter { it.status == "COMPLETED" }
        OwnerMetrics(
            totalMembers = mems.size,
            activeMembers = mems.count { it.status == "ACTIVE" },
            expiringSoonCount = expiringSoon,
            expiredCount = expired,
            todayCollectionsInr = completedPays.filter { it.dateKey == today }.sumOf { it.amountInr.toInt() },
            monthlyCollectionsInr = completedPays.filter { it.dateKey.startsWith(monthPrefix) }.sumOf { it.amountInr.toInt() },
            pendingDuesInr = mems.sumOf { it.amountDueInr.toInt() },
            overdueCount = mems.count { it.paymentStatus == "OVERDUE" || (it.amountDueInr > 0L && (daysUntilDateKey(it.expiryDateKey) ?: 1) < 0) },
            todayAttendanceCount = atts.count { it.dateKey == today }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), OwnerMetrics())

    fun clearToast() {
        _toastMessage.value = null
    }

    fun createGym(name: String, city: String, phone: String, email: String, address: String, upiId: String) {
        if (isPreviewMode) {
            previewGyms.value = listOf(
                Gym(
                    id = "preview_${UUID.randomUUID().toString().take(6)}",
                    ownerUid = ownerUid,
                    name = name,
                    joinCode = "DEMO99",
                    city = city,
                    contactPhone = phone,
                    contactEmail = email,
                    address = address,
                    upiId = upiId,
                    subscriptionPlan = "PRO",
                    status = "ACTIVE",
                    remindersEnabled = true,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
            _toastMessage.value = "Gym workspace updated (preview)."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = gymRepo.createGym(name, city, phone, email, address, upiId)
            _toastMessage.value = if (res.isSuccess) "Gym workspace created with starter plans!" else {
                friendlyFirestoreMessage(res.exceptionOrNull()!!, "Could not create gym.")
            }
            _isBusy.value = false
        }
    }

    fun addMember(
        fullName: String,
        phone: String,
        email: String,
        plan: MembershipPlan?,
        customPriceInr: Int,
        paymentStatus: String,
        assignedTrainer: String,
        notes: String
    ) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            val today = todayDateKey()
            val due = if (paymentStatus == "PAID") 0L else customPriceInr.toLong()
            val entry = GymMember(
                id = "gm_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                fullName = fullName,
                phone = phone,
                email = email,
                planId = plan?.id.orEmpty(),
                planName = plan?.name ?: "Monthly Standard",
                startDateKey = today,
                expiryDateKey = addDaysToDateKey(today, plan?.durationDays?.toInt() ?: 30),
                status = "ACTIVE",
                paymentStatus = paymentStatus,
                amountDueInr = due,
                assignedTrainer = assignedTrainer,
                notes = notes,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            previewMembers.value = listOf(entry) + previewMembers.value
            _toastMessage.value = "Added $fullName (preview)."
            return
        }
        viewModelScope.launch {
            val due = if (paymentStatus == "PAID") 0 else customPriceInr
            val res = gymRepo.addMember(
                gymId = gym.id,
                fullName = fullName,
                phone = phone,
                email = email,
                planId = plan?.id.orEmpty(),
                planName = plan?.name ?: "Monthly Standard",
                durationDays = plan?.durationDays?.toInt() ?: 30,
                amountDueInr = due,
                paymentStatus = paymentStatus,
                assignedTrainer = assignedTrainer,
                notes = notes
            )
            _toastMessage.value = if (res.isSuccess) "Added $fullName." else "Failed to add member."
        }
    }

    fun renewMember(member: GymMember, days: Int, feeInr: Int) {
        val gym = activeGym.value ?: return
        val base = if ((daysUntilDateKey(member.expiryDateKey) ?: -1) >= 0) member.expiryDateKey else todayDateKey()
        val newExpiry = addDaysToDateKey(base, days)
        if (isPreviewMode) {
            previewMembers.value = previewMembers.value.map {
                if (it.id == member.id) it.copy(
                    status = "ACTIVE",
                    expiryDateKey = newExpiry,
                    paymentStatus = if (feeInr > 0) "PENDING" else "PAID",
                    amountDueInr = it.amountDueInr + feeInr
                ) else it
            }
            _toastMessage.value = "Renewed ${member.fullName} until $newExpiry (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.updateMemberStatus(
                gymId = gym.id,
                memberId = member.id,
                status = "ACTIVE",
                expiryDateKey = newExpiry,
                paymentStatus = if (feeInr > 0) "PENDING" else "PAID",
                amountDueInr = member.amountDueInr.toInt() + feeInr
            )
            _toastMessage.value = if (res.isSuccess) "Renewed ${member.fullName} until $newExpiry." else "Could not renew member."
        }
    }

    fun setMemberStatus(member: GymMember, status: String) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            previewMembers.value = previewMembers.value.map {
                if (it.id == member.id) it.copy(status = status) else it
            }
            _toastMessage.value = "${member.fullName} marked $status (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.updateMemberStatus(gym.id, member.id, status)
            _toastMessage.value = if (res.isSuccess) "${member.fullName} marked $status." else "Could not update member."
        }
    }

    fun addPlan(name: String, durationDays: Int, priceInr: Int, joiningFeeInr: Int, discountInr: Int, description: String) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            val plan = MembershipPlan(
                id = "plan_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                name = name,
                durationDays = durationDays.toLong(),
                priceInr = priceInr.toLong(),
                joiningFeeInr = joiningFeeInr.toLong(),
                discountInr = discountInr.toLong(),
                description = description,
                active = true,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            previewPlans.value = listOf(plan) + previewPlans.value
            _toastMessage.value = "Plan '$name' created (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.addPlan(gym.id, name, durationDays, priceInr, joiningFeeInr, discountInr, description)
            _toastMessage.value = if (res.isSuccess) "Plan '$name' created." else "Failed to add plan."
        }
    }

    fun recordPayment(member: GymMember, amountInr: Int, method: String, notes: String) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            val receipt = "VS-PRV-${(1000..9999).random()}"
            val pay = PaymentRecord(
                id = "pay_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                memberId = member.id,
                memberName = member.fullName,
                linkedUserId = member.linkedUserId,
                planName = member.planName,
                amountInr = amountInr.toLong(),
                method = method,
                status = "COMPLETED",
                receiptNo = receipt,
                dateKey = todayDateKey(),
                notes = notes,
                createdAt = Timestamp.now()
            )
            previewPayments.value = listOf(pay) + previewPayments.value
            val remaining = (member.amountDueInr.toInt() - amountInr).coerceAtLeast(0)
            previewMembers.value = previewMembers.value.map {
                if (it.id == member.id) it.copy(
                    amountDueInr = remaining.toLong(),
                    paymentStatus = if (remaining == 0) "PAID" else "PARTIAL",
                    status = "ACTIVE"
                ) else it
            }
            _toastMessage.value = "Payment recorded (preview). Receipt: $receipt"
            return
        }
        viewModelScope.launch {
            val res = gymRepo.recordPayment(gym.id, member, amountInr, method, notes)
            _toastMessage.value = if (res.isSuccess) {
                "Payment recorded. Receipt: ${res.getOrNull()}"
            } else {
                "Could not record payment."
            }
        }
    }

    fun checkInMember(member: GymMember) {
        val gym = activeGym.value ?: return
        val today = todayDateKey()
        val alreadyCheckedIn = attendance.value.any { it.memberId == member.id && it.dateKey == today && it.checkOutLabel.isBlank() }
        if (alreadyCheckedIn) {
            _toastMessage.value = "${member.fullName} is already checked in today."
            return
        }
        if (isPreviewMode) {
            val rec = AttendanceRecord(
                id = "att_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                memberId = member.id,
                memberName = member.fullName,
                linkedUserId = member.linkedUserId,
                dateKey = today,
                checkInLabel = "Just now",
                mode = "MANUAL",
                createdAt = Timestamp.now()
            )
            previewAttendance.value = listOf(rec) + previewAttendance.value
            _toastMessage.value = "${member.fullName} checked in (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.checkInMember(gym.id, member)
            _toastMessage.value = if (res.isSuccess) "${member.fullName} checked in." else "Check-in failed."
        }
    }

    fun checkOut(record: AttendanceRecord) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            previewAttendance.value = previewAttendance.value.map {
                if (it.id == record.id) it.copy(checkOutLabel = "Just now") else it
            }
            _toastMessage.value = "${record.memberName} checked out (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.checkOutAttendance(gym.id, record.id)
            _toastMessage.value = if (res.isSuccess) "${record.memberName} checked out." else "Check-out failed."
        }
    }

    fun postAnnouncement(title: String, body: String, category: String) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            val ann = Announcement(
                id = "ann_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                title = title,
                body = body,
                category = category,
                createdAt = Timestamp.now()
            )
            previewAnnouncements.value = listOf(ann) + previewAnnouncements.value
            _toastMessage.value = "Announcement published (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.postAnnouncement(gym.id, title, body, category)
            _toastMessage.value = if (res.isSuccess) "Announcement published." else "Failed to post announcement."
        }
    }

    fun sendReminder(member: GymMember) {
        val gym = activeGym.value ?: return
        val daysLeft = daysUntilDateKey(member.expiryDateKey) ?: 0
        val kind = when {
            daysLeft < 0 -> "OVERDUE"
            daysLeft == 0 -> "EXPIRING_TODAY"
            daysLeft == 1 -> "EXPIRING_1D"
            daysLeft <= 3 -> "EXPIRING_3D"
            else -> "EXPIRING_7D"
        }
        val title = if (kind == "OVERDUE") "Payment Overdue" else "Membership Expiring Soon"
        val message = "Hi ${member.fullName}, your ${member.planName} at ${gym.name} expires on ${member.expiryDateKey}. Pending amount: ₹${member.amountDueInr}." +
            (if (gym.upiId.isNotBlank()) " UPI: ${gym.upiId}." else "")
        if (isPreviewMode) {
            val rem = ReminderRecord(
                id = "rem_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                memberId = member.id,
                memberName = member.fullName,
                linkedUserId = member.linkedUserId,
                title = title,
                message = message,
                amountDueInr = member.amountDueInr,
                expiryDateKey = member.expiryDateKey,
                kind = kind,
                status = "SENT",
                createdAt = Timestamp.now()
            )
            previewReminders.value = listOf(rem) + previewReminders.value
            _toastMessage.value = "Reminder sent to ${member.fullName} (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.sendReminder(gym.id, member, title, message, kind)
            _toastMessage.value = if (res.isSuccess) "Reminder sent to ${member.fullName}." else "Could not send reminder."
        }
    }

    fun addStaff(fullName: String, phone: String, roleTitle: String, permissions: List<String>) {
        val gym = activeGym.value ?: return
        if (isPreviewMode) {
            val st = StaffMember(
                id = "st_${UUID.randomUUID().toString().take(8)}",
                ownerUid = ownerUid,
                gymId = gym.id,
                fullName = fullName,
                phone = phone,
                roleTitle = roleTitle,
                permissions = permissions,
                active = true,
                createdAt = Timestamp.now()
            )
            previewStaff.value = listOf(st) + previewStaff.value
            _toastMessage.value = "$fullName added to staff (preview)."
            return
        }
        viewModelScope.launch {
            val res = gymRepo.addStaff(gym.id, fullName, phone, roleTitle, permissions)
            _toastMessage.value = if (res.isSuccess) "$fullName added to staff." else "Could not add staff."
        }
    }

    private companion object {
        const val TAG = "OwnerVM"
    }
}
