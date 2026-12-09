package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.StrikePolicyConstants
import com.example.ui.components.TacticalSectionHeader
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
import com.example.viewmodel.AccountSessionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PalmPayUpgradeSheet(
    accountViewModel: AccountSessionViewModel,
    onDismiss: () -> Unit,
    onOpenSignIn: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val appConfig by accountViewModel.appConfig.collectAsStateWithLifecycle()
    val paymentRequests by accountViewModel.paymentRequests.collectAsStateWithLifecycle()
    val actionStatus by accountViewModel.actionStatus.collectAsStateWithLifecycle()

    var senderName by remember { mutableStateOf(accountViewModel.authDisplayName.orEmpty()) }
    var palmpayRef by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("2500") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = TextPrimary,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TacticalSectionHeader(
                    title = "StrikeCut PRO // PalmPay Upgrade",
                    badge = appConfig.proPriceLabel,
                    accent = KillGold,
                )
            }

            item {
                Surface(
                    color = CarbonRack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, KillGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "PRO UNLOCKS ALL PREMIUM ENGINE FEATURES:",
                            style = MaterialTheme.typography.labelLarge,
                            color = KillGold,
                        )
                        Text(
                            text = "• Unlimited Editing (No 2-Hour / 10-Hour Cooldown)\n• 1440p 2K & 2160p 4K 60FPS Master Export\n• H.265 HEVC Ultra Compression Codec\n• Pro Demon Red / Cyber Blood LUTs & Soft-Clipper Bass Punch",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                        )
                    }
                }
            }

            item {
                Surface(
                    color = CarbonRack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CyberCyan.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = CyberCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("PAY TO ${StrikePolicyConstants.OWNER_HANDLE}'s PALMPAY", style = MaterialTheme.typography.titleMedium, color = CyberCyan)
                        }
                        Text("Bank / Wallet: ${appConfig.palmpayBankName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text("Account Name: ${appConfig.palmpayAccountName}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Text("Account Number: ${appConfig.palmpayAccountNumber}", style = MaterialTheme.typography.titleLarge, color = VenomGreen)
                        Text(
                            text = "Note: Personal PalmPay does not provide a direct debit-card checkout API without Paystack, Flutterwave, or Google Play Billing. Transfer via PalmPay and submit your transaction reference below for instant owner verification.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                        )
                    }
                }
            }

            if (accountViewModel.currentUserId == null) {
                item {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenSignIn()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonStrike),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text("SIGN IN WITH GOOGLE TO SUBMIT PAYMENT", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                item {
                    OutlinedTextField(
                        value = senderName,
                        onValueChange = { senderName = it },
                        label = { Text("Your PalmPay Sender Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = GunmetalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = palmpayRef,
                        onValueChange = { palmpayRef = it },
                        label = { Text("PalmPay Transfer Reference / Session ID") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = GunmetalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("palmpay_ref_input"),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter(Char::isDigit) },
                        label = { Text("Amount Sent (NGN)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CyberCyan,
                            unfocusedBorderColor = GunmetalBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            val amt = amountText.toIntOrNull() ?: 0
                            if (senderName.isNotBlank() && palmpayRef.isNotBlank() && amt > 0) {
                                accountViewModel.submitPalmPayProof(senderName, palmpayRef, amt)
                                palmpayRef = ""
                            }
                        },
                        enabled = senderName.isNotBlank() && palmpayRef.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = KillGold, contentColor = VoidBlack),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("submit_palmpay_proof_button"),
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("SUBMIT PALMPAY PROOF", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            actionStatus?.let { msg ->
                item {
                    Surface(
                        color = CarbonRack,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, VenomGreen),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = VenomGreen, modifier = Modifier.padding(10.dp))
                    }
                }
            }

            if (paymentRequests.isNotEmpty()) {
                item {
                    TacticalSectionHeader(title = "Your Payment Submissions", badge = "${paymentRequests.size}", accent = CyberCyan)
                }
                items(paymentRequests, key = { it.id }) { req ->
                    val statusColor = when (req.status) {
                        "APPROVED" -> VenomGreen
                        "REJECTED" -> CrimsonStrike
                        else -> KillGold
                    }
                    Surface(
                        color = CarbonRack,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Ref: ${req.palmpayRef}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("₦${req.amountNaira} • ${req.senderName}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Text(req.status, style = MaterialTheme.typography.labelLarge, color = statusColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminConsoleDialog(
    accountViewModel: AccountSessionViewModel,
    onDismiss: () -> Unit,
) {
    if (!accountViewModel.isOwner) return

    val paymentRequests by accountViewModel.paymentRequests.collectAsStateWithLifecycle()
    val appConfig by accountViewModel.appConfig.collectAsStateWithLifecycle()
    val actionStatus by accountViewModel.actionStatus.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableStateOf(0) }
    var githubRepo by remember(appConfig.githubRepo) { mutableStateOf(appConfig.githubRepo) }
    var accountName by remember(appConfig.palmpayAccountName) { mutableStateOf(appConfig.palmpayAccountName) }
    var accountNumber by remember(appConfig.palmpayAccountNumber) { mutableStateOf(appConfig.palmpayAccountNumber) }
    var bankName by remember(appConfig.palmpayBankName) { mutableStateOf(appConfig.palmpayBankName) }
    var priceLabel by remember(appConfig.proPriceLabel) { mutableStateOf(appConfig.proPriceLabel) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = KillGold)
                Spacer(Modifier.width(8.dp))
                Text("CHIMEXCMB OWNER CONSOLE", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Payments (${paymentRequests.count { it.status == "PENDING" }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KillGold.copy(alpha = 0.25f),
                            selectedLabelColor = KillGold,
                        ),
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("PalmPay & GitHub") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CyberCyan.copy(alpha = 0.25f),
                            selectedLabelColor = CyberCyan,
                        ),
                    )
                }

                actionStatus?.let { msg ->
                    Text(msg, style = MaterialTheme.typography.labelSmall, color = VenomGreen)
                }

                if (selectedTab == 0) {
                    if (paymentRequests.isEmpty()) {
                        Text("No PalmPay submissions yet.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 300.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(paymentRequests, key = { it.id }) { req ->
                                Surface(
                                    color = CarbonRack,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, GunmetalBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text("${req.senderName} (${req.userEmail})", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("Ref: ${req.palmpayRef} • ₦${req.amountNaira} • ${req.status}", style = MaterialTheme.typography.labelSmall, color = CyberCyan)
                                        if (req.status == "PENDING") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { accountViewModel.reviewPayment(req.id, req.userId, approve = true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = VenomGreen, contentColor = VoidBlack),
                                                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                                ) {
                                                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("APPROVE", style = MaterialTheme.typography.labelSmall)
                                                }
                                                OutlinedButton(
                                                    onClick = { accountViewModel.reviewPayment(req.id, req.userId, approve = false) },
                                                    border = BorderStroke(1.dp, CrimsonStrike),
                                                    modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = null, tint = CrimsonStrike, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("REJECT", color = CrimsonStrike, style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item {
                            OutlinedTextField(
                                value = githubRepo,
                                onValueChange = { githubRepo = it },
                                label = { Text("GitHub Repo (owner/repo)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = bankName,
                                onValueChange = { bankName = it },
                                label = { Text("Wallet / Bank Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = accountName,
                                onValueChange = { accountName = it },
                                label = { Text("PalmPay Account Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = accountNumber,
                                onValueChange = { accountNumber = it },
                                label = { Text("PalmPay Account Number") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            OutlinedTextField(
                                value = priceLabel,
                                onValueChange = { priceLabel = it },
                                label = { Text("Pro Price Label") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        item {
                            Button(
                                onClick = {
                                    accountViewModel.saveAdminAppConfig(
                                        githubRepo = githubRepo,
                                        accountName = accountName,
                                        accountNumber = accountNumber,
                                        bankName = bankName,
                                        priceLabel = priceLabel,
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CyberCyan, contentColor = VoidBlack),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text("SAVE ADMIN CONFIG", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                accountViewModel.clearActionStatus()
                onDismiss()
            }) {
                Text("CLOSE", color = CyberCyan)
            }
        },
    )
}
