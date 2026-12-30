package com.cardnest.vault.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.BankGroupSummary
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.ui.components.CreditCardPreview
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.components.UtilizationBar
import com.cardnest.vault.ui.theme.CyanAccent
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber
import com.cardnest.vault.ui.theme.UtilizationRed

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onAddCardClick: () -> Unit,
    onScanCardClick: () -> Unit,
    onManageBanksClick: () -> Unit,
    onManageLoansClick: () -> Unit,
    onOpenSubscriptionsClick: () -> Unit,
    onOpenCashflowClick: () -> Unit,
    onCardClick: (Long) -> Unit,
    onSettingsClick: () -> Unit,
    onLockNowClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = com.cardnest.vault.ui.i18n.LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    var emiToResetAll by remember { mutableStateOf<EmiReminder?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeSnackbarEvent.Message -> snackbarHostState.showSnackbar(event.text)
                is HomeSnackbarEvent.BillMarkedPaid -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.revertBillToUnpaid(event.cardId)
                    }
                }
                is HomeSnackbarEvent.EmiMarkedPaid -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Long
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.revertEmiUnpaid(event.emiId)
                    }
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.cards.size} card(s) • ${state.ltfCount} LTF • ${state.activeLoans.size} loan(s)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onLockNowClick) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = strings.lockNow
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = strings.settings
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCardClick,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(strings.addCard) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (!state.isLoading && state.cards.isEmpty() && state.activeLoans.isEmpty()) {
            EmptyVaultState(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                onAddManual = onAddCardClick,
                onScanOffline = onScanCardClick,
                onManageBanks = onManageBanksClick,
                onManageLoans = onManageLoansClick
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Total Credit Utilization Summary
                item {
                    TotalUtilizationCard(state = state)
                }

                // 2. Simple 2x2 Quick Tools Grid (decluttered navigation!)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onManageLoansClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Loans (${state.activeLoans.size})", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenSubscriptionsClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.subscriptions, maxLines = 1)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onManageBanksClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Banks", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenCashflowClick,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ROI & Forex", maxLines = 1)
                            }
                        }
                    }
                }

                // 3. Smart Advisor: Best Card Today
                state.bestCardToday?.let { best ->
                    item {
                        BestCardTodayCard(
                            card = best,
                            onClick = { onCardClick(best.id) }
                        )
                    }
                }

                // 4. Expiring Soon Alert Banner
                if (state.expiringSoonCount > 0) {
                    item {
                        Surface(
                            color = UtilizationAmber.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = UtilizationAmber
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "${state.expiringSoonCount} card(s) expiring within 60 days.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // 5. Upcoming Due Bills Widget (with Paid + Undo/Unpaid!)
                if (state.upcomingBills.isNotEmpty()) {
                    item {
                        UpcomingBillsCard(
                            bills = state.upcomingBills,
                            onCardClick = onCardClick,
                            onMarkPaid = viewModel::markBillPaid,
                            onRevertUnpaid = { card -> viewModel.revertBillToUnpaid(card.id) }
                        )
                    }
                }

                // 6. Upcoming Card EMIs Widget right on the Dashboard!
                if (state.dashboardEmis.isNotEmpty()) {
                    item {
                        UpcomingCardEmisWidget(
                            emis = state.dashboardEmis,
                            totalMonthlyEmi = state.totalMonthlyEmi,
                            onCardClick = onCardClick,
                            onMarkPaid = { item -> viewModel.markEmiPaid(item.emi) },
                            onRevertUnpaid = { item -> viewModel.revertEmiUnpaid(item.emi.id) },
                            onResetAllUnpaid = { item -> emiToResetAll = item.emi }
                        )
                    }
                }

                // 7. Search, LTF/Fee Filters & View Toggle (Stacked vs By Bank)
                if (state.cards.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = state.searchQuery,
                                onValueChange = viewModel::updateSearchQuery,
                                placeholder = { Text("Search bank, variant, nickname or last 4...") },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (state.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CardFilter.entries.forEach { filter ->
                                    FilterChip(
                                        selected = state.activeFilter == filter,
                                        onClick = { viewModel.setFilter(filter) },
                                        label = { Text(filter.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Your Cards (${state.filteredCards.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                SingleChoiceSegmentedButtonRow {
                                    DashboardViewMode.entries.forEachIndexed { idx, mode ->
                                        SegmentedButton(
                                            shape = SegmentedButtonDefaults.itemShape(
                                                index = idx,
                                                count = DashboardViewMode.entries.size
                                            ),
                                            onClick = { viewModel.setViewMode(mode) },
                                            selected = state.viewMode == mode
                                        ) {
                                            Text(mode.label, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 8. Stacked Card Previews OR Bank → Variant Categories
                    if (state.filteredCards.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No cards match your current search or filter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(20.dp)
                                )
                            }
                        }
                    } else if (state.viewMode == DashboardViewMode.STACKED) {
                        itemsIndexed(
                            items = state.filteredCards,
                            key = { _, card -> card.id }
                        ) { index, card ->
                            val topOffset = if (index == 0) 0.dp else (-10).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = topOffset)
                                    .zIndex(index.toFloat())
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CreditCardPreview(
                                        bankName = card.displayCategory,
                                        nickname = card.nickname,
                                        cardholderName = card.cardholderName,
                                        displayNumber = card.maskedNumber,
                                        expiryText = card.formattedExpiry,
                                        network = card.network,
                                        colorPreset = card.colorPreset,
                                        badgeLabel = "${card.feeBadgeLabel} • ${Formatters.dueStatusText(card.daysUntilDue)}",
                                        onClick = { onCardClick(card.id) }
                                    )
                                    MiniCardUtilizationFooter(
                                        card = card,
                                        onClick = { onCardClick(card.id) }
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = state.bankGroups,
                            key = { it.bankName }
                        ) { group ->
                            BankGroupCategoryCard(
                                group = group,
                                onCardClick = onCardClick
                            )
                        }
                    }
                }
            }
        }
    }

    emiToResetAll?.let { emi ->
        AlertDialog(
            onDismissRequest = { emiToResetAll = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = null,
                    tint = UtilizationAmber
                )
            },
            title = { Text("Mark EMI Completely Unpaid?") },
            text = {
                Text(
                    "Reset \"${emi.name}\" back to 0/${emi.effectiveTotalMonths} EMIs paid and clear all logged payment history for this EMI?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetEmiCompletelyUnpaid(emi)
                        emiToResetAll = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UtilizationAmber)
                ) {
                    Text("Mark All Unpaid")
                }
            },
            dismissButton = {
                TextButton(onClick = { emiToResetAll = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LoansOverviewCard(
    state: HomeUiState,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Loans & Card Loans",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.activeLoans.isEmpty()) {
                    Text(
                        text = "Tap to track loan on card, personal, home or auto loans",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val nextLoan = state.nextLoanDue
                    Text(
                        text = "${state.activeLoans.size} active • ${Formatters.currency(state.totalMonthlyLoanEmi)}/mo • Left ${Formatters.currency(state.totalLoanOutstanding)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (nextLoan != null) {
                        Text(
                            text = "Next: ${nextLoan.name} (${Formatters.dueStatusText(nextLoan.daysUntilDue)})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingCardEmisWidget(
    emis: List<DashboardEmiItem>,
    totalMonthlyEmi: Double,
    onCardClick: (Long) -> Unit,
    onMarkPaid: (DashboardEmiItem) -> Unit,
    onRevertUnpaid: (DashboardEmiItem) -> Unit,
    onResetAllUnpaid: (DashboardEmiItem) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Card EMIs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "${Formatters.currency(totalMonthlyEmi)}/mo",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            emis.forEachIndexed { index, item ->
                val isUrgent = !item.emi.isPaidForCurrentMonth && item.daysUntilDue <= 3L
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCardClick(item.parentCard.id) }
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${item.emi.name} • ${Formatters.currency(item.emi.monthlyAmount)}/mo",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.parentCard.nickname} (••${item.parentCard.lastFour}) • ${item.emi.effectivePaidMonths}/${item.emi.effectiveTotalMonths} paid • Left ${Formatters.currency(item.totalRemainingPayable)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.emi.firstEmiDate != null) {
                        val endText = item.emi.endDate?.let { " • Ends ${Formatters.shortDate(it)}" }.orEmpty()
                        Text(
                            text = "1st EMI: ${Formatters.shortDate(item.emi.firstEmiDate)}$endText",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = if (item.emi.isPaidForCurrentMonth) {
                            "Paid for this month • Next: ${Formatters.shortDate(item.emi.nextDueDate)}"
                        } else {
                            "${Formatters.dueStatusText(item.daysUntilDue)} (${Formatters.shortDate(item.emi.nextDueDate)})"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = when {
                            item.emi.isPaidForCurrentMonth -> EmeraldPrimary
                            isUrgent -> UtilizationAmber
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (isUrgent || item.emi.isPaidForCurrentMonth) FontWeight.Medium else FontWeight.Normal
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.emi.hasAnyPaid) {
                            TextButton(
                                onClick = { onRevertUnpaid(item) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("-1")
                            }
                            TextButton(
                                onClick = { onResetAllUnpaid(item) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                colors = ButtonDefaults.textButtonColors(contentColor = UtilizationAmber)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("All Unpaid")
                            }
                        }
                        if (!item.emi.isCompleted && !item.emi.isPaidForCurrentMonth) {
                            Spacer(modifier = Modifier.width(4.dp))
                            FilledTonalButton(
                                onClick = { onMarkPaid(item) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Paid", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
                if (index < emis.lastIndex) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalUtilizationCard(state: HomeUiState) {
    val summary = state.utilizationSummary
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Credit Utilization",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.activeEmiCount > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${state.activeEmiCount} EMI • ${Formatters.currency(state.totalMonthlyEmi)}/mo",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            UtilizationBar(percent = summary.utilizationPercent, level = summary.level, height = 12.dp)
            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatColumn(label = "Outstanding", value = Formatters.currency(summary.totalUsed))
                StatColumn(label = "Available", value = Formatters.currency(summary.availableCredit))
                StatColumn(label = "Total Limit", value = Formatters.currency(summary.totalLimit))
            }

            if (summary.amountToReachHealthyUtilization > 0.0) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = UtilizationAmber.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "CIBIL Tip: Pay ${Formatters.currency(summary.amountToReachHealthyUtilization)} before statement date to drop below 30% utilization.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BestCardTodayCard(
    card: CreditCard,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            EmeraldPrimary.copy(alpha = 0.16f),
                            CyanAccent.copy(alpha = 0.12f)
                        )
                    )
                )
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(EmeraldPrimary.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Best Card to Spend Today",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${card.nickname} (${card.bankName} ••${card.lastFour})",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "~${card.interestFreeDaysToday} interest-free days • Stmt day ${card.statementDay} + ${card.graceDaysAfterStatement}d",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BankGroupCategoryCard(
    group: BankGroupSummary,
    onCardClick: (Long) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(group.colorPreset.startColorArgb),
                                    Color(group.colorPreset.endColorArgb)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.bankName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${group.cards.size} card(s) • ${group.variants.size} variant(s) • ${group.ltfCount} LTF",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = Formatters.currency(group.totalLimit),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            UtilizationBar(
                percent = group.utilizationPercent,
                level = group.utilizationLevel,
                height = 7.dp,
                showHeader = false
            )
            Spacer(modifier = Modifier.height(12.dp))

            group.variants.forEach { (variantName, variantCards) ->
                Text(
                    text = "Variant: $variantName",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                variantCards.forEach { card ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onCardClick(card.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${card.nickname} ••${card.lastFour}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Stmt day ${card.statementDay} (+${card.graceDaysAfterStatement}d) • ${Formatters.dueStatusText(card.daysUntilDue)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (card.isLifetimeFree) {
                                    EmeraldPrimary.copy(alpha = 0.16f)
                                } else {
                                    UtilizationAmber.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (card.isLifetimeFree) "LTF" else "Fee",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (card.isLifetimeFree) EmeraldPrimary else UtilizationAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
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
private fun UpcomingBillsCard(
    bills: List<CreditCard>,
    onCardClick: (Long) -> Unit,
    onMarkPaid: (CreditCard) -> Unit,
    onRevertUnpaid: (CreditCard) -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Upcoming Bill Due Dates",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            bills.forEachIndexed { index, card ->
                val isUrgent = card.daysUntilDue <= 2L
                val statusColor = when {
                    card.daysUntilDue < 0L -> UtilizationRed
                    card.daysUntilDue <= 5L -> UtilizationAmber
                    else -> MaterialTheme.colorScheme.primary
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onCardClick(card.id) }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(card.colorPreset.endColorArgb))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${card.nickname} ••${card.lastFour}",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${Formatters.dueStatusText(card.daysUntilDue)} (${Formatters.shortDate(card.nextDueDate)}) • Stmt+${card.graceDaysAfterStatement}d",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUrgent) statusColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (card.canRevertToUnpaid) {
                            TextButton(
                                onClick = { onRevertUnpaid(card) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                                    contentDescription = "Step back unpaid",
                                    tint = UtilizationAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text("Unpaid", color = UtilizationAmber, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        FilledTonalButton(
                            onClick = { onMarkPaid(card) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paid", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (index < bills.lastIndex) {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniCardUtilizationFooter(
    card: CreditCard,
    onClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${Formatters.currency(card.totalOutstanding)} / ${Formatters.currency(card.creditLimit)} • ~${card.interestFreeDaysToday}d free",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                UtilizationBar(
                    percent = card.utilizationPercent,
                    level = card.utilizationLevel,
                    height = 6.dp,
                    showHeader = false
                )
                if (card.hasSpendCap && (card.isSpendCapWarning || card.isSpendCapExceeded)) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (card.isSpendCapExceeded) {
                            "⚠ Spend cap exceeded (${card.spendCapPercent.toInt()}%)"
                        } else {
                            "⚠ Spend cap ${card.spendCapPercent.toInt()}% used"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (card.isSpendCapExceeded) UtilizationRed else UtilizationAmber
                    )
                }
            }
            Text(
                text = Formatters.percent(card.utilizationPercent),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun EmptyVaultState(
    modifier: Modifier = Modifier,
    onAddManual: () -> Unit,
    onScanOffline: () -> Unit,
    onManageBanks: () -> Unit,
    onManageLoans: () -> Unit
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.CreditCard,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "Your vault is empty",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Add credit cards, track EMIs & loans, or pick from pre-saved banks & variants. Everything stays AES-256 encrypted locally.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddManual,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add Card Manually")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onScanOffline,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Scan Card Offline")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onManageBanks,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.AccountBalance, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Saved Banks & Variants")
        }
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onManageLoans,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Manage Loans & Card Loans")
        }
    }
}
