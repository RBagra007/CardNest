package com.cardnest.vault.ui.screens.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.security.SecureClipboardManager
import com.cardnest.vault.security.SecureScreenEffect
import com.cardnest.vault.ui.components.CreditCardPreview
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.components.UtilizationBar
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CardDetailScreen(
    viewModel: CardDetailViewModel,
    clipboardManager: SecureClipboardManager,
    clipboardAutoClearSeconds: Long = SecureClipboardManager.AUTO_CLEAR_DELAY_SECONDS,
    flagSecureGlobal: Boolean,
    onBack: () -> Unit,
    onEditCard: (Long) -> Unit
) {
    SecureScreenEffect(enforceAlways = true, globalPreferenceEnabled = flagSecureGlobal)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var revealFullNumber by remember { mutableStateOf(false) }
    var showBalanceDialog by remember { mutableStateOf(false) }
    var showAddSpendDialog by remember { mutableStateOf(false) }
    var showRewardDialog by remember { mutableStateOf(false) }
    var showAddEmiDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun copySensitiveField(label: String, value: String) {
        clipboardManager.copySensitive(
            label = label,
            value = value,
            autoClearSeconds = clipboardAutoClearSeconds,
            onAutoCleared = {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        message = "Clipboard auto-cleared for your security",
                        duration = SnackbarDuration.Short
                    )
                }
            }
        )
        scope.launch {
            snackbarHostState.showSnackbar(
                message = "$label copied • auto-clears in ${clipboardAutoClearSeconds}s",
                duration = SnackbarDuration.Short
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.card?.nickname ?: "Card Details")
                        state.card?.let {
                            Text(
                                text = it.displayCategory,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    state.card?.let { card ->
                        IconButton(onClick = { onEditCard(card.id) }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit card")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete card")
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val card = state.card
        if (card == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (state.isLoading) "Loading..." else "Card not found")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CreditCardPreview(
                bankName = card.displayCategory,
                nickname = card.nickname,
                cardholderName = card.cardholderName,
                displayNumber = if (revealFullNumber) card.formattedFullNumber else card.maskedNumber,
                expiryText = card.formattedExpiry,
                network = card.network,
                colorPreset = card.colorPreset,
                badgeLabel = "${card.feeBadgeLabel} • ${Formatters.dueStatusText(card.daysUntilDue)}"
            )

            // Reveal + One-Tap Masked Copy Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { revealFullNumber = !revealFullNumber },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (revealFullNumber) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (revealFullNumber) "Hide" else "Reveal")
                }

                OutlinedButton(
                    onClick = { copySensitiveField("Last 4 digits", card.lastFour) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Last 4")
                }

                OutlinedButton(
                    onClick = { copySensitiveField("Expiry", card.formattedExpiry) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Expiry")
                }
            }

            if (revealFullNumber) {
                Button(
                    onClick = { copySensitiveField("Card number", card.cardNumber) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Copy Full Number (Auto-clears in 30s)")
                }
                if (card.hasCvv) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("CVV (Encrypted)", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
                                Text(card.cvv, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { copySensitiveField("CVV", card.cvv) },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Copy CVV")
                            }
                        }
                    }
                }
            } else if (card.hasCvv) {
                Text(
                    text = "CVV saved: ${card.maskedCvv} (tap Reveal above to view or copy)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Billing Cycle, Grace Days After Statement & Interest-Free Advisor
            DetailSectionCard(title = "Statement & Due Cycle") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InfoItem("Statement Day", "Day ${card.statementDay}")
                    InfoItem("Grace Period", "+${card.graceDaysAfterStatement} days")
                    InfoItem("Next Due", Formatters.shortDate(card.nextDueDate))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Next statement in ${card.daysUntilNextStatement}d • Swipe today for ~${card.interestFreeDaysToday} interest-free days",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                if (card.daysUntilExpiry in 0..60) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Card expires in ${card.daysUntilExpiry} day(s).",
                        color = UtilizationAmber,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = viewModel::markBillPaid,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Mark Bill Paid & Advance Cycle")
                }
                if (card.canRevertToUnpaid) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = viewModel::revertBillToUnpaid,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Revert to Unpaid (${Formatters.shortDate(card.previousDueDate!!)})")
                    }
                }
            }

            // Utilization & Balance Editor
            DetailSectionCard(
                title = "Credit Limit & Utilization",
                actionLabel = "Update",
                onAction = { showBalanceDialog = true }
            ) {
                UtilizationBar(
                    percent = card.utilizationPercent,
                    level = card.utilizationLevel,
                    height = 12.dp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InfoItem("Billed", Formatters.currency(card.billedBalance))
                    InfoItem("Unbilled", Formatters.currency(card.unbilledBalance))
                    InfoItem("Limit", Formatters.currency(card.creditLimit))
                }
                if (card.amountToReachHealthyUtilization > 0.0) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = UtilizationAmber.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "CIBIL Tip: Pay ${Formatters.currency(card.amountToReachHealthyUtilization)} to bring this card below 30%.",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Reward Points Ledger & Best Spend Category
            DetailSectionCard(
                title = "Rewards & Category",
                actionLabel = "Update",
                onAction = { showRewardDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    InfoItem("Points", "${card.rewardPoints}")
                    InfoItem("Est. Value", Formatters.currency(card.rewardValueInr))
                    InfoItem("Best For", card.bestCategory)
                }
                card.rewardExpiryDate?.let { expiry ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Points expire: ${Formatters.fullDate(expiry)}" +
                            (card.daysUntilRewardExpiry?.let { " (${it}d left)" } ?: ""),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if ((card.daysUntilRewardExpiry ?: 999L) <= 30L) UtilizationAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Lounge Access Visit Counter
            if (card.hasLoungeQuota) {
                DetailSectionCard(
                    title = "Lounge Counter (${card.loungeResetPeriod})",
                    actionLabel = "Reset",
                    onAction = viewModel::resetLoungeCounts
                ) {
                    if (card.domesticLoungeTotal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Domestic: ${card.domesticLoungeLeft}/${card.domesticLoungeTotal} left", fontWeight = FontWeight.SemiBold)
                            Row {
                                TextButton(onClick = { viewModel.adjustDomesticLounge(-1) }) { Text("-1") }
                                FilledTonalButton(onClick = { viewModel.adjustDomesticLounge(1) }) { Text("+1 Used") }
                            }
                        }
                    }
                    if (card.intlLoungeTotal > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("International: ${card.intlLoungeLeft}/${card.intlLoungeTotal} left", fontWeight = FontWeight.SemiBold)
                            Row {
                                TextButton(onClick = { viewModel.adjustIntlLounge(-1) }) { Text("-1") }
                                FilledTonalButton(onClick = { viewModel.adjustIntlLounge(1) }) { Text("+1 Used") }
                            }
                        }
                    }
                }
            }

            // LTF Status OR Annual Fee & Waiver Tracker (+ Quick Add Spend)
            if (card.isLifetimeFree) {
                DetailSectionCard(title = "Fee Status") {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Lifetime Free (LTF) — Zero annual or renewal fees.",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            } else {
                DetailSectionCard(
                    title = "Annual Fee & Waiver",
                    actionLabel = if (card.feeWaiverTarget > 0.0) "+ Spend" else null,
                    onAction = if (card.feeWaiverTarget > 0.0) ({ showAddSpendDialog = true }) else null
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        InfoItem("Annual Fee", Formatters.currency(card.annualFee))
                        InfoItem(
                            "Renewal Date",
                            card.annualFeeDate?.let(Formatters::fullDate) ?: "Not set"
                        )
                    }
                    if (card.feeWaiverTarget > 0.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { card.feeWaiverProgressRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (card.remainingForFeeWaiver <= 0.0) {
                                "Fee waiver spend target achieved!"
                            } else {
                                "${Formatters.currency(card.annualSpendProgress)} / ${Formatters.currency(card.feeWaiverTarget)} spent • ${Formatters.currency(card.remainingForFeeWaiver)} left"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Benefits, Lounge Access, Milestones & Customer Care
            DetailSectionCard(title = "Benefits & Lounge Access") {
                if (card.loungeAccessNotes.isNotBlank()) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Rounded.Flight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(top = 2.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Lounge Access", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                            Text(card.loungeAccessNotes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (card.benefitsNotes.isNotBlank()) {
                    Text("Cashback & Perks", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    Text(card.benefitsNotes, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (card.rewardMilestones.isNotBlank()) {
                    Text("Reward Milestones", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    Text(card.rewardMilestones, style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                if (card.customerCareNumber.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${card.customerCareNumber}"))
                            context.startActivity(dialIntent)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Customer Care: ${card.customerCareNumber}")
                    }
                }
                if (card.loungeAccessNotes.isBlank() && card.benefitsNotes.isBlank() &&
                    card.rewardMilestones.isBlank() && card.customerCareNumber.isBlank()
                ) {
                    Text(
                        text = "Tap Edit to add lounge access rules, cashback categories, milestones, or customer care number.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // EMI Tracker
            DetailSectionCard(
                title = "Active EMIs (${state.emis.size})",
                actionLabel = "Add EMI",
                onAction = { showAddEmiDialog = true }
            ) {
                if (state.emis.isEmpty()) {
                    Text(
                        text = "No EMIs tracked on this card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    state.emis.forEachIndexed { index, emi ->
                        EmiRow(
                            emi = emi,
                            onMarkPaid = { viewModel.markEmiPaid(emi) },
                            onRevertUnpaid = { viewModel.revertEmiUnpaid(emi) },
                            onDelete = { viewModel.deleteEmi(emi.id) }
                        )
                        if (index < state.emis.lastIndex) {
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showBalanceDialog && state.card != null) {
        UpdateBalanceDialog(
            card = state.card!!,
            onDismiss = { showBalanceDialog = false },
            onSave = { billed, unbilled ->
                viewModel.updateBalances(billed, unbilled)
                showBalanceDialog = false
            }
        )
    }

    if (showRewardDialog && state.card != null) {
        var ptsText by remember { mutableStateOf(state.card!!.rewardPoints.toString()) }
        AlertDialog(
            onDismissRequest = { showRewardDialog = false },
            title = { Text("Update Reward Points") },
            text = {
                OutlinedTextField(
                    value = ptsText,
                    onValueChange = { ptsText = it.filter(Char::isDigit) },
                    label = { Text("Current Reward Points") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateRewardPoints(ptsText.toLongOrNull() ?: 0L)
                        showRewardDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRewardDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddSpendDialog) {
        AddSpendDialog(
            onDismiss = { showAddSpendDialog = false },
            onAdd = { amt ->
                viewModel.addAnnualSpend(amt)
                showAddSpendDialog = false
            }
        )
    }

    if (showAddEmiDialog) {
        AddEmiDialog(
            onDismiss = { showAddEmiDialog = false },
            onAdd = { name, amount, dueDay, months ->
                viewModel.addEmi(name, amount, dueDay, months)
                showAddEmiDialog = false
            }
        )
    }

    if (showDeleteConfirm && state.card != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Card?") },
            text = { Text("Remove ${state.card!!.nickname} (••${state.card!!.lastFour}) and all its EMI reminders permanently from this device?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteCard(onBack)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DetailSectionCard(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        if (actionLabel.startsWith("Add") || actionLabel.startsWith("+")) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(actionLabel.removePrefix("+ "))
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun InfoItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun EmiRow(
    emi: EmiReminder,
    onMarkPaid: () -> Unit,
    onRevertUnpaid: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(emi.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${Formatters.currency(emi.monthlyAmount)}/mo • Due day ${emi.dueDay} • ${emi.remainingMonths} mo left",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!emi.isCompleted && !emi.isPaidForCurrentMonth) {
            TextButton(onClick = onMarkPaid) { Text("Paid") }
        } else if (emi.isPaidForCurrentMonth) {
            TextButton(onClick = onRevertUnpaid) { Text("Unpaid") }
        }
        IconButton(onClick = onDelete) {
            Icon(Icons.Rounded.Delete, contentDescription = "Remove EMI", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun UpdateBalanceDialog(
    card: CreditCard,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit
) {
    var billedText by remember { mutableStateOf(card.billedBalance.toLong().toString()) }
    var unbilledText by remember { mutableStateOf(card.unbilledBalance.toLong().toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Balances") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = billedText,
                    onValueChange = { billedText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Billed Balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = unbilledText,
                    onValueChange = { unbilledText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Current Unbilled Balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        billedText.toDoubleOrNull() ?: 0.0,
                        unbilledText.toDoubleOrNull() ?: 0.0
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddSpendDialog(
    onDismiss: () -> Unit,
    onAdd: (Double) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Annual Spend") },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                label = { Text("Amount to add toward fee waiver") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amount.toDoubleOrNull() ?: 0.0
                    if (value > 0.0) onAdd(value)
                }
            ) { Text("Add") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddEmiDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Double, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var dueDay by remember { mutableStateOf("5") }
    var months by remember { mutableStateOf("6") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add EMI Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("EMI Name") },
                    placeholder = { Text("e.g. Laptop No-Cost EMI") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Monthly Amount") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it.filter(Char::isDigit).take(2) },
                        label = { Text("Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = months,
                        onValueChange = { months = it.filter(Char::isDigit).take(2) },
                        label = { Text("Months Left") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    val day = dueDay.toIntOrNull() ?: 5
                    val mo = months.toIntOrNull() ?: 1
                    if (name.isNotBlank() && amt > 0.0 && mo > 0) {
                        onAdd(name, amt, day, mo)
                    }
                }
            ) { Text("Add EMI") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
