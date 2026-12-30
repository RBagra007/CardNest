package com.cardnest.vault.ui.screens.loans

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RestartAlt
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.LoanCalculator
import com.cardnest.vault.domain.model.LoanType
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoansScreen(
    viewModel: LoansViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddDialog by remember { mutableStateOf(false) }
    var loanToEdit by remember { mutableStateOf<Loan?>(null) }
    var loanForCalculator by remember { mutableStateOf<Loan?>(null) }
    var loanToResetUnpaid by remember { mutableStateOf<Loan?>(null) }
    var loanForScheduleId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Loans & Card Loans", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${state.activeLoanCount} active • ${Formatters.currency(state.totalMonthlyEmi)}/mo EMI",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Loan") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        val cardsById = remember(state.cards) { state.cards.associateBy { it.id } }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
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
                        LoanStat("Active Loans", state.activeLoanCount.toString())
                        LoanStat("Monthly EMI", Formatters.currency(state.totalMonthlyEmi))
                        LoanStat("Outstanding", Formatters.currency(state.totalOutstanding))
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.selectedTypeFilter == null,
                        onClick = { viewModel.setTypeFilter(null) },
                        label = { Text("All") }
                    )
                    LoanType.entries.forEach { type ->
                        FilterChip(
                            selected = state.selectedTypeFilter == type,
                            onClick = { viewModel.setTypeFilter(type) },
                            label = { Text(type.displayName) }
                        )
                    }
                }
            }

            if (state.filteredLoans.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("No loans tracked yet", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Track loans on credit cards, personal, home, auto & other loans with 1st EMI date, tenure, fees, and prepayment savings.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.filteredLoans, key = { it.id }) { loan ->
                    LoanItemCard(
                        loan = loan,
                        linkedCard = loan.linkedCardId?.let { cardsById[it] },
                        onMarkPaid = { viewModel.markPaid(loan) },
                        onMarkUnpaidOne = { viewModel.markUnpaid(loan) },
                        onResetAllUnpaid = { loanToResetUnpaid = loan },
                        onOpenSchedule = { loanForScheduleId = loan.id },
                        onCalculate = { loanForCalculator = loan },
                        onEdit = { loanToEdit = loan },
                        onDelete = { viewModel.deleteLoan(loan) }
                    )
                }
            }
        }
    }

    loanForScheduleId?.let { id ->
        val liveLoan = state.loans.firstOrNull { it.id == id }
        if (liveLoan != null) {
            com.cardnest.vault.ui.components.InstallmentScheduleDialog(
                title = liveLoan.name,
                totalMonths = liveLoan.effectiveTotalMonths,
                monthlyEmi = liveLoan.monthlyEmi,
                principalAmount = liveLoan.principalAmount,
                annualInterestRatePercent = liveLoan.interestRatePercent,
                firstEmiDate = liveLoan.firstEmiDate,
                dueDay = liveLoan.dueDay,
                paidInstallmentsCsv = liveLoan.paidInstallmentsCsv,
                fallbackPaidCount = liveLoan.effectivePaidMonths,
                initialForeclosurePercent = liveLoan.foreclosureChargePercent,
                onToggleInstallment = { num -> viewModel.toggleInstallment(liveLoan, num) },
                onDismiss = { loanForScheduleId = null }
            )
        } else {
            loanForScheduleId = null
        }
    }

    loanForCalculator?.let { loan ->
        LoanPrepaymentDialog(
            loan = loan,
            onDismiss = { loanForCalculator = null }
        )
    }

    loanToResetUnpaid?.let { loan ->
        AlertDialog(
            onDismissRequest = { loanToResetUnpaid = null },
            icon = { Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = UtilizationAmber) },
            title = { Text("Mark Completely Unpaid?") },
            text = {
                Text(
                    "Reset \"${loan.name}\" back to 0/${loan.effectiveTotalMonths} EMIs paid, restore full principal (${Formatters.currency(loan.principalAmount)}), and clear its logged payment history?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetCompletelyUnpaid(loan)
                        loanToResetUnpaid = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UtilizationAmber)
                ) { Text("Mark All Unpaid") }
            },
            dismissButton = {
                TextButton(onClick = { loanToResetUnpaid = null }) { Text("Cancel") }
            }
        )
    }

    if (showAddDialog || loanToEdit != null) {
        AddEditLoanDialog(
            existing = loanToEdit,
            cards = state.cards,
            onDismiss = {
                showAddDialog = false
                loanToEdit = null
            },
            onSave = { loan ->
                viewModel.saveLoan(loan)
                showAddDialog = false
                loanToEdit = null
            }
        )
    }
}

@Composable
private fun LoanStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun LoanItemCard(
    loan: Loan,
    linkedCard: CreditCard?,
    onMarkPaid: () -> Unit,
    onMarkUnpaidOne: () -> Unit,
    onResetAllUnpaid: () -> Unit,
    onOpenSchedule: () -> Unit,
    onCalculate: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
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
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(loan.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = buildString {
                            append(loan.lenderName)
                            if (loan.interestRatePercent > 0.0) {
                                append(" • %.2f%% p.a.".format(loan.interestRatePercent))
                            }
                            if (loan.processingFee > 0.0) {
                                append(" • Fee ${Formatters.currency(loan.processingFee)}")
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (linkedCard != null) {
                        Text(
                            text = "Linked Card: ${linkedCard.nickname} ••${linkedCard.lastFour}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = loan.loanType.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LoanStat("EMI / mo", Formatters.currency(loan.monthlyEmi))
                LoanStat("Next Due", "${Formatters.shortDate(loan.nextDueDate)} (${Formatters.dueStatusText(loan.daysUntilDue)})")
                LoanStat("Tenure", "${loan.effectivePaidMonths}/${loan.effectiveTotalMonths} paid")
            }

            if (loan.firstEmiDate != null || loan.endDate != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildString {
                        loan.firstEmiDate?.let { append("1st EMI: ${Formatters.fullDate(it)}") }
                        loan.endDate?.let {
                            if (isNotEmpty()) append(" • ")
                            append("Ends: ${Formatters.fullDate(it)}")
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { loan.progressRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Principal: ${Formatters.currency(loan.principalAmount)} • Balance: ${Formatters.currency(loan.outstandingBalance)} • Left: ${loan.remainingMonths} mo (${Formatters.currency(loan.totalRemainingPayable)})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (loan.totalInterestCost > 0.0 || loan.processingFee > 0.0) {
                Text(
                    text = "Total Cost: ${Formatters.currency(loan.totalPayable)} (Interest: ${Formatters.currency(loan.totalInterestCost)})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (loan.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(loan.notes, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(6.dp))
            TextButton(
                onClick = onOpenSchedule,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text("Schedule & Foreclosure (+ GST)", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!loan.isCompleted && !loan.isPaidForCurrentMonth) {
                        FilledTonalButton(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Paid")
                        }
                    } else if (loan.isPaidForCurrentMonth) {
                        Surface(
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Paid",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Done",
                            color = UtilizationAmber,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (loan.hasAnyPaid) {
                        TextButton(
                            onClick = onMarkUnpaidOne,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("-1", style = MaterialTheme.typography.labelLarge)
                        }
                        TextButton(
                            onClick = onResetAllUnpaid,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(15.dp), tint = UtilizationAmber)
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("All Unpaid", style = MaterialTheme.typography.labelLarge, color = UtilizationAmber)
                        }
                    }
                }
                Row {
                    IconButton(onClick = onCalculate) {
                        Icon(Icons.Rounded.Calculate, contentDescription = "Prepayment calculator", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit loan", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Delete loan",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoanPrepaymentDialog(
    loan: Loan,
    onDismiss: () -> Unit
) {
    var extraAmount by remember { mutableStateOf("25000") }
    val impact = remember(loan, extraAmount) {
        LoanCalculator.calculatePrepayment(
            outstandingBalance = loan.outstandingBalance,
            annualInterestRatePercent = loan.interestRatePercent,
            monthlyEmi = loan.monthlyEmi,
            extraPrepayment = extraAmount.toDoubleOrNull() ?: 0.0
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Prepayment Calculator") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${loan.name} • Balance ${Formatters.currency(loan.outstandingBalance)} @ %.2f%% p.a.".format(loan.interestRatePercent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = extraAmount,
                    onValueChange = { extraAmount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("One-time Extra Payment (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Interest Saved: ${Formatters.currency(impact.interestSaved)}", fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                        Text("Months Saved: ${impact.monthsSaved} mo (${impact.originalMonths} → ${impact.newMonths} mo)", fontWeight = FontWeight.SemiBold)
                        Text("Total Interest Left: ${Formatters.currency(impact.newTotalInterest)}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (impact.schedule.isNotEmpty()) {
                    Text("First ${impact.schedule.take(6).size} Months Amortization:", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                    impact.schedule.take(6).forEach { row ->
                        Text(
                            text = "M${row.monthNumber}: Prin ${Formatters.currency(row.principalPaid)} • Int ${Formatters.currency(row.interestPaid)} • Bal ${Formatters.currency(row.closingBalance)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done") } }
    )
}

@Composable
private fun AddEditLoanDialog(
    existing: Loan?,
    cards: List<CreditCard>,
    onDismiss: () -> Unit,
    onSave: (Loan) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var lender by remember { mutableStateOf(existing?.lenderName.orEmpty()) }
    var loanType by remember { mutableStateOf(existing?.loanType ?: LoanType.CARD_LOAN) }
    var linkedCardId by remember { mutableStateOf(existing?.linkedCardId) }
    var principal by remember { mutableStateOf(existing?.principalAmount?.toLong()?.toString().orEmpty()) }
    var interestRate by remember { mutableStateOf(existing?.interestRatePercent?.takeIf { it > 0.0 }?.toString().orEmpty()) }
    var processingFee by remember { mutableStateOf(existing?.processingFee?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()) }
    var monthlyEmi by remember { mutableStateOf(existing?.monthlyEmi?.toLong()?.toString().orEmpty()) }
    var firstEmiDate by remember {
        mutableStateOf(
            existing?.firstEmiDate
                ?: LocalDate.now().withDayOfMonth(5.coerceAtMost(LocalDate.now().lengthOfMonth()))
        )
    }
    var overrideTenureText by remember { mutableStateOf(existing?.effectiveTotalMonths?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val context = androidx.compose.ui.platform.LocalContext.current

    val pVal = principal.toDoubleOrNull() ?: 0.0
    val emiVal = monthlyEmi.toDoubleOrNull() ?: 0.0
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
        title = { Text(if (existing == null) "Add Loan" else "Edit Loan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Select loan category:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoanType.entries.forEach { t ->
                        FilterChip(
                            selected = loanType == t,
                            onClick = { loanType = t },
                            label = { Text(t.displayName) }
                        )
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Loan Name *") },
                    placeholder = { Text("e.g. Car Loan / HDFC InstaLoan") },
                    supportingText = { Text("Short label to identify this loan") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it; errorMsg = null },
                    label = { Text("Bank / Lender Name *") },
                    placeholder = { Text("e.g. HDFC Bank, SBI, Bajaj Finserv") },
                    supportingText = { Text("Bank or finance company name") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth()
                )

                if (loanType == LoanType.CARD_LOAN && cards.isNotEmpty()) {
                    Text("Link to Credit Card (optional):", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cards.forEach { card ->
                            FilterChip(
                                selected = linkedCardId == card.id,
                                onClick = {
                                    linkedCardId = if (linkedCardId == card.id) null else card.id
                                    if (lender.isBlank()) lender = card.bankName
                                },
                                label = { Text("${card.nickname} ••${card.lastFour}") }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = principal,
                        onValueChange = { principal = it.filter { c -> c.isDigit() || c == '.' }; errorMsg = null },
                        label = { Text("Total Loan Amount *") },
                        placeholder = { Text("e.g. 200000") },
                        supportingText = { Text("Total borrowed (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthlyEmi,
                        onValueChange = { monthlyEmi = it.filter { c -> c.isDigit() || c == '.' }; errorMsg = null },
                        label = { Text("Monthly EMI *") },
                        placeholder = { Text("e.g. 10700") },
                        supportingText = { Text("Fixed debit/mo (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Real Android DatePicker for Starting / 1st EMI Statement Date
                androidx.compose.material3.OutlinedButton(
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
                    Text("1st EMI / Start Date: ${Formatters.fullDate(firstEmiDate)} (Tap to pick)")
                }
                Text(
                    "Pick the date of your very first EMI debit or statement. Paid EMIs, remaining EMIs & last EMI date calculate automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = interestRate,
                        onValueChange = { interestRate = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Interest % p.a.") },
                        placeholder = { Text("e.g. 11.5") },
                        supportingText = { Text("0 if No-Cost") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = processingFee,
                        onValueChange = { processingFee = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Proc. Fee (opt)") },
                        placeholder = { Text("e.g. 999") },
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
                    placeholder = { Text(autoPlan?.totalMonths?.toString() ?: "e.g. 24") },
                    supportingText = { Text("Leave blank to auto-calculate from amount, EMI & rate") },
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
                            Text(
                                "Auto-Calculated Loan Summary",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                            Text("Tenure: ${autoPlan.totalMonths} months", style = MaterialTheme.typography.bodyMedium)
                            Text("Paid till today: ${autoPlan.paidMonths} EMI(s) • Remaining: ${autoPlan.remainingMonths} EMI(s)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Next Due: ${Formatters.fullDate(autoPlan.nextDueDate)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Last EMI Date: ${Formatters.fullDate(autoPlan.lastEmiDate)}", style = MaterialTheme.typography.bodyMedium)
                            Text("Remaining Balance: ${Formatters.currency(autoPlan.estimatedOutstandingBalance)}", style = MaterialTheme.typography.bodyMedium)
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
                    label = { Text("Notes / Loan Account No. (optional)") },
                    placeholder = { Text("e.g. A/c ending 9021, foreclosure 2%") },
                    supportingText = { Text("Keep reference numbers or bank terms here") },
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
                    if (name.isBlank() || lender.isBlank() || pVal <= 0.0 || emiVal <= 0.0 || autoPlan == null) {
                        errorMsg = "Please enter Loan Name, Bank Name, Total Loan Amount, and Monthly EMI."
                        return@Button
                    }
                    onSave(
                        Loan(
                            id = existing?.id ?: 0L,
                            name = name.trim(),
                            lenderName = lender.trim(),
                            loanType = loanType,
                            linkedCardId = if (loanType == LoanType.CARD_LOAN) linkedCardId else null,
                            principalAmount = pVal,
                            interestRatePercent = rateVal,
                            processingFee = feeVal,
                            monthlyEmi = emiVal,
                            firstEmiDate = firstEmiDate,
                            dueDay = firstEmiDate.dayOfMonth,
                            totalMonths = autoPlan.totalMonths,
                            paidMonths = existing?.paidMonths ?: autoPlan.paidMonths,
                            remainingMonths = (autoPlan.totalMonths - (existing?.paidMonths ?: autoPlan.paidMonths)).coerceAtLeast(0),
                            outstandingBalance = if (existing == null) autoPlan.estimatedOutstandingBalance else existing.outstandingBalance,
                            lastPaidYearMonth = existing?.lastPaidYearMonth,
                            foreclosureChargePercent = existing?.foreclosureChargePercent ?: 2.0,
                            paidInstallmentsCsv = existing?.paidInstallmentsCsv.orEmpty(),
                            notes = notes.trim()
                        )
                    )
                }
            ) { Text("Save Loan") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
