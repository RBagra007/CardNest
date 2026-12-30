package com.cardnest.vault.ui.screens.cashflow

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stars
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.ParsedBankSms
import com.cardnest.vault.domain.model.PaymentItemType
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashflowScreen(
    viewModel: CashflowViewModel,
    onBack: () -> Unit,
    onCardClick: (Long) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSmsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Cashflow & Insights", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Outflow calendar • History • Best cards",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showSmsDialog = true }) {
                        Icon(Icons.Rounded.Sms, contentDescription = "Analyze bank SMS offline")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Outflow") },
                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History") },
                    icon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("Rewards") },
                    icon = { Icon(Icons.Rounded.Stars, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text("ROI/Forex") },
                    icon = { Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            when (selectedTab) {
                0 -> OutflowTab(
                    state = state,
                    onCardClick = onCardClick,
                    onOpenSmsParser = { showSmsDialog = true }
                )
                1 -> HistoryTab(state = state)
                2 -> RewardsByCategoryTab(state = state, onCardClick = onCardClick)
                3 -> RoiAndForexTab(cards = state.cards, onCardClick = onCardClick)
            }
        }
    }

    if (showSmsDialog) {
        OfflineSmsParserDialog(
            cards = state.cards,
            onParse = viewModel::parseSms,
            onApply = { parsed, card ->
                viewModel.applyParsedSmsToCard(parsed, card)
                showSmsDialog = false
            },
            onDismiss = { showSmsDialog = false }
        )
    }
}

@Composable
private fun OutflowTab(
    state: CashflowUiState,
    onCardClick: (Long) -> Unit,
    onOpenSmsParser: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Next 7 Days", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.currency(state.dueNext7DaysTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = UtilizationAmber)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Next 30 Days Outflow", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(Formatters.currency(state.dueNext30DaysTotal), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onOpenSmsParser,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Paste Bank SMS (Offline • Zero SMS Permission)")
            }
        }

        if (state.upcomingOutflows.isEmpty()) {
            item {
                Text(
                    text = "No upcoming bills, EMIs, or loans due right now.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            items(state.upcomingOutflows, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = item.linkedCardId != null) {
                            item.linkedCardId?.let(onCardClick)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = when (item.type) {
                                PaymentItemType.BILL -> MaterialTheme.colorScheme.primaryContainer
                                PaymentItemType.EMI -> MaterialTheme.colorScheme.secondaryContainer
                                PaymentItemType.LOAN -> UtilizationAmber.copy(alpha = 0.2f)
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = Formatters.shortDate(item.dueDate),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${item.subtitle} • ${Formatters.dueStatusText(item.daysUntilDue)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.currency(item.amount),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryTab(state: CashflowUiState) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (state.paymentHistory.isEmpty()) {
            item {
                Text(
                    text = "No payments logged yet. Mark any card bill, EMI, or loan paid to build your local history.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp)
                )
            }
        } else {
            items(state.paymentHistory, key = { it.id }) { record ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (record.wasOnTime) EmeraldPrimary else UtilizationAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(record.title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                text = "${record.itemType.label} • ${record.subtitle} • Paid ${Formatters.fullDate(record.paidDate)}" +
                                    if (record.wasOnTime) " (On time)" else " (Late)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = Formatters.currency(record.amount),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardsByCategoryTab(
    state: CashflowUiState,
    onCardClick: (Long) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Total Estimated Reward Value", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = Formatters.currency(state.totalRewardValueInr),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                    }
                    Icon(Icons.Rounded.Stars, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(32.dp))
                }
            }
        }

        if (state.cardsByCategory.isEmpty()) {
            item {
                Text(
                    text = "Add cards with a Best Spend Category and reward points to see recommendations here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            state.cardsByCategory.forEach { (category, cards) ->
                item {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(cards, key = { "cat_${category}_${it.id}" }) { card ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onCardClick(card.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${card.nickname} (${card.bankName} ••${card.lastFour})", fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${card.rewardPoints} pts (~${Formatters.currency(card.rewardValueInr)})" +
                                        (card.rewardExpiryDate?.let { " • Exp ${Formatters.shortDate(it)}" } ?: ""),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("~${card.interestFreeDaysToday}d", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineSmsParserDialog(
    cards: List<CreditCard>,
    onParse: (String) -> ParsedBankSms,
    onApply: (ParsedBankSms, CreditCard) -> Unit,
    onDismiss: () -> Unit
) {
    var smsText by remember { mutableStateOf("") }
    var parsed by remember { mutableStateOf<ParsedBankSms?>(null) }
    var selectedCard by remember { mutableStateOf<CreditCard?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Offline Bank SMS Analyzer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Paste any bank bill or spend SMS. Parsed strictly in memory — zero READ_SMS permission required.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = smsText,
                    onValueChange = {
                        smsText = it
                        val result = onParse(it)
                        parsed = result
                        if (result.lastFour != null) {
                            selectedCard = cards.firstOrNull { c -> c.lastFour == result.lastFour }
                        }
                    },
                    label = { Text("Paste SMS text") },
                    minLines = 3
                )
                parsed?.takeIf { it.hasAnyData }?.let { p ->
                    Surface(
                        color = EmeraldPrimary.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Detected:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                            p.lastFour?.let { Text("• Card ending: ••$it", style = MaterialTheme.typography.bodyMedium) }
                            p.amount?.let { Text("• Amount: ${Formatters.currency(it)} (${if (p.isBillStatement) "Billed" else "Spend"})", style = MaterialTheme.typography.bodyMedium) }
                            p.dueDate?.let { Text("• Date: ${Formatters.fullDate(it)}", style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                if (cards.isNotEmpty() && parsed?.amount != null) {
                    Text("Apply to card:", style = MaterialTheme.typography.labelLarge)
                    Column {
                        cards.take(4).forEach { card ->
                            FilterChip(
                                selected = selectedCard?.id == card.id,
                                onClick = { selectedCard = card },
                                label = { Text("${card.nickname} ••${card.lastFour}") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsed?.amount != null && selectedCard != null,
                onClick = {
                    val p = parsed ?: return@Button
                    val c = selectedCard ?: return@Button
                    onApply(p, c)
                }
            ) { Text("Update Card") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun RoiAndForexTab(
    cards: List<CreditCard>,
    onCardClick: (Long) -> Unit
) {
    var forexAmountText by remember { mutableStateOf("50000") }
    val forexAmount = forexAmountText.toDoubleOrNull() ?: 0.0
    val forexQuotes = remember(cards, forexAmount) {
        com.cardnest.vault.domain.model.FinanceCalculators.compareForexCards(cards, forexAmount)
    }
    val roiRankings = remember(cards) {
        cards.map { it.roiSummary }.sortedByDescending { it.netAnnualValue }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        com.cardnest.vault.ui.i18n.LocalAppStrings.current.internationalForexHelper,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = forexAmountText,
                        onValueChange = { forexAmountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("International Spend Amount (₹)") },
                        placeholder = { Text("e.g. 50000") },
                        supportingText = { Text("Enter foreign trip/online spend in ₹ to compare forex + 18% GST") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (forexQuotes.isEmpty()) {
                        Text(
                            "Add active cards to compare forex markup fees.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        forexQuotes.forEachIndexed { idx, q ->
                            val isBest = idx == 0
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isBest) {
                                    EmeraldPrimary.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onCardClick(q.card.id) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            (if (isBest) "★ Best: " else "") + "${q.card.nickname} (••${q.card.lastFour})",
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "Markup %.2f%% + 18%% GST = ${Formatters.currency(q.totalExtraFee)} extra".format(q.markupPercent),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        Formatters.currency(q.totalPayable),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isBest) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                com.cardnest.vault.ui.i18n.LocalAppStrings.current.cardNetValueRoi,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(roiRankings, key = { it.cardId }) { roi ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCardClick(roi.cardId) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(roi.cardName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        Text(
                            Formatters.currency(roi.netAnnualValue),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (roi.netAnnualValue >= 0.0 || roi.isFeeWaived) EmeraldPrimary else UtilizationAmber
                        )
                    }
                    Text(
                        "Benefits ${Formatters.currency(roi.totalBenefits)} − Fee+GST ${Formatters.currency(roi.effectiveFeeWithGst)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        roi.recommendation.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (roi.netAnnualValue >= 0.0 || roi.isFeeWaived) EmeraldPrimary else UtilizationAmber
                    )
                }
            }
        }
    }
}

