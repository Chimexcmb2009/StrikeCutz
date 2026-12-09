package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.canUseBiometrics
import com.example.auth.launchBiometricPrompt
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.StrikePolicyConstants
import com.example.ui.components.CopyrightAndVersionFooter
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.formatCountdownHms
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.HellfireEmber
import com.example.ui.theme.KillGold
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VenomGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AccountSessionViewModel
import com.example.viewmodel.SessionStatus
import kotlin.random.Random

private enum class AuthVerificationChannel(val label: String) {
    GOOGLE("Google Sign-In"),
    EMAIL_OTP("Email 6-Box"),
    SMS_OTP("SMS 6-Box"),
}

private enum class OtpBoxVisualState {
    IDLE,
    VERIFIED_GREEN,
    ERROR_RED,
}

@Composable
fun AuthAndVerificationScreen(
    accountViewModel: AccountSessionViewModel,
    onNavigateBack: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionStatus by accountViewModel.sessionStatus.collectAsStateWithLifecycle()
    val userAccount by accountViewModel.userAccount.collectAsStateWithLifecycle()
    val biometricEnabled by accountViewModel.biometricEnabled.collectAsStateWithLifecycle()
    val appConfig by accountViewModel.appConfig.collectAsStateWithLifecycle()

    var selectedChannel by remember { mutableStateOf(AuthVerificationChannel.GOOGLE) }
    var isGoogleSigningIn by remember { mutableStateOf(false) }
    var authStatusMessage by remember { mutableStateOf<String?>(null) }

    // Email / SMS 6-Box state
    var targetContactInput by remember { mutableStateOf(accountViewModel.authEmail.orEmpty()) }
    var activeChallengeCode by remember { mutableStateOf<String?>(null) }
    var otpCode by remember { mutableStateOf("") }
    var otpVisualState by remember { mutableStateOf(OtpBoxVisualState.IDLE) }

    val biometricsSupported = remember(context) { canUseBiometrics(context) }

    BackHandler {
        onNavigateBack()
    }

    Scaffold(
        containerColor = VoidBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 54.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("auth_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STRIKER ACCOUNT & ACCESS",
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = if (accountViewModel.currentUserId != null) {
                                    accountViewModel.authEmail ?: "Signed in with Google"
                                } else {
                                    "1 Free Guest Edit • Free 2hr Access / 10hr Reset"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = CyberCyan,
                            )
                        }
                    }
                }

                // Session & Trial Card
                item {
                    val accent = when (sessionStatus) {
                        is SessionStatus.UnlimitedOwnerOrPro -> KillGold
                        is SessionStatus.ActiveWindow,
                        is SessionStatus.GuestTrialAvailable,
                        -> CyberCyan
                        is SessionStatus.GuestTrialExhausted,
                        is SessionStatus.CooldownLocked,
                        -> CrimsonStrike
                    }
                    Surface(
                        color = ObsidianSurface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = when (sessionStatus) {
                                    is SessionStatus.UnlimitedOwnerOrPro -> {
                                        if (accountViewModel.isOwner) {
                                            "OWNER ADMIN UNLIMITED (${StrikePolicyConstants.OWNER_HANDLE})"
                                        } else {
                                            "PRO STUDIO UNLIMITED"
                                        }
                                    }
                                    is SessionStatus.ActiveWindow -> "ACTIVE FREE WINDOW • ${formatCountdownHms((sessionStatus as SessionStatus.ActiveWindow).remainingMs)} LEFT"
                                    is SessionStatus.GuestTrialAvailable -> "GUEST TRIAL READY • 1 FREE EDIT"
                                    is SessionStatus.GuestTrialExhausted -> "FREE GUEST TRIAL USED"
                                    is SessionStatus.CooldownLocked -> "2-HR SESSION EXPIRED • RESETS IN ${formatCountdownHms((sessionStatus as SessionStatus.CooldownLocked).remainingMs)}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = accent,
                            )
                            Text(
                                text = when (sessionStatus) {
                                    is SessionStatus.GuestTrialExhausted ->
                                        "You have completed your 1 free guest edit. Sign in with your Google account below to unlock 2-hour free editing windows (auto-resets every 10 hours) or unlock Pro."
                                    is SessionStatus.CooldownLocked ->
                                        "Your 2-hour free session has finished and resets automatically in 10 hours. Upgrade via PalmPay Pro anytime for zero cooldowns, 4K 60fps & HEVC."
                                    is SessionStatus.UnlimitedOwnerOrPro ->
                                        "Full unrestricted access active at any time across all highlight tools, LUTs, audio mixer & 4K60 renders."
                                    else ->
                                        "Signed-in users get 2 full hours of editing every 10-hour cycle, plus cloud sync and fingerprint/face quick unlock."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )

                            if (sessionStatus is SessionStatus.CooldownLocked || (accountViewModel.currentUserId != null && !accountViewModel.hasProAccess())) {
                                Button(
                                    onClick = onOpenProUpgrade,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = KillGold,
                                        contentColor = VoidBlack,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("auth_upgrade_pro_button"),
                                ) {
                                    Text("UNLOCK PRO VIA PALMPAY (${appConfig.proPriceLabel})", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Verification Method Picker (Google / Email 6-Box / SMS 6-Box)
                item {
                    TacticalSectionHeader(
                        title = "Sign In & Verification Method",
                        badge = selectedChannel.label,
                        accent = CyberCyan,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AuthVerificationChannel.entries.forEach { channel ->
                            val selected = selectedChannel == channel
                            FilterChip(
                                selected = selected,
                                onClick = { selectedChannel = channel },
                                label = {
                                    Text(
                                        text = channel.label,
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (channel) {
                                            AuthVerificationChannel.GOOGLE -> Icons.Default.VerifiedUser
                                            AuthVerificationChannel.EMAIL_OTP -> Icons.Default.Email
                                            AuthVerificationChannel.SMS_OTP -> Icons.Default.Sms
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CyberCyan.copy(alpha = 0.2f),
                                    selectedLabelColor = CyberCyan,
                                    selectedLeadingIconColor = CyberCyan,
                                    containerColor = CarbonRack,
                                    labelColor = TextSecondary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = GunmetalBorder,
                                    selectedBorderColor = CyberCyan,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp),
                            )
                        }
                    }
                }

                // Channel Content
                item {
                    when (selectedChannel) {
                        AuthVerificationChannel.GOOGLE -> {
                            Surface(
                                color = CarbonRack,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, GunmetalBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Text(
                                        text = if (accountViewModel.currentUserId != null) {
                                            "Signed in as ${accountViewModel.authDisplayName ?: "Striker"}"
                                        } else {
                                            "Instant Google Sign-In"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = if (accountViewModel.currentUserId != null) {
                                            "Email: ${accountViewModel.authEmail} • Verified Google Play Services Session"
                                        } else {
                                            "Uses Google Credential Manager & Firebase Authentication to activate your account, sync projects, and enable biometric unlock."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )

                                    if (accountViewModel.currentUserId == null) {
                                        Button(
                                            onClick = {
                                                isGoogleSigningIn = true
                                                authStatusMessage = null
                                                onGoogleSignInClicked(
                                                    context = context,
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onAuthSuccess = {
                                                        isGoogleSigningIn = false
                                                        authStatusMessage = "Google account signed in & verified!"
                                                        accountViewModel.emitIslandEvent(
                                                            com.example.viewmodel.DynamicIslandEvent.OtpVerified("GOOGLE VERIFIED // LOGGED IN"),
                                                        )
                                                    },
                                                    onAuthError = { msg ->
                                                        isGoogleSigningIn = false
                                                        authStatusMessage = msg
                                                    },
                                                    onAuthCancelled = {
                                                        isGoogleSigningIn = false
                                                        authStatusMessage = "Google Sign-In cancelled."
                                                    },
                                                )
                                            },
                                            enabled = !isGoogleSigningIn,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = CrimsonStrike,
                                                contentColor = TextPrimary,
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 50.dp)
                                                .testTag("google_sign_in_button"),
                                        ) {
                                            if (isGoogleSigningIn) {
                                                CircularProgressIndicator(
                                                    color = TextPrimary,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text("VERIFYING GOOGLE ACCOUNT...")
                                            } else {
                                                Icon(Icons.Default.VerifiedUser, contentDescription = null)
                                                Spacer(Modifier.width(8.dp))
                                                Text("CONTINUE WITH GOOGLE", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = onNavigateBack,
                                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = VoidBlack),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                            ) {
                                                Text("RETURN TO STUDIO", style = MaterialTheme.typography.labelLarge)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    signOut(credentialManager, scope) {
                                                        authStatusMessage = "Signed out safely."
                                                    }
                                                },
                                                border = BorderStroke(1.dp, CrimsonStrike),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("sign_out_button"),
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("SIGN OUT", color = CrimsonStrike, style = MaterialTheme.typography.labelLarge)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AuthVerificationChannel.EMAIL_OTP,
                        AuthVerificationChannel.SMS_OTP,
                        -> {
                            val isEmail = selectedChannel == AuthVerificationChannel.EMAIL_OTP
                            val channelName = if (isEmail) "EMAIL" else "SMS"
                            Surface(
                                color = CarbonRack,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, GunmetalBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = if (isEmail) "Email 6-Digit Verification" else "SMS 6-Digit Verification",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Live external ${if (isEmail) "Email link/OTP" else "SMS OTP"} dispatch requires enabling that provider in Firebase Console. Use the Challenge Code Generator below to test the 6-box Dynamic Island green verified / red error lock right now, and use Google Sign-In for live cloud authentication.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )

                                    OutlinedTextField(
                                        value = targetContactInput,
                                        onValueChange = { targetContactInput = it },
                                        label = { Text(if (isEmail) "Email Address" else "Phone Number (+234...)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = if (isEmail) KeyboardType.Email else KeyboardType.Phone,
                                        ),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = CyberCyan,
                                            unfocusedBorderColor = GunmetalBorder,
                                            focusedTextColor = TextPrimary,
                                            unfocusedTextColor = TextPrimary,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )

                                    OutlinedButton(
                                        onClick = {
                                            val generated = (100000 + Random.nextInt(900000)).toString()
                                            activeChallengeCode = generated
                                            otpCode = ""
                                            otpVisualState = OtpBoxVisualState.IDLE
                                        },
                                        border = BorderStroke(1.dp, HellfireEmber),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("generate_otp_challenge_button"),
                                    ) {
                                        Text(
                                            text = "GENERATE 6-DIGIT $channelName CHALLENGE CODE",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = HellfireEmber,
                                        )
                                    }

                                    activeChallengeCode?.let { challenge ->
                                        Surface(
                                            color = ObsidianSurface,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = "Test Verification Code: $challenge (enter below to verify, or enter wrong digits to preview red alert)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = CyberCyan,
                                                modifier = Modifier.padding(10.dp),
                                            )
                                        }
                                    }

                                    // 6-Box OTP Input Row
                                    SixDigitOtpRow(
                                        code = otpCode,
                                        visualState = otpVisualState,
                                        onCodeChanged = { updated ->
                                            val digits = updated.filter(Char::isDigit).take(6)
                                            otpCode = digits
                                            if (digits.length < 6) {
                                                otpVisualState = OtpBoxVisualState.IDLE
                                            }
                                            if (digits.length == 6 && activeChallengeCode != null) {
                                                val ok = accountViewModel.triggerOtpVerificationFeedback(
                                                    enteredCode = digits,
                                                    expectedCode = activeChallengeCode!!,
                                                    channel = channelName,
                                                )
                                                otpVisualState = if (ok) OtpBoxVisualState.VERIFIED_GREEN else OtpBoxVisualState.ERROR_RED
                                            }
                                        },
                                    )

                                    Button(
                                        onClick = {
                                            val expected = activeChallengeCode
                                            if (expected == null) {
                                                authStatusMessage = "Tap 'Generate 6-Digit Challenge Code' first."
                                            } else {
                                                val ok = accountViewModel.triggerOtpVerificationFeedback(
                                                    enteredCode = otpCode,
                                                    expectedCode = expected,
                                                    channel = channelName,
                                                )
                                                otpVisualState = if (ok) OtpBoxVisualState.VERIFIED_GREEN else OtpBoxVisualState.ERROR_RED
                                                authStatusMessage = if (ok) {
                                                    "Verified! Check the green shield animation on the Dynamic Island."
                                                } else {
                                                    "Code did not match $expected — boxes flashed red."
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (otpVisualState == OtpBoxVisualState.VERIFIED_GREEN) VenomGreen else CrimsonStrike,
                                            contentColor = if (otpVisualState == OtpBoxVisualState.VERIFIED_GREEN) VoidBlack else TextPrimary,
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("verify_otp_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (otpVisualState == OtpBoxVisualState.VERIFIED_GREEN) Icons.Default.CheckCircle else Icons.Default.Shield,
                                            contentDescription = null,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = if (otpVisualState == OtpBoxVisualState.VERIFIED_GREEN) "VERIFIED!" else "VERIFY 6-BOX CODE",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Fingerprint & Face Unlock Security Card
                item {
                    Surface(
                        color = CarbonRack,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, if (biometricEnabled) VenomGreen.copy(alpha = 0.6f) else GunmetalBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Fingerprint & Face Unlock",
                                        tint = if (biometricEnabled) VenomGreen else CyberCyan,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Fingerprint & Face Unlock",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = if (biometricsSupported) {
                                                "Hardware biometric / face lock ready on this device"
                                            } else {
                                                "Configure Fingerprint, Face, or PIN in Android Settings"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                        )
                                    }
                                }
                                Switch(
                                    checked = biometricEnabled,
                                    enabled = biometricsSupported,
                                    onCheckedChange = { enabled ->
                                        if (enabled && activity != null) {
                                            launchBiometricPrompt(
                                                activity = activity,
                                                title = "Enable StrikeCut Biometric Lock",
                                                subtitle = "Confirm Fingerprint or Face Unlock",
                                                onSuccess = {
                                                    accountViewModel.setBiometricPreference(true)
                                                    accountViewModel.markBiometricUnlocked()
                                                },
                                                onError = { err ->
                                                    authStatusMessage = err
                                                },
                                            )
                                        } else {
                                            accountViewModel.setBiometricPreference(false)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = VenomGreen,
                                        checkedTrackColor = VenomGreen.copy(alpha = 0.35f),
                                    ),
                                )
                            }

                            if (biometricsSupported && activity != null) {
                                OutlinedButton(
                                    onClick = {
                                        launchBiometricPrompt(
                                            activity = activity,
                                            onSuccess = {
                                                accountViewModel.markBiometricUnlocked()
                                                authStatusMessage = "Fingerprint / Face Unlock verified!"
                                            },
                                            onError = { err ->
                                                authStatusMessage = err
                                            },
                                        )
                                    },
                                    border = BorderStroke(1.dp, CyberCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("test_biometric_button"),
                                ) {
                                    Icon(Icons.Default.LockOpen, contentDescription = null, tint = CyberCyan, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("UNLOCK NOW WITH FINGERPRINT / FACE", style = MaterialTheme.typography.labelLarge, color = CyberCyan)
                                }
                            }
                        }
                    }
                }

                // Inline status banner
                authStatusMessage?.let { msg ->
                    item {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                // User profile diagnostics if signed in
                userAccount?.let { acc ->
                    item {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "UID: ${acc.userId.take(10)}… • Role: ${acc.role} • Pro: ${if (acc.proUnlocked || accountViewModel.isOwner) "ACTIVE" else "FREE TIER"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }

                item {
                    CopyrightAndVersionFooter()
                }
            }
        }
    }
}

@Composable
private fun SixDigitOtpRow(
    code: String,
    visualState: OtpBoxVisualState,
    onCodeChanged: (String) -> Unit,
) {
    val boxColor by animateColorAsState(
        targetValue = when (visualState) {
            OtpBoxVisualState.IDLE -> CyberCyan
            OtpBoxVisualState.VERIFIED_GREEN -> VenomGreen
            OtpBoxVisualState.ERROR_RED -> CrimsonStrike
        },
        label = "otpBoxBorder",
    )

    BasicTextField(
        value = code,
        onValueChange = onCodeChanged,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        cursorBrush = SolidColor(boxColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_six_box_input"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                repeat(6) { index ->
                    val char = code.getOrNull(index)?.toString() ?: ""
                    val isFocused = code.length == index
                    val borderColor = when {
                        visualState != OtpBoxVisualState.IDLE -> boxColor
                        isFocused -> CyberCyan
                        char.isNotEmpty() -> CyberCyan.copy(alpha = 0.7f)
                        else -> GunmetalBorder
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .shadow(
                                elevation = if (visualState != OtpBoxVisualState.IDLE) 12.dp else 0.dp,
                                shape = RoundedCornerShape(10.dp),
                                ambientColor = boxColor,
                                spotColor = boxColor,
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .background(SteelBezel)
                            .border(2.dp, borderColor, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = char.ifEmpty { "•" },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = when (visualState) {
                                OtpBoxVisualState.VERIFIED_GREEN -> VenomGreen
                                OtpBoxVisualState.ERROR_RED -> CrimsonStrike
                                OtpBoxVisualState.IDLE -> if (char.isNotEmpty()) TextPrimary else TextMuted
                            },
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        },
    )
}
