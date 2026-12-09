package com.example.data

import com.example.model.StrikeProject
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreAccountRepository(
    private val db: FirebaseFirestore,
) {
    private fun requireUserId(): String {
        return Firebase.auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> {
        return db.collection("users").document(uid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    suspend fun ensureUserAccount(
        uid: String,
        displayName: String,
        email: String?,
        emailVerified: Boolean,
        verificationChannel: String = "GOOGLE",
    ): Result<UserAccount> {
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                val account = existingSnap.toObject(
                    UserAccount::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ) ?: UserAccount(userId = uid)
                return Result.success(account)
            }

            val isOwner = emailVerified &&
                email.equals(StrikePolicyConstants.OWNER_EMAIL, ignoreCase = true)
            val nowMs = System.currentTimeMillis()
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "displayName" to displayName.take(80).ifBlank { "Striker" },
                "role" to if (isOwner) "ADMIN" else "USER",
                "proUnlocked" to isOwner,
                "verificationChannel" to verificationChannel,
                "channelVerified" to true,
                "biometricEnabled" to false,
                "windowStartedAtMs" to nowMs,
                "cooldownUntilMs" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!email.isNullOrBlank()) {
                payload["email"] = email.take(120)
            }
            docRef.set(payload).await()
            val createdSnap = docRef.get().await()
            val created = createdSnap.toObject(
                UserAccount::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ) ?: UserAccount(
                id = uid,
                userId = uid,
                displayName = displayName,
                email = email.orEmpty(),
                role = if (isOwner) "ADMIN" else "USER",
                proUnlocked = isOwner,
                verificationChannel = verificationChannel,
                channelVerified = true,
                windowStartedAtMs = nowMs,
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSessionTimers(
        uid: String,
        windowStartedAtMs: Long,
        cooldownUntilMs: Long,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("users").document(uid).update(
                mapOf(
                    "windowStartedAtMs" to windowStartedAtMs.coerceAtLeast(0L),
                    "cooldownUntilMs" to cooldownUntilMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateVerificationAndBiometric(
        uid: String,
        verificationChannel: String,
        channelVerified: Boolean,
        biometricEnabled: Boolean,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            db.collection("users").document(uid).update(
                mapOf(
                    "verificationChannel" to verificationChannel,
                    "channelVerified" to channelVerified,
                    "biometricEnabled" to biometricEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAppConfig(): Flow<AppConfig> {
        return db.collection("app_config").document("main")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) AppConfig(id = "main")
                else snapshot.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: AppConfig(id = "main")
            }
    }

    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/main"
        return try {
            requireUserId()
            val payload = mapOf(
                "githubRepo" to config.githubRepo.trim().take(120).ifBlank { StrikePolicyConstants.DEFAULT_GITHUB_REPO },
                "palmpayAccountName" to config.palmpayAccountName.trim().take(80).ifBlank { "ChimexCMB" },
                "palmpayAccountNumber" to config.palmpayAccountNumber.trim().take(40).ifBlank { "0000000000" },
                "palmpayBankName" to config.palmpayBankName.trim().take(40).ifBlank { "PalmPay" },
                "proPriceLabel" to config.proPriceLabel.trim().take(60).ifBlank { "₦2,500 / Lifetime Pro" },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("app_config").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeMyPaymentRequests(uid: String): Flow<List<PaymentRequest>> {
        return db.collection("payment_requests")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    fun observeAllPaymentRequests(): Flow<List<PaymentRequest>> {
        return db.collection("payment_requests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(PaymentRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
    }

    suspend fun submitPaymentRequest(
        uid: String,
        userEmail: String?,
        senderName: String,
        palmpayRef: String,
        amountNaira: Int,
    ): Result<Unit> {
        val docRef = db.collection("payment_requests").document()
        val path = docRef.path
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val cleanSender = senderName.trim().take(80)
            val cleanRef = palmpayRef.trim().take(64)
            require(cleanSender.length >= 2) { "Enter sender name (min 2 chars)" }
            require(cleanRef.length >= 4) { "Enter PalmPay reference ID (min 4 chars)" }
            require(amountNaira in 100..1_000_000) { "Amount must be between 100 and 1,000,000" }

            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "senderName" to cleanSender,
                "palmpayRef" to cleanRef,
                "amountNaira" to amountNaira.toLong(),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!userEmail.isNullOrBlank()) {
                payload["userEmail"] = userEmail.take(120)
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewPaymentRequest(
        requestId: String,
        targetUserId: String,
        approve: Boolean,
    ): Result<Unit> {
        val reqPath = "payment_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank() && targetUserId.isNotBlank())
            val newStatus = if (approve) "APPROVED" else "REJECTED"
            db.collection("payment_requests").document(requestId).update(
                mapOf(
                    "status" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            if (approve) {
                db.collection("users").document(targetUserId).update(
                    mapOf(
                        "proUnlocked" to true,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqPath)
            Result.failure(e)
        }
    }

    suspend fun syncProjectSummary(uid: String, project: StrikeProject): Result<Unit> {
        val safeId = project.id.replace(Regex("[^A-Za-z0-9_\\-]"), "_").take(120)
        val path = "users/$uid/projects/$safeId"
        return try {
            val authUid = requireUserId()
            check(authUid == uid)
            val docRef = db.collection("users").document(uid).collection("projects").document(safeId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to project.title.take(100).ifBlank { "Untitled Highlight" },
                        "platformName" to project.exportConfig.targetPlatform.name,
                        "aspectLabel" to project.aspectRatio.label,
                        "lutLabel" to project.colorGrade.lutPreset.label,
                        "clipCount" to project.clips.size.toLong(),
                        "totalDurationMs" to project.totalDurationMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to project.title.take(100).ifBlank { "Untitled Highlight" },
                        "platformName" to project.exportConfig.targetPlatform.name,
                        "aspectLabel" to project.aspectRatio.label,
                        "lutLabel" to project.colorGrade.lutPreset.label,
                        "clipCount" to project.clips.size.toLong(),
                        "totalDurationMs" to project.totalDurationMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
