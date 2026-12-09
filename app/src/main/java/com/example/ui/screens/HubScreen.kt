package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GitHubReleaseInfo
import com.example.model.ExportedVideoRecord
import com.example.model.SocialPlatform
import com.example.model.StrikeProject
import com.example.ui.components.CopyrightAndVersionFooter
import com.example.ui.components.TacticalSectionHeader
import com.example.ui.components.formatCountdownHms
import com.example.ui.components.formatTimecode
import com.example.ui.theme.CarbonRack
import com.example.ui.theme.CrimsonDeep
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
import com.example.viewmodel.SessionStatus
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HubScreen(
    projects: List<StrikeProject>,
    recentExports: List<ExportedVideoRecord>,
    sessionStatus: SessionStatus,
    isSignedIn: Boolean,
    isOwner: Boolean,
    hasProAccess: Boolean,
    userEmail: String?,
    githubUpdate: GitHubReleaseInfo?,
    onNewProject: (SocialPlatform) -> Unit,
    onOpenProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onShareExport: (Uri, String) -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSoundVault: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenUpdateUrl: (String) -> Unit,
) {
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
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 54.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Brand Header
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "STRIKECUT // STUDIO",
                                style = MaterialTheme.typography.headlineLarge,
                                color = TextPrimary,
                            )
                            Text(
                                text = "DEMONIC BLOOD STRIKE HIGHLIGHT ENGINE",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonStrike,
                            )
                        }
                        Surface(
                            color = CarbonRack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Speed,
                                    contentDescription = "60 FPS Ready",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (hasProAccess) "4K60 PRO" else "1080P60",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyberCyan,
                                )
                            }
                        }
                    }
                }

                // Account, Biometric, Sound Vault, Pro & Admin Quick Action Strip
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = CarbonRack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSignedIn) VenomGreen.copy(alpha = 0.7f) else CrimsonStrike),
                            onClick = onOpenAuth,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("hub_account_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (isSignedIn) Icons.Default.Fingerprint else Icons.Default.AccountCircle,
                                    contentDescription = "Account & Biometric Access",
                                    tint = if (isSignedIn) VenomGreen else CrimsonStrike,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isSignedIn) {
                                        userEmail?.substringBefore("@")?.uppercase() ?: "ACCOUNT"
                                    } else {
                                        "SIGN IN / VERIFY"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                )
                            }
                        }

                        Surface(
                            color = CarbonRack,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.7f)),
                            onClick = onOpenSoundVault,
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("hub_online_sounds_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LibraryMusic,
                                    contentDescription = "Online Sound Vault",
                                    tint = CyberCyan,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "SOUND VAULT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CyberCyan,
                                )
                            }
                        }

                        if (!hasProAccess) {
                            Surface(
                                color = KillGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, KillGold),
                                onClick = onOpenProUpgrade,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("hub_pro_upgrade_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WorkspacePremium,
                                        contentDescription = "Upgrade to Pro",
                                        tint = KillGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "GO PRO (PALMPAY)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KillGold,
                                    )
                                }
                            }
                        }

                        if (isOwner) {
                            Surface(
                                color = KillGold.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, KillGold),
                                onClick = onOpenAdminConsole,
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("hub_admin_console_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AdminPanelSettings,
                                        contentDescription = "Owner Admin Console",
                                        tint = KillGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "OWNER ADMIN",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = KillGold,
                                    )
                                }
                            }
                        }
                    }
                }

                // GitHub Release Update Alert Banner
                if (githubUpdate?.updateAvailable == true) {
                    item {
                        Surface(
                            color = KillGold.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, KillGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SystemUpdate,
                                    contentDescription = "Update Available",
                                    tint = KillGold,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "New Release ${githubUpdate.latestTag} Available!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = KillGold,
                                    )
                                    Text(
                                        text = githubUpdate.releaseName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Button(
                                    onClick = { onOpenUpdateUrl(githubUpdate.downloadUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = KillGold, contentColor = VoidBlack),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 44.dp),
                                ) {
                                    Text("UPDATE", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Session Lock Warning Banner (if Guest trial used or 2-hour session expired)
                if (sessionStatus is SessionStatus.GuestTrialExhausted || sessionStatus is SessionStatus.CooldownLocked) {
                    item {
                        val isCooldown = sessionStatus is SessionStatus.CooldownLocked
                        Surface(
                            color = CrimsonDeep.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, CrimsonStrike),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (isCooldown) {
                                        "2-HOUR ACCESS EXPIRED • RESETS IN ${formatCountdownHms((sessionStatus as SessionStatus.CooldownLocked).remainingMs)}"
                                    } else {
                                        "FREE GUEST EDIT USED • ACCOUNT REQUIRED"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CrimsonStrike,
                                )
                                Text(
                                    text = if (isCooldown) {
                                        "Wait 10 hours for your free 2-hour session to reset, or unlock Pro permanently via PalmPay."
                                    } else {
                                        "Create or sign in to your Google account to enjoy 2 hours of editing every 10 hours for free!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = onOpenAuth,
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                                    ) {
                                        Text(if (isSignedIn) "ACCOUNT & LOCK" else "SIGN IN / VERIFY", style = MaterialTheme.typography.labelLarge)
                                    }
                                    if (!hasProAccess) {
                                        OutlinedButton(
                                            onClick = onOpenProUpgrade,
                                            border = BorderStroke(1.dp, KillGold),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.heightIn(min = 44.dp),
                                        ) {
                                            Text("UNLOCK PRO", color = KillGold, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Hero Studio Card
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, CrimsonStrike.copy(alpha = 0.65f)),
                        color = ObsidianSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_studio_hero),
                                contentDescription = "StrikeCut Editing Workstation",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                VoidBlack.copy(alpha = 0.25f),
                                                VoidBlack.copy(alpha = 0.78f),
                                                VoidBlack.copy(alpha = 0.96f),
                                            ),
                                        ),
                                    ),
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    color = CrimsonStrike.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, CrimsonStrike),
                                ) {
                                    Text(
                                        text = "MEDIA3 GPU + AUDIO MIXER",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonStrike,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                                Text(
                                    text = "TURN CLUTCHES INTO VIRAL REELS",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                )
                                Button(
                                    onClick = { onNewProject(SocialPlatform.TIKTOK) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStrike,
                                        contentColor = TextPrimary,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("launch_new_edit_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "NEW HIGHLIGHT EDIT",
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                    }
                }

                // 1-Tap Social Platform Launchers
                item {
                    TacticalSectionHeader(
                        title = "Platform Launch Presets",
                        badge = "ZERO CROP ERRORS",
                        accent = CyberCyan,
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(SocialPlatform.entries) { platform ->
                            val accent = when (platform) {
                                SocialPlatform.TIKTOK -> CrimsonStrike
                                SocialPlatform.YOUTUBE_SHORTS -> HellfireEmber
                                SocialPlatform.YOUTUBE_HD -> KillGold
                                SocialPlatform.INSTAGRAM_REELS -> CyberCyan
                                SocialPlatform.FACEBOOK -> Color(0xFF3B82F6)
                            }
                            Surface(
                                color = CarbonRack,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .width(136.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onNewProject(platform) }
                                    .testTag("platform_preset_${platform.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = platform.label.uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent,
                                    )
                                    Text(
                                        text = "${platform.aspectLabel} • ${platform.recommendedFps} FPS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "${platform.recommendedBitrateMbps} Mbps Target",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Saved Highlight Projects
                item {
                    TacticalSectionHeader(
                        title = "Saved Studio Projects",
                        badge = "${projects.size} SAVED",
                        accent = CrimsonStrike,
                    )
                }

                if (projects.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_empty_timeline),
                                    contentDescription = "No saved projects yet",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "No Edits Saved Yet",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "Start a highlight edit above, load your Blood Strike clips, grade & mix phonk audio.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(projects, key = { it.id }) { project ->
                        Surface(
                            color = CarbonRack,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenProject(project.id) }
                                .testTag("project_card_${project.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CrimsonDeep.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MovieCreation,
                                        contentDescription = null,
                                        tint = CrimsonStrike,
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = project.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${project.exportConfig.targetPlatform.label} • ${project.clips.size} clips • ${formatTimecode(project.totalDurationMs)} • ${project.colorGrade.lutPreset.label}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "Updated ${formatDateShort(project.updatedAtMs)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteProject(project.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete project",
                                        tint = TextSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = "Open project",
                                    tint = CrimsonStrike,
                                )
                            }
                        }
                    }
                }

                // Export Vault (Movies/StrikeCut)
                item {
                    TacticalSectionHeader(
                        title = "Export Vault (Gallery)",
                        badge = "${recentExports.size} READY",
                        accent = HellfireEmber,
                    )
                }

                if (recentExports.isEmpty()) {
                    item {
                        Surface(
                            color = ObsidianSurface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Exported MP4s save directly to Movies/StrikeCut/ for instant TikTok, YouTube, IG & FB posting.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                } else {
                    items(recentExports, key = { it.uriString }) { export ->
                        Surface(
                            color = SteelBezel,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GunmetalBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VideoFile,
                                    contentDescription = null,
                                    tint = HellfireEmber,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = export.displayName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val sizeMb = String.format(Locale.US, "%.1f MB", export.sizeBytes / (1024f * 1024f))
                                    Text(
                                        text = "${formatTimecode(export.durationMs)} • $sizeMb",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                                Button(
                                    onClick = { onShareExport(Uri.parse(export.uriString), export.displayName) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CrimsonStrike,
                                        contentColor = TextPrimary,
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Share exported highlight",
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text("POST", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Copyright & Version Footer
                item {
                    CopyrightAndVersionFooter(onCheckUpdates = onCheckUpdates)
                }
            }
        }
    }
}

private fun formatDateShort(ms: Long): String {
    return SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ms))
}
