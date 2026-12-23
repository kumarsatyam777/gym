package com.example.data

import com.example.core.OperationType
import com.example.core.addDaysToDateKey
import com.example.core.currentTimeLabel
import com.example.core.generateJoinCode
import com.example.core.generateReceiptNo
import com.example.core.handleFirestoreError
import com.example.core.todayDateKey
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class GymRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    // --- Owner Queries ---
    fun observeOwnedGyms(ownerUid: String): Flow<List<Gym>> =
        db.collection("gyms")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(Gym::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymMembers(gymId: String, ownerUid: String): Flow<List<GymMember>> =
        db.collection("gyms").document(gymId).collection("members")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(GymMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymPlans(gymId: String): Flow<List<MembershipPlan>> =
        db.collection("gyms").document(gymId).collection("plans")
            .snapshots()
            .map { snap -> snap.toObjects(MembershipPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymPayments(gymId: String, ownerUid: String): Flow<List<PaymentRecord>> =
        db.collection("gyms").document(gymId).collection("payments")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymAttendance(gymId: String, ownerUid: String): Flow<List<AttendanceRecord>> =
        db.collection("gyms").document(gymId).collection("attendance")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(AttendanceRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymAnnouncements(gymId: String): Flow<List<Announcement>> =
        db.collection("gyms").document(gymId).collection("announcements")
            .snapshots()
            .map { snap -> snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymReminders(gymId: String, ownerUid: String): Flow<List<ReminderRecord>> =
        db.collection("gyms").document(gymId).collection("reminders")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(ReminderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeGymStaff(gymId: String, ownerUid: String): Flow<List<StaffMember>> =
        db.collection("gyms").document(gymId).collection("staff")
            .whereEqualTo("ownerUid", ownerUid)
            .snapshots()
            .map { snap -> snap.toObjects(StaffMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // --- Client-scoped Linked Gym Queries ---
    fun observeGymById(gymId: String): Flow<Gym?> =
        db.collection("gyms").document(gymId)
            .snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(Gym::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                else null
            }

    fun observeClientMembership(gymId: String, userId: String): Flow<List<GymMember>> =
        db.collection("gyms").document(gymId).collection("members")
            .whereEqualTo("linkedUserId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(GymMember::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeClientPayments(gymId: String, userId: String): Flow<List<PaymentRecord>> =
        db.collection("gyms").document(gymId).collection("payments")
            .whereEqualTo("linkedUserId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeClientReminders(gymId: String, userId: String): Flow<List<ReminderRecord>> =
        db.collection("gyms").document(gymId).collection("reminders")
            .whereEqualTo("linkedUserId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(ReminderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // --- Super Admin Queries ---
    fun observeAllGyms(): Flow<List<Gym>> =
        db.collection("gyms")
            .snapshots()
            .map { snap -> snap.toObjects(Gym::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllAiLogs(): Flow<List<AiUsageLog>> =
        db.collection("ai_usage_logs")
            .snapshots()
            .map { snap -> snap.toObjects(AiUsageLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap -> snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // --- Mutations ---
    suspend fun createGym(
        name: String,
        city: String,
        contactPhone: String,
        contactEmail: String,
        address: String,
        upiId: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val gymRef = db.collection("gyms").document()
        val joinCode = generateJoinCode(name)
        return try {
            val gymPayload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "name" to name.trim().take(120),
                "joinCode" to joinCode,
                "city" to city.trim().take(80),
                "contactPhone" to contactPhone.trim().take(30),
                "contactEmail" to contactEmail.trim().take(160),
                "address" to address.trim().take(240),
                "upiId" to upiId.trim().take(120),
                "subscriptionPlan" to "FREE",
                "status" to "ACTIVE",
                "remindersEnabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            gymRef.set(gymPayload).await()

            val codePayload = mapOf(
                "gymId" to gymRef.id,
                "gymName" to name.trim().take(120),
                "city" to city.trim().take(80),
                "ownerUid" to uid,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("gym_codes").document(joinCode).set(codePayload).await()

            // Seed two starter membership plans for immediate owner readiness
            val plansRef = gymRef.collection("plans")
            plansRef.document().set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to "Monthly Standard",
                    "durationDays" to 30,
                    "priceInr" to 1500,
                    "joiningFeeInr" to 300,
                    "discountInr" to 0,
                    "description" to "Full gym floor access and basic onboarding.",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            plansRef.document().set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to "Quarterly Strength",
                    "durationDays" to 90,
                    "priceInr" to 3999,
                    "joiningFeeInr" to 0,
                    "discountInr" to 500,
                    "description" to "90 days full access with trainer check-in.",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Update owner profile role & active gymId
            db.collection("users").document(uid).update(
                mapOf(
                    "role" to "OWNER",
                    "gymId" to gymRef.id,
                    "gymName" to name.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(gymRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, gymRef.path)
            Result.failure(e)
        }
    }

    suspend fun joinGymByCode(codeRaw: String, displayName: String, email: String): Result<GymCode> {
        val uid = requireUserId()
        val code = codeRaw.trim().uppercase(Locale.US).filter { it.isLetterOrDigit() }
        if (code.length < 4) return Result.failure(IllegalArgumentException("Enter a valid gym join code."))
        return try {
            val codeSnap = db.collection("gym_codes").document(code).get().await()
            if (!codeSnap.exists()) {
                return Result.failure(IllegalArgumentException("Gym code not found. Double-check with your gym owner."))
            }
            val gymCode = codeSnap.toObject(GymCode::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalArgumentException("Invalid gym code record."))
            if (!gymCode.active) {
                return Result.failure(IllegalStateException("This gym join code is currently inactive."))
            }

            // Link user profile first so rules allow gym & announcement reads
            db.collection("users").document(uid).update(
                mapOf(
                    "gymId" to gymCode.gymId,
                    "gymName" to gymCode.gymName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Create linked member doc keyed by uid if not already present
            val memRef = db.collection("gyms").document(gymCode.gymId).collection("members").document(uid)
            val existingMem = memRef.get().await()
            if (!existingMem.exists()) {
                val start = todayDateKey()
                val memberPayload = mutableMapOf<String, Any>(
                    "ownerUid" to gymCode.ownerUid,
                    "gymId" to gymCode.gymId,
                    "linkedUserId" to uid,
                    "fullName" to displayName.trim().take(100).ifEmpty { "Member" },
                    "planName" to "Pending Assignment",
                    "startDateKey" to start,
                    "expiryDateKey" to addDaysToDateKey(start, 7),
                    "status" to "ACTIVE",
                    "paymentStatus" to "PENDING",
                    "amountDueInr" to 0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (email.isNotBlank()) memberPayload["email"] = email.trim().take(160)
                memRef.set(memberPayload).await()
            }
            Result.success(gymCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "gym_codes/$code")
            Result.failure(e)
        }
    }

    suspend fun addPlan(
        gymId: String,
        name: String,
        durationDays: Int,
        priceInr: Int,
        joiningFeeInr: Int,
        discountInr: Int,
        description: String
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("plans").document()
        return try {
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "name" to name.trim().take(80),
                    "durationDays" to durationDays.coerceIn(1, 1825),
                    "priceInr" to priceInr.coerceIn(0, 500000),
                    "joiningFeeInr" to joiningFeeInr.coerceIn(0, 100000),
                    "discountInr" to discountInr.coerceIn(0, 100000),
                    "description" to description.trim().take(400),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addMember(
        gymId: String,
        fullName: String,
        phone: String,
        email: String,
        planId: String,
        planName: String,
        durationDays: Int,
        amountDueInr: Int,
        paymentStatus: String,
        assignedTrainer: String,
        notes: String
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("members").document()
        return try {
            val start = todayDateKey()
            val expiry = addDaysToDateKey(start, durationDays.coerceAtLeast(1))
            val payload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "gymId" to gymId,
                "fullName" to fullName.trim().take(100),
                "phone" to phone.trim().take(30),
                "email" to email.trim().take(160),
                "planId" to planId.take(128),
                "planName" to planName.trim().take(80).ifEmpty { "Monthly Standard" },
                "startDateKey" to start,
                "expiryDateKey" to expiry,
                "status" to "ACTIVE",
                "paymentStatus" to paymentStatus.takeIf { it in listOf("PAID", "PENDING", "PARTIAL", "OVERDUE") }.orEmpty().ifEmpty { "PENDING" },
                "amountDueInr" to amountDueInr.coerceIn(0, 500000),
                "assignedTrainer" to assignedTrainer.trim().take(100),
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMemberStatus(
        gymId: String,
        memberId: String,
        status: String,
        expiryDateKey: String? = null,
        paymentStatus: String? = null,
        amountDueInr: Int? = null
    ): Result<Unit> {
        val docRef = db.collection("gyms").document(gymId).collection("members").document(memberId)
        return try {
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (expiryDateKey != null) updates["expiryDateKey"] = expiryDateKey.take(10)
            if (paymentStatus != null) updates["paymentStatus"] = paymentStatus
            if (amountDueInr != null) updates["amountDueInr"] = amountDueInr.coerceIn(0, 500000)
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordPayment(
        gymId: String,
        member: GymMember,
        amountInr: Int,
        method: String,
        notes: String
    ): Result<String> {
        val uid = requireUserId()
        val payRef = db.collection("gyms").document(gymId).collection("payments").document()
        val receiptNo = generateReceiptNo()
        return try {
            val safeAmount = amountInr.coerceIn(1, 500000)
            val payload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "gymId" to gymId,
                "memberId" to member.id,
                "memberName" to member.fullName.take(100),
                "planName" to member.planName.take(80),
                "amountInr" to safeAmount,
                "method" to method.takeIf { it in listOf("CASH", "UPI", "BANK", "ONLINE") }.orEmpty().ifEmpty { "UPI" },
                "status" to "COMPLETED",
                "receiptNo" to receiptNo,
                "dateKey" to todayDateKey(),
                "notes" to notes.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (member.linkedUserId.isNotBlank()) payload["linkedUserId"] = member.linkedUserId
            payRef.set(payload).await()

            val remaining = (member.amountDueInr.toInt() - safeAmount).coerceAtLeast(0)
            val nextPayStatus = when {
                remaining == 0 -> "PAID"
                safeAmount > 0 -> "PARTIAL"
                else -> member.paymentStatus
            }
            db.collection("gyms").document(gymId).collection("members").document(member.id)
                .update(
                    mapOf(
                        "amountDueInr" to remaining,
                        "paymentStatus" to nextPayStatus,
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(receiptNo)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, payRef.path)
            Result.failure(e)
        }
    }

    suspend fun checkInMember(gymId: String, member: GymMember, mode: String = "MANUAL"): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("attendance").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "gymId" to gymId,
                "memberId" to member.id,
                "memberName" to member.fullName.take(100),
                "dateKey" to todayDateKey(),
                "checkInLabel" to currentTimeLabel(),
                "mode" to mode,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (member.linkedUserId.isNotBlank()) payload["linkedUserId"] = member.linkedUserId
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun checkOutAttendance(gymId: String, attendanceId: String): Result<Unit> {
        val docRef = db.collection("gyms").document(gymId).collection("attendance").document(attendanceId)
        return try {
            docRef.update(mapOf("checkOutLabel" to currentTimeLabel())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun postAnnouncement(gymId: String, title: String, body: String, category: String): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("announcements").document()
        return try {
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "gymId" to gymId,
                    "title" to title.trim().take(120),
                    "body" to body.trim().take(1000),
                    "category" to category.takeIf { it in listOf("GENERAL", "SCHEDULE", "OFFER", "ALERT") }.orEmpty().ifEmpty { "GENERAL" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun sendReminder(
        gymId: String,
        member: GymMember,
        title: String,
        message: String,
        kind: String
    ): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("reminders").document()
        return try {
            val payload = mutableMapOf<String, Any>(
                "ownerUid" to uid,
                "gymId" to gymId,
                "memberId" to member.id,
                "memberName" to member.fullName.take(100),
                "title" to title.trim().take(120),
                "message" to message.trim().take(600),
                "amountDueInr" to member.amountDueInr.toInt().coerceAtLeast(0),
                "expiryDateKey" to member.expiryDateKey.take(10),
                "kind" to kind.takeIf { it in listOf("EXPIRING_7D", "EXPIRING_3D", "EXPIRING_1D", "EXPIRING_TODAY", "OVERDUE") }.orEmpty().ifEmpty { "EXPIRING_3D" },
                "status" to "SENT",
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (member.linkedUserId.isNotBlank()) payload["linkedUserId"] = member.linkedUserId
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addStaff(gymId: String, fullName: String, phone: String, roleTitle: String, permissions: List<String>): Result<Unit> {
        val uid = requireUserId()
        val docRef = db.collection("gyms").document(gymId).collection("staff").document()
        return try {
            docRef.set(
                mapOf(
                    "ownerUid" to uid,
                    "gymId" to gymId,
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "roleTitle" to roleTitle.trim().take(60),
                    "permissions" to permissions.take(10),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    // --- Super Admin Actions ---
    suspend fun updateGymSubscription(gymId: String, subscriptionPlan: String, status: String): Result<Unit> {
        val docRef = db.collection("gyms").document(gymId)
        return try {
            docRef.update(
                mapOf(
                    "subscriptionPlan" to subscriptionPlan,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTicketStatus(ticketId: String, status: String): Result<Unit> {
        val docRef = db.collection("support_tickets").document(ticketId)
        return try {
            docRef.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }
}
