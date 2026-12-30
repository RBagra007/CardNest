package com.cardnest.vault.ui.screens.subscriptions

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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Subscriptions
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.model.SubscriptionCycle
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.i18n.LocalAppStrings
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsScreen(
    viewModel: SubscriptionsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val snackbarHostState = remember { SnackbarHostState() }
    var editingSub by remember { mutableStateOf<Subscription?>(null) }
    var showDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { snackbarHostState.showSnackbar(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(strings.subscriptions, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingSub = null
                    showDialog = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Subscription") }
            )
        }
    ) { padding ->
        val cardsById = state.cards.associateBy { it.id }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Subscriptions, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "${state.activeCount} active recurring subscription(s)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Monthly Avg", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    Formatters.currency(state.totalMonthlyCost),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Annual Cost", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    Formatters.currency(state.totalYearlyCost),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            if (state.subscriptions.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No subscriptions yet. Track Netflix, Spotify, Prime, Cloud Storage, or SaaS auto-debits linked to your cards.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(state.subscriptions, key = { it.id }) { sub ->
                    val linkedCard = sub.linkedCardId?.let { cardsById[it] }
                    val isUrgent = sub.isActive && sub.daysUntilRenewal <= 3L
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        sub.name + if (!sub.isActive) " (Paused)" else "",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "${sub.category} • ${sub.billingCycle.label}" +
                                            if (sub.autoPay) " • Auto-Pay" else " • Manual",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    Formatters.currency(sub.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sub.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (linkedCard != null) {
                                Text(
                                    "Card: ${linkedCard.nickname} (••${linkedCard.lastFour})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                "Renews: ${Formatters.shortDate(sub.nextRenewalDate)} (${Formatters.dueStatusText(sub.daysUntilRenewal)}) • ${Formatters.currency(sub.yearlyEquivalent)}/yr",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUrgent) UtilizationAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isUrgent) FontWeight.SemiBold else FontWeight.Normal
                            )
                            if (sub.notes.isNotBlank()) {
                                Text(sub.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row {
                                    IconButton(onClick = { viewModel.toggleActive(sub) }) {
                                        Icon(
                                            if (sub.isActive) Icons.Rounded.PauseCircle else Icons.Rounded.PlayCircle,
                                            contentDescription = "Pause or resume",
                                            tint = if (sub.isActive) UtilizationAmber else EmeraldPrimary
                                        )
                                    }
                                    IconButton(onClick = {
                                        editingSub = sub
                                        showDialog = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit")
                                    }
                                    IconButton(onClick = { viewModel.deleteSubscription(sub) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                                if (sub.isActive) {
                                    FilledTonalButton(
                                        onClick = { viewModel.markRenewed(sub) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Renewed")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        AddEditSubscriptionDialog(
            initial = editingSub,
            cards = state.cards,
            onDismiss = {
                showDialog = false
                editingSub = null
            },
            onSave = { sub ->
                viewModel.saveSubscription(sub)
                showDialog = false
                editingSub = null
            }
        )
    }
}

@Composable
private fun AddEditSubscriptionDialog(
    initial: Subscription?,
    cards: List<CreditCard>,
    onDismiss: () -> Unit,
    onSave: (Subscription) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var amountText by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toString().orEmpty()) }
    var cycle by remember { mutableStateOf(initial?.billingCycle ?: SubscriptionCycle.MONTHLY) }
    var category by remember { mutableStateOf(initial?.category ?: "Entertainment") }
    var renewalDateText by remember { mutableStateOf((initial?.nextRenewalDate ?: LocalDate.now().plusMonths(1)).toString()) }
    var linkedCardId by remember { mutableStateOf(initial?.linkedCardId) }
    var autoPay by remember { mutableStateOf(initial?.autoPay ?: true) }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Subscription" else "Edit Subscription") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Service Name *") },
                    placeholder = { Text("e.g. Netflix, Spotify, Google One") },
                    supportingText = { Text("Name of the app or recurring service") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Amount (₹) *") },
                    placeholder = { Text("e.g. 649") },
                    supportingText = { Text("Exact charge per billing cycle") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Billing Cycle", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SubscriptionCycle.entries.forEach { c ->
                        FilterChip(
                            selected = cycle == c,
                            onClick = { cycle = c },
                            label = { Text(c.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = renewalDateText,
                    onValueChange = { renewalDateText = it },
                    label = { Text("Next Renewal Date (YYYY-MM-DD)") },
                    placeholder = { Text("e.g. 2027-01-15") },
                    supportingText = { Text("You get reminded 3d, 1d & on renewal day") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Subscription.CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                if (cards.isNotEmpty()) {
                    Text("Linked Card (optional)", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = linkedCardId == null,
                            onClick = { linkedCardId = null },
                            label = { Text("None") }
                        )
                        cards.forEach { card ->
                            FilterChip(
                                selected = linkedCardId == card.id,
                                onClick = { linkedCardId = card.id },
                                label = { Text("${card.nickname} ••${card.lastFour}") }
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto-Pay Enabled", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = autoPay, onCheckedChange = { autoPay = it })
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    val parsedDate = runCatching { LocalDate.parse(renewalDateText.trim()) }
                        .getOrDefault(LocalDate.now().plusMonths(cycle.months))
                    if (name.isNotBlank() && amount > 0.0) {
                        onSave(
                            (initial ?: Subscription(name = name, amount = amount)).copy(
                                name = name.trim(),
                                amount = amount,
                                billingCycle = cycle,
                                category = category,
                                nextRenewalDate = parsedDate,
                                linkedCardId = linkedCardId,
                                autoPay = autoPay,
                                notes = notes.trim()
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
