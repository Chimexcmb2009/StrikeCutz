package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

object StrikePolicyConstants {
    const val OWNER_EMAIL = "anifranciscaomeje@gmail.com"
    const val OWNER_HANDLE = "ChimexCMB"
    const val COPYRIGHT_START_YEAR = 2026
    const val ACTIVE_SESSION_MS = 2L * 60L * 60L * 1000L   // 2 hours
    const val COOLDOWN_MS = 10L * 60L * 60L * 1000L       // 10 hours
    const val DEFAULT_GITHUB_REPO = "ChimexCMB/StrikeCut"
}

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?,
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = runCatching { FirebaseAuth.getInstance().currentUser }.getOrNull()
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Striker",
    val email: String = "",
    val role: String = "USER",
    val proUnlocked: Boolean = false,
    val verificationChannel: String = "GOOGLE",
    val channelVerified: Boolean = false,
    val biometricEnabled: Boolean = false,
    val windowStartedAtMs: Long = 0L,
    val cooldownUntilMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isAdminOrOwner(authEmail: String?, authEmailVerified: Boolean): Boolean {
        return role == "ADMIN" ||
            (authEmailVerified && authEmail.equals(StrikePolicyConstants.OWNER_EMAIL, ignoreCase = true))
    }
}

@Keep
@IgnoreExtraProperties
data class CloudProjectSummary(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val platformName: String = "TIKTOK",
    val aspectLabel: String = "9:16",
    val lutLabel: String = "Demon Red",
    val clipCount: Long = 0L,
    val totalDurationMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PaymentRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val senderName: String = "",
    val palmpayRef: String = "",
    val amountNaira: Long = 0L,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val githubRepo: String = StrikePolicyConstants.DEFAULT_GITHUB_REPO,
    val palmpayAccountName: String = "ChimexCMB",
    val palmpayAccountNumber: String = "Set in Admin Console",
    val palmpayBankName: String = "PalmPay",
    val proPriceLabel: String = "₦2,500 / Lifetime Pro",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
