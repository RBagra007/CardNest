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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
            // Summary card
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

            // Type filter chips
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
                            text = "Track loans on credit cards, personal loans, home loans, auto loans, and more — all encrypted offline.",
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
                        onMarkUnpaid = { viewModel.markUnpaid(loan) },
                        onCalculate = { loanForCalculator = loan },
                        onEdit = { loanToEdit = loan },
                        onDelete = { viewModel.deleteLoan(loan) }
                    )
                }
            }
        }
    }

    loanForCalculator?.let { loan ->
        LoanPrepaymentDialog(
            loan = loan,
            onDismiss = { loanForCalculator = null }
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
    onMarkUnpaid: () -> Unit,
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
                LoanStat("Due", "${Formatters.shortDate(loan.nextDueDate)} (${Formatters.dueStatusText(loan.daysUntilDue)})")
                LoanStat("Left", "${loan.remainingMonths}/${loan.totalMonths} mo")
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
                text = "Balance: ${Formatters.currency(loan.outstandingBalance)} / ${Formatters.currency(loan.principalAmount)} • Est. remaining payable: ${Formatters.currency(loan.totalRemainingPayable)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (loan.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(loan.notes, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!loan.isCompleted && !loan.isPaidForCurrentMonth) {
                        FilledTonalButton(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Mark Paid")
                        }
                    } else if (loan.isPaidForCurrentMonth) {
                        Surface(
                            color = EmeraldPrimary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = "Paid this month",
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        TextButton(onClick = onMarkUnpaid) {
                            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Unpaid")
                        }
                    } else {
                        Text(
                            text = "Completed",
                            color = UtilizationAmber,
                            fontWeight = FontWeight.SemiBold
                        )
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
    var monthlyEmi by remember { mutableStateOf(existing?.monthlyEmi?.toLong()?.toString().orEmpty()) }
    var dueDay by remember { mutableStateOf((existing?.dueDay ?: 5).toString()) }
    var totalMonths by remember { mutableStateOf((existing?.totalMonths ?: 12).toString()) }
    var remainingMonths by remember { mutableStateOf((existing?.remainingMonths ?: 12).toString()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Loan" else "Edit Loan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                    onValueChange = { name = it },
                    label = { Text("Loan Name *") },
                    placeholder = { Text("e.g. HDFC InstaLoan / Personal Loan") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                OutlinedTextField(
                    value = lender,
                    onValueChange = { lender = it },
                    label = { Text("Bank / Lender *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )

                if (loanType == LoanType.CARD_LOAN && cards.isNotEmpty()) {
                    Text("Link Credit Card (optional):", style = MaterialTheme.typography.labelLarge)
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
                        onValueChange = { principal = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Principal *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = interestRate,
                        onValueChange = { interestRate = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Rate % p.a.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyEmi,
                        onValueChange = { monthlyEmi = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Monthly EMI *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = dueDay,
                        onValueChange = { dueDay = it.filter(Char::isDigit).take(2) },
                        label = { Text("Due Day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalMonths,
                        onValueChange = {
                            val v = it.filter(Char::isDigit).take(3)
                            totalMonths = v
                            if (existing == null) remainingMonths = v
                        },
                        label = { Text("Total Mo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = remainingMonths,
                        onValueChange = { remainingMonths = it.filter(Char::isDigit).take(3) },
                        label = { Text("Left Mo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = principal.toDoubleOrNull() ?: 0.0
                    val emi = monthlyEmi.toDoubleOrNull() ?: 0.0
                    val tot = totalMonths.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val rem = remainingMonths.toIntOrNull()?.coerceIn(0, tot) ?: tot
                    if (name.isNotBlank() && lender.isNotBlank() && p > 0.0 && emi > 0.0) {
                        val outstanding = if (existing != null) existing.outstandingBalance else p * (rem.toDouble() / tot.toDouble())
                        onSave(
                            Loan(
                                id = existing?.id ?: 0L,
                                name = name.trim(),
                                lenderName = lender.trim(),
                                loanType = loanType,
                                linkedCardId = if (loanType == LoanType.CARD_LOAN) linkedCardId else null,
                                principalAmount = p,
                                interestRatePercent = interestRate.toDoubleOrNull() ?: 0.0,
                                monthlyEmi = emi,
                                dueDay = dueDay.toIntOrNull()?.coerceIn(1, 31) ?: 5,
                                totalMonths = tot,
                                remainingMonths = rem,
                                outstandingBalance = outstanding,
                                lastPaidYearMonth = existing?.lastPaidYearMonth,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
