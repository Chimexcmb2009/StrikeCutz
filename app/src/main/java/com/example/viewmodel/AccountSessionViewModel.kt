package com.example.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.FirestoreAccountRepository
import com.example.data.GitHubReleaseInfo
import com.example.data.OnlineMediaAndUpdateService
import com.example.data.PaymentRequest
import com.example.data.SoundResourceItem
import com.example.data.StrikePolicyConstants
import com.example.data.TrialPreferences
import com.example.data.UserAccount
import com.example.model.StrikeProject
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed interface SessionStatus {
    data object GuestTrialAvailable : SessionStatus
    data object GuestTrialExhausted : SessionStatus
    data class UnlimitedOwnerOrPro(val isOwner: Boolean) : SessionStatus
    data class ActiveWindow(val remainingMs: Long) : SessionStatus
    data class CooldownLocked(val remainingMs: Long) : SessionStatus
}

sealed interface DynamicIslandEvent {
    data object Idle : DynamicIslandEvent
    data class Info(val message: String) : DynamicIslandEvent
    data class OtpVerified(val message: String) : DynamicIslandEvent
    data class OtpRejected(val message: String) : DynamicIslandEvent
    data class UpdateReady(val info: GitHubReleaseInfo) : DynamicIslandEvent
}

sealed interface SoundsUiState {
    data object Idle : SoundsUiState
    data object Loading : SoundsUiState
    data class Ready(val tracks: List<SoundResourceItem>) : SoundsUiState
    data class Error(val message: String) : SoundsUiState
}

class AccountSessionViewModel(
    private val firestoreRepo: FirestoreAccountRepository,
    private val trialPrefs: TrialPreferences,
    private val onlineService: OnlineMediaAndUpdateService,
    val currentUserId: String?,
    val authEmail: String?,
    val authEmailVerified: Boolean,
    val authDisplayName: String?,
) : ViewModel() {

    val isOwner: Boolean = authEmailVerified &&
        authEmail.equals(StrikePolicyConstants.OWNER_EMAIL, ignoreCase = true)

    val guestUses: StateFlow<Int> = trialPrefs.guestEditorUses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val biometricEnabled: StateFlow<Boolean> = trialPrefs.biometricEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val userAccount: StateFlow<UserAccount?> = if (currentUserId != null) {
        firestoreRepo.observeUserAccount(currentUserId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w("AccountVM", "Error observing user account", fsErr ?: error)
                emit(null)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    } else {
        MutableStateFlow<UserAccount?>(null).asStateFlow()
    }

    val appConfig: StateFlow<AppConfig> = if (currentUserId != null) {
        firestoreRepo.observeAppConfig()
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(AppConfig(id = "main"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppConfig(id = "main"))
    } else {
        MutableStateFlow(AppConfig(id = "main")).asStateFlow()
    }

    val paymentRequests: StateFlow<List<PaymentRequest>> = if (currentUserId != null) {
        val stream = if (isOwner) {
            firestoreRepo.observeAllPaymentRequests()
        } else {
            firestoreRepo.observeMyPaymentRequests(currentUserId)
        }
        stream
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    } else {
        MutableStateFlow<List<PaymentRequest>>(emptyList()).asStateFlow()
    }

    private val _nowMs = MutableStateFlow(System.currentTimeMillis())

    val sessionStatus: StateFlow<SessionStatus> = combine(
        guestUses,
        userAccount,
        _nowMs,
    ) { uses, account, now ->
        if (currentUserId == null) {
            if (uses < 1) SessionStatus.GuestTrialAvailable else SessionStatus.GuestTrialExhausted
        } else if (isOwner || account?.isAdminOrOwner(authEmail, authEmailVerified) == true) {
            SessionStatus.UnlimitedOwnerOrPro(isOwner = true)
        } else if (account?.proUnlocked == true) {
            SessionStatus.UnlimitedOwnerOrPro(isOwner = false)
        } else {
            val cooldownUntil = account?.cooldownUntilMs ?: 0L
            if (cooldownUntil > now) {
                SessionStatus.CooldownLocked(cooldownUntil - now)
            } else {
                val windowStart = account?.windowStartedAtMs ?: now
                val elapsed = (now - windowStart).coerceAtLeast(0L)
                val remaining = (StrikePolicyConstants.ACTIVE_SESSION_MS - elapsed).coerceAtLeast(0L)
                if (remaining > 0L) {
                    SessionStatus.ActiveWindow(remaining)
                } else {
                    SessionStatus.CooldownLocked(StrikePolicyConstants.COOLDOWN_MS)
                }
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        if (currentUserId == null) SessionStatus.GuestTrialAvailable else SessionStatus.ActiveWindow(StrikePolicyConstants.ACTIVE_SESSION_MS),
    )

    private val _dynamicIslandEvent = MutableStateFlow<DynamicIslandEvent>(DynamicIslandEvent.Idle)
    val dynamicIslandEvent: StateFlow<DynamicIslandEvent> = _dynamicIslandEvent.asStateFlow()

    private val _githubUpdate = MutableStateFlow<GitHubReleaseInfo?>(null)
    val githubUpdate: StateFlow<GitHubReleaseInfo?> = _githubUpdate.asStateFlow()

    private val _soundsState = MutableStateFlow<SoundsUiState>(SoundsUiState.Idle)
    val soundsState: StateFlow<SoundsUiState> = _soundsState.asStateFlow()

    private val _downloadingTrackId = MutableStateFlow<Long?>(null)
    val downloadingTrackId: StateFlow<Long?> = _downloadingTrackId.asStateFlow()

    private val _actionStatus = MutableStateFlow<String?>(null)
    val actionStatus: StateFlow<String?> = _actionStatus.asStateFlow()

    private val _biometricUnlocked = MutableStateFlow(currentUserId != null)
    val biometricUnlocked: StateFlow<Boolean> = _biometricUnlocked.asStateFlow()

    init {
        if (currentUserId != null) {
            bootstrapUserProfile()
        }
        startClockAndWindowWatcher()
        viewModelScope.launch {
            val repo = trialPrefs.githubRepo.first()
            checkGithubUpdates(repo)
        }
        searchOnlineSounds("phonk montage", "Phonk Beats")
    }

    private fun bootstrapUserProfile() {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            val res = firestoreRepo.ensureUserAccount(
                uid = uid,
                displayName = authDisplayName ?: "Striker",
                email = authEmail,
                emailVerified = authEmailVerified,
                verificationChannel = "GOOGLE",
            )
            res.onSuccess { account ->
                val now = System.currentTimeMillis()
                if (!account.isAdminOrOwner(authEmail, authEmailVerified) && !account.proUnlocked) {
                    // If previous cooldown finished, automatically start a fresh 2-hour window
                    if (account.cooldownUntilMs in 1L..now) {
                        firestoreRepo.updateSessionTimers(uid, windowStartedAtMs = now, cooldownUntilMs = 0L)
                    } else if (account.cooldownUntilMs == 0L && account.windowStartedAtMs > 0L) {
                        val elapsed = now - account.windowStartedAtMs
                        if (elapsed >= StrikePolicyConstants.ACTIVE_SESSION_MS) {
                            firestoreRepo.updateSessionTimers(
                                uid = uid,
                                windowStartedAtMs = account.windowStartedAtMs,
                                cooldownUntilMs = account.windowStartedAtMs + StrikePolicyConstants.ACTIVE_SESSION_MS + StrikePolicyConstants.COOLDOWN_MS,
                            )
                        }
                    }
                }
            }
        }
    }

    private fun startClockAndWindowWatcher() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMs.value = now
                val uid = currentUserId
                val acc = userAccount.value
                if (uid != null && acc != null && !isOwner && !acc.proUnlocked) {
                    if (acc.cooldownUntilMs == 0L && acc.windowStartedAtMs > 0L) {
                        val elapsed = now - acc.windowStartedAtMs
                        if (elapsed >= StrikePolicyConstants.ACTIVE_SESSION_MS) {
                            firestoreRepo.updateSessionTimers(
                                uid = uid,
                                windowStartedAtMs = acc.windowStartedAtMs,
                                cooldownUntilMs = now + StrikePolicyConstants.COOLDOWN_MS,
                            )
                        }
                    } else if (acc.cooldownUntilMs in 1L..now) {
                        // 10-hour cooldown finished -> reset to fresh 2-hour window
                        firestoreRepo.updateSessionTimers(uid = uid, windowStartedAtMs = now, cooldownUntilMs = 0L)
                    }
                }
                delay(1000L)
            }
        }
    }

    fun canEnterEditor(): Boolean {
        return when (sessionStatus.value) {
            is SessionStatus.GuestTrialAvailable,
            is SessionStatus.UnlimitedOwnerOrPro,
            is SessionStatus.ActiveWindow -> true
            is SessionStatus.GuestTrialExhausted,
            is SessionStatus.CooldownLocked -> false
        }
    }

    fun hasProAccess(): Boolean {
        if (isOwner) return true
        return userAccount.value?.proUnlocked == true
    }

    fun markGuestEditorOpened() {
        if (currentUserId == null) {
            viewModelScope.launch {
                trialPrefs.incrementGuestEditorUse()
            }
        }
    }

    fun markBiometricUnlocked() {
        _biometricUnlocked.value = true
        emitIslandEvent(DynamicIslandEvent.Info("Biometric Verified • Access Granted"))
    }

    fun setBiometricPreference(enabled: Boolean) {
        viewModelScope.launch {
            trialPrefs.setBiometricConfig(enabled, currentUserId)
            val uid = currentUserId ?: return@launch
            val acc = userAccount.value
            firestoreRepo.updateVerificationAndBiometric(
                uid = uid,
                verificationChannel = acc?.verificationChannel ?: "GOOGLE",
                channelVerified = acc?.channelVerified ?: true,
                biometricEnabled = enabled,
            )
            emitIslandEvent(
                DynamicIslandEvent.Info(
                    if (enabled) "Fingerprint & Face Unlock Armed" else "Biometric Lock Disabled",
                ),
            )
        }
    }

    fun triggerOtpVerificationFeedback(
        enteredCode: String,
        expectedCode: String,
        channel: String,
    ): Boolean {
        val matched = enteredCode.length == 6 && enteredCode == expectedCode
        if (matched) {
            emitIslandEvent(DynamicIslandEvent.OtpVerified("VERIFIED // $channel CONFIRMED"))
            val uid = currentUserId
            if (uid != null) {
                viewModelScope.launch {
                    firestoreRepo.updateVerificationAndBiometric(
                        uid = uid,
                        verificationChannel = channel,
                        channelVerified = true,
                        biometricEnabled = biometricEnabled.value,
                    )
                }
            }
        } else {
            emitIslandEvent(DynamicIslandEvent.OtpRejected("INVALID 6-DIGIT CODE // TRY AGAIN"))
        }
        return matched
    }

    fun emitIslandEvent(event: DynamicIslandEvent) {
        _dynamicIslandEvent.value = event
        viewModelScope.launch {
            delay(4200L)
            if (_dynamicIslandEvent.value == event) {
                _dynamicIslandEvent.value = DynamicIslandEvent.Idle
            }
        }
    }

    fun searchOnlineSounds(query: String, categoryLabel: String) {
        viewModelScope.launch {
            _soundsState.value = SoundsUiState.Loading
            val res = onlineService.searchOnlineSounds(query, categoryLabel)
            res.onSuccess { list ->
                _soundsState.value = SoundsUiState.Ready(list)
            }.onFailure { err ->
                _soundsState.value = SoundsUiState.Error(err.localizedMessage ?: "Failed to fetch online sounds")
            }
        }
    }

    fun downloadAndAttachSound(item: SoundResourceItem, onDownloadedUri: (Uri) -> Unit) {
        viewModelScope.launch {
            _downloadingTrackId.value = item.trackId
            val res = onlineService.downloadSoundToLocal(item)
            _downloadingTrackId.value = null
            res.onSuccess { uri ->
                emitIslandEvent(DynamicIslandEvent.Info("Loaded Track: ${item.title}"))
                onDownloadedUri(uri)
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Failed to download track"
            }
        }
    }

    fun checkGithubUpdates(repoSlug: String) {
        viewModelScope.launch {
            val res = onlineService.checkGitHubReleaseUpdate(repoSlug)
            res.onSuccess { info ->
                _githubUpdate.value = info
                if (info.updateAvailable) {
                    emitIslandEvent(DynamicIslandEvent.UpdateReady(info))
                }
            }
        }
    }

    fun submitPalmPayProof(senderName: String, palmpayRef: String, amountNaira: Int) {
        val uid = currentUserId ?: run {
            _actionStatus.value = "Sign in with Google first to upgrade."
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.submitPaymentRequest(
                uid = uid,
                userEmail = authEmail,
                senderName = senderName,
                palmpayRef = palmpayRef,
                amountNaira = amountNaira,
            )
            res.onSuccess {
                _actionStatus.value = "PalmPay reference submitted! Pending ChimexCMB verification."
                emitIslandEvent(DynamicIslandEvent.Info("PalmPay Proof Sent"))
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Submission failed"
            }
        }
    }

    fun reviewPayment(requestId: String, targetUserId: String, approve: Boolean) {
        if (!isOwner) return
        viewModelScope.launch {
            val res = firestoreRepo.reviewPaymentRequest(requestId, targetUserId, approve)
            res.onSuccess {
                _actionStatus.value = if (approve) "User upgraded to PRO!" else "Request rejected."
                emitIslandEvent(
                    DynamicIslandEvent.Info(
                        if (approve) "PRO Unlocked for User" else "Request Marked Rejected",
                    ),
                )
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Review action failed"
            }
        }
    }

    fun saveAdminAppConfig(
        githubRepo: String,
        accountName: String,
        accountNumber: String,
        bankName: String,
        priceLabel: String,
    ) {
        if (!isOwner) return
        viewModelScope.launch {
            val cfg = AppConfig(
                id = "main",
                githubRepo = githubRepo,
                palmpayAccountName = accountName,
                palmpayAccountNumber = accountNumber,
                palmpayBankName = bankName,
                proPriceLabel = priceLabel,
            )
            val res = firestoreRepo.saveAppConfig(cfg)
            res.onSuccess {
                trialPrefs.setGithubRepo(githubRepo)
                _actionStatus.value = "App & PalmPay config saved."
                checkGithubUpdates(githubRepo)
            }.onFailure { err ->
                _actionStatus.value = err.localizedMessage ?: "Failed to save config"
            }
        }
    }

    fun syncProjectToCloud(project: StrikeProject) {
        val uid = currentUserId ?: return
        viewModelScope.launch {
            firestoreRepo.syncProjectSummary(uid, project)
        }
    }

    fun clearActionStatus() {
        _actionStatus.value = null
    }
}
