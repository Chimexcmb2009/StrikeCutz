package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.GitHubReleaseInfo
import com.example.data.StrikePolicyConstants
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.GunmetalBorder
import com.example.ui.theme.KillGold
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VenomGreen
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.DynamicIslandEvent
import com.example.viewmodel.SessionStatus
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DynamicIslandPill(
    sessionStatus: SessionStatus,
    dynamicIslandEvent: DynamicIslandEvent,
    githubUpdate: GitHubReleaseInfo?,
    isOwner: Boolean,
    onTapUpdate: (String) -> Unit,
    onTapAccount: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoShakeX = remember { Animatable(0f) }

    LaunchedEffect(dynamicIslandEvent) {
        when (dynamicIslandEvent) {
            is DynamicIslandEvent.OtpVerified,
            is DynamicIslandEvent.OtpRejected,
            -> {
                val pattern = listOf(-12f, 12f, -10f, 10f, -6f, 6f, -3f, 0f)
                for (offset in pattern) {
                    logoShakeX.animateTo(
                        targetValue = offset,
                        animationSpec = tween(durationMillis = 48),
                    )
                }
            }
            else -> logoShakeX.snapTo(0f)
        }
    }

    val targetAccent = when (dynamicIslandEvent) {
        is DynamicIslandEvent.OtpVerified -> VenomGreen
        is DynamicIslandEvent.OtpRejected -> CrimsonStrike
        is DynamicIslandEvent.UpdateReady -> KillGold
        is DynamicIslandEvent.Info -> CyberCyan
        DynamicIslandEvent.Idle -> when (sessionStatus) {
            is SessionStatus.UnlimitedOwnerOrPro -> if (sessionStatus.isOwner) KillGold else VenomGreen
            is SessionStatus.ActiveWindow -> CyberCyan
            is SessionStatus.GuestTrialAvailable -> CyberCyan
            is SessionStatus.GuestTrialExhausted -> CrimsonStrike
            is SessionStatus.CooldownLocked -> CrimsonStrike
        }
    }

    val animatedBorder by animateColorAsState(
        targetValue = targetAccent,
        animationSpec = tween(durationMillis = 280),
        label = "islandBorder",
    )

    val glowElevation by animateDpAsState(
        targetValue = when (dynamicIslandEvent) {
            is DynamicIslandEvent.OtpVerified,
            is DynamicIslandEvent.OtpRejected,
            -> 18.dp
            else -> 8.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "islandGlow",
    )

    val headline = when (dynamicIslandEvent) {
        is DynamicIslandEvent.OtpVerified -> dynamicIslandEvent.message
        is DynamicIslandEvent.OtpRejected -> dynamicIslandEvent.message
        is DynamicIslandEvent.UpdateReady -> "UPDATE ${dynamicIslandEvent.info.latestTag} READY"
        is DynamicIslandEvent.Info -> dynamicIslandEvent.message
        DynamicIslandEvent.Idle -> when (sessionStatus) {
            is SessionStatus.UnlimitedOwnerOrPro -> {
                if (isOwner || sessionStatus.isOwner) {
                    "OWNER // CHIMEXCMB UNLIMITED"
                } else {
                    "PRO STUDIO // UNLIMITED"
                }
            }
            is SessionStatus.ActiveWindow -> "FREE ACCESS: ${formatCountdownHms(sessionStatus.remainingMs)}"
            is SessionStatus.GuestTrialAvailable -> "FREE TRIAL: 1 EDIT LEFT"
            is SessionStatus.GuestTrialExhausted -> "TRIAL USED • SIGN IN"
            is SessionStatus.CooldownLocked -> "COOLDOWN: ${formatCountdownHms(sessionStatus.remainingMs)}"
        }
    }

    val icon = when (dynamicIslandEvent) {
        is DynamicIslandEvent.OtpVerified -> Icons.Default.VerifiedUser
        is DynamicIslandEvent.OtpRejected -> Icons.Default.ErrorOutline
        is DynamicIslandEvent.UpdateReady -> Icons.Default.SystemUpdate
        is DynamicIslandEvent.Info -> Icons.Default.Bolt
        DynamicIslandEvent.Idle -> when (sessionStatus) {
            is SessionStatus.UnlimitedOwnerOrPro -> if (isOwner || sessionStatus.isOwner) Icons.Default.AdminPanelSettings else Icons.Default.VerifiedUser
            is SessionStatus.ActiveWindow,
            is SessionStatus.GuestTrialAvailable,
            -> Icons.Default.Timer
            is SessionStatus.GuestTrialExhausted,
            is SessionStatus.CooldownLocked,
            -> Icons.Default.LockClock
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 6.dp, start = 16.dp, end = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            color = VoidBlack.copy(alpha = 0.94f),
            shape = RoundedCornerShape(999.dp),
            border = BorderStroke(1.5.dp, animatedBorder),
            modifier = Modifier
                .shadow(
                    elevation = glowElevation,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = animatedBorder,
                    spotColor = animatedBorder,
                )
                .clip(RoundedCornerShape(999.dp))
                .clickable {
                    if (dynamicIslandEvent is DynamicIslandEvent.UpdateReady) {
                        onTapUpdate(dynamicIslandEvent.info.downloadUrl)
                    } else if (githubUpdate?.updateAvailable == true && dynamicIslandEvent == DynamicIslandEvent.Idle) {
                        onTapUpdate(githubUpdate.downloadUrl)
                    } else {
                        onTapAccount()
                    }
                }
                .testTag("dynamic_island_pill"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(logoShakeX.value.roundToInt(), 0) }
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(animatedBorder.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = "Status Indicator",
                        tint = animatedBorder,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (dynamicIslandEvent is DynamicIslandEvent.OtpVerified) VenomGreen
                    else if (dynamicIslandEvent is DynamicIslandEvent.OtpRejected) CrimsonStrike
                    else TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                if (githubUpdate?.updateAvailable == true && dynamicIslandEvent == DynamicIslandEvent.Idle) {
                    Surface(
                        color = KillGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, KillGold),
                    ) {
                        Text(
                            text = "UPDATE",
                            style = MaterialTheme.typography.labelSmall,
                            color = KillGold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CopyrightAndVersionFooter(
    onCheckUpdates: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR).coerceAtLeast(StrikePolicyConstants.COPYRIGHT_START_YEAR) }
    val yearSpan = if (currentYear > StrikePolicyConstants.COPYRIGHT_START_YEAR) {
        "${StrikePolicyConstants.COPYRIGHT_START_YEAR}–$currentYear"
    } else {
        "${StrikePolicyConstants.COPYRIGHT_START_YEAR}–Present"
    }

    Surface(
        color = ObsidianSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GunmetalBorder),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "© $yearSpan ${StrikePolicyConstants.OWNER_HANDLE} • All Rights Reserved",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                textAlign = TextAlign.Center,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "StrikeCut Engine v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
                if (onCheckUpdates != null) {
                    Spacer(Modifier.width(10.dp))
                    Surface(
                        color = CarbonRack,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .heightIn(min = 32.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onCheckUpdates() }
                            .testTag("check_updates_footer_button"),
                    ) {
                        Text(
                            text = "CHECK RELEASE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyan,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        )
                    }
                }
            }
            Text(
                text = "Owner Admin: ${StrikePolicyConstants.OWNER_HANDLE}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
            )
        }
    }
}

fun formatCountdownHms(ms: Long): String {
    val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
}
