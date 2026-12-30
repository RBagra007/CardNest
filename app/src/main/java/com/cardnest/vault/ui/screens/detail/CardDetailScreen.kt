package com.cardnest.vault.ui.screens.detail

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.RestartAlt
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
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    var emiToEdit by remember { mutableStateOf<EmiReminder?>(null) }
    var emiToResetUnpaid by remember { mutableStateOf<EmiReminder?>(null) }
    var emiForScheduleId by remember { mutableStateOf<Long?>(null) }
    var showCashbackDialog by remember { mutableStateOf(false) }
    var showMarkBillUnpaidDialog by remember { mutableStateOf(false) }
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
                    val prevTarget = card.previousDueDate
                        ?: com.cardnest.vault.domain.model.BillingCycleCalculator.previousCycleDate(card.nextDueDate, card.dueDay)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = viewModel::revertBillToUnpaid,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("← Prev Unpaid (${Formatters.shortDate(prevTarget)})")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { showMarkBillUnpaidDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp), tint = UtilizationAmber)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Bill Completely Unpaid", color = UtilizationAmber)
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

            // Net-Value (ROI), Forex Markup & Monthly Spending Cap
            val roi = card.roiSummary
            DetailSectionCard(
                title = "Net-Value (ROI) & Forex",
                actionLabel = "Edit Cashback",
                onAction = { showCashbackDialog = true }
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Benefits / yr", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.currency(roi.totalBenefits), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Pts ${Formatters.currency(roi.rewardsValue)} • CB ${Formatters.currency(roi.cashbackValue)} • Lounge ${Formatters.currency(roi.loungeValue)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Fee + 18% GST", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (roi.isFeeWaived) "₹0 (Waived/LTF)" else Formatters.currency(roi.effectiveFeeWithGst),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Net Value: ${Formatters.currency(roi.netAnnualValue)} • ${roi.recommendation.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (roi.netAnnualValue >= 0.0 || roi.isFeeWaived) EmeraldPrimary else UtilizationAmber
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Forex Markup: %.2f%% (+18%% GST = %.2f%% effective)".format(
                        card.forexMarkupPercent,
                        card.forexMarkupPercent * 1.18
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (card.hasSpendCap) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Monthly Spending Cap: ${Formatters.currency(card.effectiveCurrentMonthSpend)} / ${Formatters.currency(card.monthlySpendCap)} (${card.spendCapPercent.toInt()}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = when {
                            card.isSpendCapExceeded -> MaterialTheme.colorScheme.error
                            card.isSpendCapWarning -> UtilizationAmber
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { card.spendCapRatio },
                        modifier = Modifier.fillMaxWidth().height(7.dp),
                        color = when {
                            card.isSpendCapExceeded -> MaterialTheme.colorScheme.error
                            card.isSpendCapWarning -> UtilizationAmber
                            else -> EmeraldPrimary
                        }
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
                            onRevertUnpaidOne = { viewModel.revertEmiUnpaid(emi) },
                            onResetAllUnpaid = { emiToResetUnpaid = emi },
                            onOpenSchedule = { emiForScheduleId = emi.id },
                            onEdit = { emiToEdit = emi },
                            onDelete = { viewModel.deleteEmi(emi.id) }
                        )
                        if (index < state.emis.lastIndex) {
                            Spacer(modifier = Modifier.height(10.dp))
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

    if (showAddEmiDialog || emiToEdit != null) {
        AddEditEmiDialog(
            existing = emiToEdit,
            cardId = state.card?.id ?: 0L,
            onDismiss = {
                showAddEmiDialog = false
                emiToEdit = null
            },
            onSave = { emi ->
                viewModel.saveEmi(emi)
                showAddEmiDialog = false
                emiToEdit = null
            }
        )
    }

    emiToResetUnpaid?.let { emi ->
        AlertDialog(
            onDismissRequest = { emiToResetUnpaid = null },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = UtilizationAmber) },
            title = { Text("Mark EMI Completely Unpaid?") },
            text = {
                Text("Reset \"${emi.name}\" back to 0/${emi.effectiveTotalMonths} EMIs paid and clear all logged payment history for this EMI?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetEmiCompletelyUnpaid(emi)
                        emiToResetUnpaid = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UtilizationAmber)
                ) { Text("Mark All Unpaid") }
            },
            dismissButton = {
                TextButton(onClick = { emiToResetUnpaid = null }) { Text("Cancel") }
            }
        )
    }

    emiForScheduleId?.let { id ->
        val liveEmi = state.emis.firstOrNull { it.id == id }
        if (liveEmi != null) {
            com.cardnest.vault.ui.components.InstallmentScheduleDialog(
                title = liveEmi.name,
                totalMonths = liveEmi.effectiveTotalMonths,
                monthlyEmi = liveEmi.monthlyAmount,
                principalAmount = liveEmi.principalAmount,
                annualInterestRatePercent = liveEmi.interestRatePercent,
                firstEmiDate = liveEmi.firstEmiDate,
                dueDay = liveEmi.dueDay,
                paidInstallmentsCsv = liveEmi.paidInstallmentsCsv,
                fallbackPaidCount = liveEmi.effectivePaidMonths,
                initialForeclosurePercent = liveEmi.foreclosureChargePercent,
                onToggleInstallment = { num -> viewModel.toggleEmiInstallment(liveEmi, num) },
                onDismiss = { emiForScheduleId = null }
            )
        } else {
            emiForScheduleId = null
        }
    }

    if (showCashbackDialog && state.card != null) {
        var cbText by remember { mutableStateOf(state.card!!.annualCashbackEarned.toLong().toString()) }
        AlertDialog(
            onDismissRequest = { showCashbackDialog = false },
            title = { Text("Annual Cashback & Savings") },
            text = {
                OutlinedTextField(
                    value = cbText,
                    onValueChange = { cbText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Total Cashback / Statement Credits (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateAnnualCashback(cbText.toDoubleOrNull() ?: 0.0)
                        showCashbackDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCashbackDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showMarkBillUnpaidDialog && state.card != null) {
        MarkBillUnpaidDialog(
            card = state.card!!,
            onDismiss = { showMarkBillUnpaidDialog = false },
            onConfirm = { dueDate, billedAmount ->
                viewModel.markBillCompletelyUnpaid(dueDate, billedAmount)
                showMarkBillUnpaidDialog = false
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
    onRevertUnpaidOne: () -> Unit,
    onResetAllUnpaid: () -> Unit,
    onOpenSchedule: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(emi.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        text = "${Formatters.currency(emi.monthlyAmount)}/mo • ${emi.effectivePaidMonths}/${emi.effectiveTotalMonths} paid (${emi.remainingMonths} left)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.currency(emi.totalRemainingPayable),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (emi.firstEmiDate != null || emi.endDate != null || emi.principalAmount > 0.0 || emi.interestRatePercent > 0.0 || emi.processingFee > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        emi.firstEmiDate?.let { append("1st EMI: ${Formatters.fullDate(it)}") }
                        emi.endDate?.let {
                            if (isNotEmpty()) append(" • ")
                            append("Ends: ${Formatters.shortDate(it)}")
                        }
                        if (emi.principalAmount > 0.0) {
                            if (isNotEmpty()) append("\n")
                            append("Principal: ${Formatters.currency(emi.principalAmount)}")
                        }
                        if (emi.interestRatePercent > 0.0) {
                            if (isNotEmpty()) append(" • ")
                            append("%.2f%% p.a.".format(emi.interestRatePercent))
                        } else if (emi.principalAmount > 0.0) {
                            append(" • No-Cost")
                        }
                        if (emi.processingFee > 0.0) {
                            if (isNotEmpty()) append(" • ")
                            append("Fee: ${Formatters.currency(emi.processingFee)}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { emi.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Next Due: ${Formatters.fullDate(emi.nextDueDate)} • Total Payable: ${Formatters.currency(emi.totalPayable)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (emi.notes.isNotBlank()) {
                Text(emi.notes, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onOpenSchedule,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text("Schedule & Foreclosure (+ GST)", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!emi.isCompleted && !emi.isPaidForCurrentMonth) {
                        FilledTonalButton(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) { Text("Paid", style = MaterialTheme.typography.labelLarge) }
                    } else if (emi.isPaidForCurrentMonth) {
                        Text(
                            text = "Paid",
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                    if (emi.hasAnyPaid) {
                        TextButton(
                            onClick = onRevertUnpaidOne,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) { Text("-1", style = MaterialTheme.typography.labelLarge) }
                        TextButton(
                            onClick = onResetAllUnpaid,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) { Text("All Unpaid", style = MaterialTheme.typography.labelLarge, color = UtilizationAmber) }
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit EMI", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Remove EMI", modifier = Modifier.size(18.dp))
                    }
                }
            }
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
private fun AddEditEmiDialog(
    existing: EmiReminder?,
    cardId: Long,
    onDismiss: () -> Unit,
    onSave: (EmiReminder) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var monthlyAmount by remember { mutableStateOf(existing?.monthlyAmount?.toLong()?.toString().orEmpty()) }
    var principalAmount by remember { mutableStateOf(existing?.principalAmount?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()) }
    var interestRate by remember { mutableStateOf(existing?.interestRatePercent?.takeIf { it > 0.0 }?.toString().orEmpty()) }
    var processingFee by remember { mutableStateOf(existing?.processingFee?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()) }
    var firstEmiDate by remember {
        mutableStateOf(
            existing?.firstEmiDate
                ?: LocalDate.now().withDayOfMonth(5.coerceAtMost(LocalDate.now().lengthOfMonth()))
        )
    }
    var overrideTenureText by remember { mutableStateOf(existing?.effectiveTotalMonths?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    val emiVal = monthlyAmount.toDoubleOrNull() ?: 0.0
    val pVal = principalAmount.toDoubleOrNull() ?: 0.0
    val rateVal = interestRate.toDoubleOrNull() ?: 0.0
    val feeVal = processingFee.toDoubleOrNull() ?: 0.0
    val overrideTot = overrideTenureText.toIntOrNull()?.takeIf { it > 0 }

    val autoPlan = remember(firstEmiDate, pVal, emiVal, rateVal, feeVal, overrideTot) {
        if (emiVal > 0.0) {
            com.cardnest.vault.domain.model.FinanceCalculators.autoCalculateLoanPlan(
                firstEmiDate = firstEmiDate,
                principalAmount = pVal,
                monthlyEmi = emiVal,
                annualInterestRatePercent = rateVal,
                processingFee = feeVal,
                overrideTotalMonths = overrideTot
            )
        } else null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Card EMI" else "Edit Card EMI") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("EMI Name *") },
                    placeholder = { Text("e.g. Laptop No-Cost EMI / Phone") },
                    supportingText = { Text("Item or purchase converted to EMI") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principalAmount,
                        onValueChange = { principalAmount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Total Amount") },
                        placeholder = { Text("e.g. 60000") },
                        supportingText = { Text("Purchase price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthlyAmount,
                        onValueChange = { monthlyAmount = it.filter { c -> c.isDigit() || c == '.' }; errorMsg = null },
                        label = { Text("Monthly EMI *") },
                        placeholder = { Text("e.g. 10000") },
                        supportingText = { Text("Per month (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = {
                        android.app.DatePickerDialog(
                            context,
                            { _, year, month, dayOfMonth ->
                                firstEmiDate = LocalDate.of(year, month + 1, dayOfMonth)
                            },
                            firstEmiDate.year,
                            firstEmiDate.monthValue - 1,
                            firstEmiDate.dayOfMonth
                        ).show()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("1st EMI Statement Date: ${Formatters.fullDate(firstEmiDate)}")
                }
                Text(
                    "Paid EMIs, remaining EMIs & last EMI date calculate automatically from this start date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = interestRate,
                        onValueChange = { interestRate = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Rate % p.a.") },
                        placeholder = { Text("0 = No-Cost") },
                        supportingText = { Text("Annual interest %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = processingFee,
                        onValueChange = { processingFee = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Proc. Fee") },
                        placeholder = { Text("e.g. 199") },
                        supportingText = { Text("One-time fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = overrideTenureText,
                    onValueChange = { overrideTenureText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Total Tenure in Months (auto if blank)") },
                    placeholder = { Text(autoPlan?.totalMonths?.toString() ?: "e.g. 6") },
                    supportingText = { Text("Leave blank to auto-calculate from amount & EMI") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (autoPlan != null) {
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Auto-Calculated EMI Summary", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                            Text("Tenure: ${autoPlan.totalMonths} mo • Paid: ${autoPlan.paidMonths} • Left: ${autoPlan.remainingMonths}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Next Due: ${Formatters.fullDate(autoPlan.nextDueDate)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Last EMI Date: ${Formatters.fullDate(autoPlan.lastEmiDate)}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Total Payable: ${Formatters.currency(autoPlan.totalPayable)} (Interest: ${Formatters.currency(autoPlan.totalInterestCost)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Order Ref (optional)") },
                    placeholder = { Text("e.g. Amazon Order #408-...") },
                    supportingText = { Text("Optional receipt or bank reference") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank() || emiVal <= 0.0 || autoPlan == null) {
                        errorMsg = "Enter EMI name and monthly EMI amount."
                        return@Button
                    }
                    onSave(
                        EmiReminder(
                            id = existing?.id ?: 0L,
                            cardId = cardId,
                            name = name.trim(),
                            monthlyAmount = emiVal,
                            principalAmount = pVal,
                            interestRatePercent = rateVal,
                            processingFee = feeVal,
                            firstEmiDate = firstEmiDate,
                            dueDay = firstEmiDate.dayOfMonth,
                            totalMonths = autoPlan.totalMonths,
                            paidMonths = existing?.paidMonths ?: autoPlan.paidMonths,
                            remainingMonths = (autoPlan.totalMonths - (existing?.paidMonths ?: autoPlan.paidMonths)).coerceAtLeast(0),
                            lastPaidYearMonth = existing?.lastPaidYearMonth,
                            foreclosureChargePercent = existing?.foreclosureChargePercent ?: 3.0,
                            paidInstallmentsCsv = existing?.paidInstallmentsCsv.orEmpty(),
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text(if (existing == null) "Add EMI" else "Update") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MarkBillUnpaidDialog(
    card: CreditCard,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, Double) -> Unit
) {
    var dueDateText by remember {
        mutableStateOf(
            (card.previousDueDate ?: card.nextDueDate).format(DateTimeFormatter.ISO_LOCAL_DATE)
        )
    }
    var billedText by remember {
        mutableStateOf(
            (card.previousBilledBalance ?: card.billedBalance).toLong().toString()
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = UtilizationAmber) },
        title = { Text("Reset Bill Completely Unpaid?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Clears logged bill payment history for ${card.nickname} and restores the bill as unpaid.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = dueDateText,
                    onValueChange = { dueDateText = it; errorMsg = null },
                    label = { Text("Unpaid Due Date (YYYY-MM-DD)") },
                    placeholder = { Text("e.g. 2027-01-15") },
                    supportingText = { Text("Enter the bill due date to mark unpaid") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = billedText,
                    onValueChange = { billedText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Unpaid Billed Amount (₹)") },
                    placeholder = { Text("e.g. 12500") },
                    supportingText = { Text("Statement balance amount still unpaid") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                errorMsg?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedDate = runCatching {
                        LocalDate.parse(dueDateText.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
                    }.getOrElse {
                        errorMsg = "Enter date as YYYY-MM-DD"
                        return@Button
                    }
                    onConfirm(parsedDate, billedText.toDoubleOrNull() ?: 0.0)
                },
                colors = ButtonDefaults.buttonColors(containerColor = UtilizationAmber)
            ) { Text("Mark Unpaid") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
