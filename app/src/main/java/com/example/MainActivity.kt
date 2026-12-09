package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.launchBiometricPrompt
import com.example.auth.signOut
import com.example.data.FirestoreAccountRepository
import com.example.data.OnlineMediaAndUpdateService
import com.example.data.TrialPreferences
import com.example.ui.components.DynamicIslandPill
import com.example.ui.screens.AdminConsoleDialog
import com.example.ui.screens.AuthAndVerificationScreen
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HubScreen
import com.example.ui.screens.OnlineSoundVaultSheet
import com.example.ui.screens.PalmPayUpgradeSheet
import com.example.ui.theme.CrimsonStrike
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.StrikeCutTheme
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AccountSessionViewModel
import com.example.viewmodel.DynamicIslandEvent
import com.example.viewmodel.StrikeEditorViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.serialization.Serializable

@Serializable
object HubRoute

@Serializable
data class EditorRoute(val projectId: String)

@Serializable
object AuthRoute

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            StrikeCutTheme {
                val context = LocalContext.current
                val scope = rememberCoroutineScope()
                val credentialManager = remember(context) { CredentialManager.create(context) }

                var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

                DisposableEffect(Unit) {
                    val listener = FirebaseAuth.AuthStateListener { auth ->
                        currentUser = auth.currentUser
                    }
                    Firebase.auth.addAuthStateListener(listener)
                    onDispose {
                        Firebase.auth.removeAuthStateListener(listener)
                    }
                }

                LaunchedEffect(Unit) {
                    attemptAutoSignIn(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                        onUnauthenticated = {},
                        scope = scope,
                    )
                }

                val editorViewModel: StrikeEditorViewModel = viewModel()
                val projects by editorViewModel.savedProjects.collectAsStateWithLifecycle()
                val recentExports by editorViewModel.recentExports.collectAsStateWithLifecycle()

                key(currentUser?.uid) {
                    val accountViewModel: AccountSessionViewModel = viewModel(
                        key = currentUser?.uid ?: "guest",
                        factory = viewModelFactory {
                            initializer {
                                val db = FirebaseFirestore.getInstance(
                                    applicationContext.getString(R.string.firestore_database_id),
                                )
                                AccountSessionViewModel(
                                    firestoreRepo = FirestoreAccountRepository(db),
                                    trialPrefs = TrialPreferences(applicationContext),
                                    onlineService = OnlineMediaAndUpdateService(applicationContext),
                                    currentUserId = currentUser?.uid,
                                    authEmail = currentUser?.email,
                                    authEmailVerified = currentUser?.isEmailVerified ?: false,
                                    authDisplayName = currentUser?.displayName,
                                )
                            }
                        },
                    )

                    val navController = rememberNavController()
                    val sessionStatus by accountViewModel.sessionStatus.collectAsStateWithLifecycle()
                    val dynamicIslandEvent by accountViewModel.dynamicIslandEvent.collectAsStateWithLifecycle()
                    val githubUpdate by accountViewModel.githubUpdate.collectAsStateWithLifecycle()
                    val userAccount by accountViewModel.userAccount.collectAsStateWithLifecycle()
                    val appConfig by accountViewModel.appConfig.collectAsStateWithLifecycle()
                    val biometricEnabled by accountViewModel.biometricEnabled.collectAsStateWithLifecycle()
                    val biometricUnlocked by accountViewModel.biometricUnlocked.collectAsStateWithLifecycle()

                    var showSoundVaultSheet by remember { mutableStateOf(false) }
                    var showPalmPayUpgradeSheet by remember { mutableStateOf(false) }
                    var showAdminConsoleDialog by remember { mutableStateOf(false) }
                    var biometricLockMessage by remember { mutableStateOf<String?>(null) }

                    val hasProAccess = accountViewModel.isOwner || (userAccount?.proUnlocked == true)

                    val openReleaseUrl: (String) -> Unit = { url ->
                        runCatching {
                            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize().background(VoidBlack)) {
                        NavHost(
                            navController = navController,
                            startDestination = HubRoute,
                        ) {
                            composable<HubRoute> {
                                HubScreen(
                                    projects = projects,
                                    recentExports = recentExports,
                                    sessionStatus = sessionStatus,
                                    isSignedIn = currentUser != null,
                                    isOwner = accountViewModel.isOwner,
                                    hasProAccess = hasProAccess,
                                    userEmail = currentUser?.email,
                                    githubUpdate = githubUpdate,
                                    onNewProject = { platform ->
                                        if (accountViewModel.canEnterEditor()) {
                                            accountViewModel.markGuestEditorOpened()
                                            val created = editorViewModel.createNewProject(platform)
                                            accountViewModel.syncProjectToCloud(created)
                                            navController.navigate(EditorRoute(created.id))
                                        } else {
                                            navController.navigate(AuthRoute)
                                        }
                                    },
                                    onOpenProject = { projectId ->
                                        if (accountViewModel.canEnterEditor()) {
                                            accountViewModel.markGuestEditorOpened()
                                            editorViewModel.openProject(projectId)
                                            navController.navigate(EditorRoute(projectId))
                                        } else {
                                            navController.navigate(AuthRoute)
                                        }
                                    },
                                    onDeleteProject = { projectId ->
                                        editorViewModel.deleteProject(projectId)
                                    },
                                    onShareExport = { uri, title ->
                                        editorViewModel.shareVideo(uri, title)
                                    },
                                    onOpenAuth = {
                                        navController.navigate(AuthRoute)
                                    },
                                    onOpenSoundVault = {
                                        showSoundVaultSheet = true
                                    },
                                    onOpenProUpgrade = {
                                        showPalmPayUpgradeSheet = true
                                    },
                                    onOpenAdminConsole = {
                                        if (accountViewModel.isOwner) {
                                            showAdminConsoleDialog = true
                                        }
                                    },
                                    onCheckUpdates = {
                                        accountViewModel.checkGithubUpdates(appConfig.githubRepo)
                                        accountViewModel.emitIslandEvent(
                                            DynamicIslandEvent.Info("Checking GitHub Releases..."),
                                        )
                                    },
                                    onOpenUpdateUrl = openReleaseUrl,
                                )
                            }

                            composable<EditorRoute> {
                                EditorScreen(
                                    viewModel = editorViewModel,
                                    hasProAccess = hasProAccess,
                                    onOpenOnlineSoundVault = {
                                        showSoundVaultSheet = true
                                    },
                                    onRequireProUpgrade = {
                                        showPalmPayUpgradeSheet = true
                                    },
                                    onSyncProject = { proj ->
                                        accountViewModel.syncProjectToCloud(proj)
                                    },
                                    onNavigateBack = {
                                        editorViewModel.refreshExports()
                                        navController.popBackStack()
                                    },
                                )
                            }

                            composable<AuthRoute> {
                                AuthAndVerificationScreen(
                                    accountViewModel = accountViewModel,
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onOpenProUpgrade = {
                                        showPalmPayUpgradeSheet = true
                                    },
                                )
                            }
                        }

                        // Biometric Gate Overlay if user enabled Fingerprint/Face quick-lock
                        val needsBiometricUnlock = currentUser != null && biometricEnabled && !biometricUnlocked
                        if (needsBiometricUnlock) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(VoidBlack.copy(alpha = 0.96f))
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    color = ObsidianSurface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.5.dp, CyberCyan),
                                    modifier = Modifier.widthIn(max = 420.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = "Biometric Locked",
                                            tint = CyberCyan,
                                            modifier = Modifier.size(52.dp),
                                        )
                                        Text(
                                            text = "STRIKECUT LOCKED",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = TextPrimary,
                                        )
                                        Text(
                                            text = "Verify with Fingerprint, Face Unlock, or Device PIN to access your studio.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center,
                                        )
                                        biometricLockMessage?.let {
                                            Text(it, style = MaterialTheme.typography.labelSmall, color = CrimsonStrike)
                                        }
                                        Button(
                                            onClick = {
                                                launchBiometricPrompt(
                                                    activity = this@MainActivity,
                                                    onSuccess = {
                                                        biometricLockMessage = null
                                                        accountViewModel.markBiometricUnlocked()
                                                    },
                                                    onError = { err ->
                                                        biometricLockMessage = err
                                                    },
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = VoidBlack),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("biometric_gate_unlock_button"),
                                        ) {
                                            Text("UNLOCK WITH FINGERPRINT / FACE", style = MaterialTheme.typography.labelLarge)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        OutlinedButton(
                                            onClick = {
                                                signOut(credentialManager, scope)
                                            },
                                            border = BorderStroke(1.dp, CrimsonStrike),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                        ) {
                                            Text("SIGN OUT", color = CrimsonStrike, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }
                        }

                        // Floating Dynamic Island Pill at Top Center
                        DynamicIslandPill(
                            sessionStatus = sessionStatus,
                            dynamicIslandEvent = dynamicIslandEvent,
                            githubUpdate = githubUpdate,
                            isOwner = accountViewModel.isOwner,
                            onTapUpdate = openReleaseUrl,
                            onTapAccount = {
                                navController.navigate(AuthRoute) {
                                    launchSingleTop = true
                                }
                            },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )

                        // Online Sound & Beat Vault Modal Sheet
                        if (showSoundVaultSheet) {
                            OnlineSoundVaultSheet(
                                accountViewModel = accountViewModel,
                                onDismiss = { showSoundVaultSheet = false },
                                onAttachDownloadedTrack = { uri, trackTitle ->
                                    editorViewModel.attachBgmTrack(uri, trackTitle)
                                },
                            )
                        }

                        // PalmPay Pro Upgrade Modal Sheet
                        if (showPalmPayUpgradeSheet) {
                            PalmPayUpgradeSheet(
                                accountViewModel = accountViewModel,
                                onDismiss = { showPalmPayUpgradeSheet = false },
                                onOpenSignIn = { navController.navigate(AuthRoute) },
                            )
                        }

                        // Owner-Only Admin Console Dialog
                        if (showAdminConsoleDialog && accountViewModel.isOwner) {
                            AdminConsoleDialog(
                                accountViewModel = accountViewModel,
                                onDismiss = { showAdminConsoleDialog = false },
                            )
                        }
                    }
                }
            }
        }
    }
}
