package com.cardnest.vault.ui.screens.banks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.BankProfile
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.ui.components.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BanksScreen(
    viewModel: BanksViewModel,
    onBack: () -> Unit
) {
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var expandedBankId by remember { mutableStateOf<Long?>(null) }
    var bankToEdit by remember { mutableStateOf<BankProfile?>(null) }
    var showAddBankDialog by remember { mutableStateOf(false) }
    var bankForNewVariant by remember { mutableStateOf<BankProfile?>(null) }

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
                        Text("Banks & Card Variants", fontWeight = FontWeight.Bold)
                        Text(
                            text = "${banks.size} saved bank(s) • Grace days & variants",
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
                onClick = { showAddBankDialog = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Bank") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Save your banks, each bank's default grace days after statement date, and its card variants. These auto-populate when adding a new card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            items(banks, key = { it.id }) { bank ->
                val isExpanded = expandedBankId == bank.id
                BankCategoryEditorCard(
                    bank = bank,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedBankId = if (isExpanded) null else bank.id
                    },
                    onEditBank = { bankToEdit = bank },
                    onDeleteBank = { viewModel.deleteBank(bank) },
                    onAddVariant = { bankForNewVariant = bank },
                    onDeleteVariant = viewModel::deleteVariant
                )
            }
        }
    }

    if (showAddBankDialog || bankToEdit != null) {
        AddEditBankDialog(
            existing = bankToEdit,
            onDismiss = {
                showAddBankDialog = false
                bankToEdit = null
            },
            onSave = { name, graceDays, preset, care ->
                viewModel.saveBank(
                    id = bankToEdit?.id ?: 0L,
                    name = name,
                    graceDays = graceDays,
                    colorPreset = preset,
                    customerCare = care
                )
                showAddBankDialog = false
                bankToEdit = null
            }
        )
    }

    bankForNewVariant?.let { targetBank ->
        AddVariantDialog(
            bankName = targetBank.name,
            onDismiss = { bankForNewVariant = null },
            onSave = { name, network, isLtf, fee, waiver ->
                viewModel.addVariant(
                    bankId = targetBank.id,
                    variantName = name,
                    network = network,
                    isLifetimeFree = isLtf,
                    annualFee = fee,
                    waiverTarget = waiver
                )
                bankForNewVariant = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BankCategoryEditorCard(
    bank: BankProfile,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onEditBank: () -> Unit,
    onDeleteBank: () -> Unit,
    onAddVariant: () -> Unit,
    onDeleteVariant: (com.cardnest.vault.domain.model.BankCardVariant) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpand() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(bank.colorPreset.startColorArgb),
                                    Color(bank.colorPreset.endColorArgb)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalance,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = bank.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${bank.defaultGraceDays} days after statement • ${bank.variants.size} variant(s)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (isExpanded) "Collapse" else "Expand"
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    if (bank.customerCareNumber.isNotBlank()) {
                        Text(
                            text = "Customer Care: ${bank.customerCareNumber}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    Text(
                        text = "Card Variants",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    if (bank.variants.isEmpty()) {
                        Text(
                            text = "No variants saved yet. Tap \"+ Variant\" to add one.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            bank.variants.forEach { variant ->
                                val tag = if (variant.defaultIsLifetimeFree) {
                                    "LTF"
                                } else if (variant.defaultAnnualFee > 0) {
                                    Formatters.currency(variant.defaultAnnualFee)
                                } else {
                                    variant.defaultNetwork.displayName
                                }
                                InputChip(
                                    selected = false,
                                    onClick = {},
                                    label = { Text("${variant.variantName} ($tag)") },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove variant",
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { onDeleteVariant(variant) }
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TextButton(onClick = onAddVariant) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Variant")
                        }
                        Row {
                            TextButton(onClick = onEditBank) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(onClick = onDeleteBank) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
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
private fun AddEditBankDialog(
    existing: BankProfile?,
    onDismiss: () -> Unit,
    onSave: (String, Int, CardColorPreset, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var graceDays by remember { mutableStateOf((existing?.defaultGraceDays ?: 20).toString()) }
    var care by remember { mutableStateOf(existing?.customerCareNumber.orEmpty()) }
    var preset by remember { mutableStateOf(existing?.colorPreset ?: CardColorPreset.MIDNIGHT_VAULT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Bank" else "Edit Bank") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Bank Name *") },
                    placeholder = { Text("e.g. Federal Bank, AU Bank") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                OutlinedTextField(
                    value = graceDays,
                    onValueChange = { graceDays = it.filter(Char::isDigit).take(2) },
                    label = { Text("Days After Statement (Due Grace) *") },
                    supportingText = { Text("e.g. 15 (Amex), 18 (ICICI), 20 (HDFC/SBI/Axis)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = care,
                    onValueChange = { care = it },
                    label = { Text("Customer Care Number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )
                Text("Default Card Color", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardColorPreset.entries.forEach { p ->
                        val selected = p == preset
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(p.startColorArgb), Color(p.endColorArgb))
                                    )
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { preset = p },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val days = graceDays.toIntOrNull()?.coerceIn(1, 60) ?: 20
                    if (name.isNotBlank()) onSave(name, days, preset, care)
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddVariantDialog(
    bankName: String,
    onDismiss: () -> Unit,
    onSave: (String, CardNetwork, Boolean, Double, Double) -> Unit
) {
    var variantName by remember { mutableStateOf("") }
    var network by remember { mutableStateOf(CardNetwork.VISA) }
    var isLtf by remember { mutableStateOf(false) }
    var annualFee by remember { mutableStateOf("0") }
    var waiver by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New $bankName Variant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = variantName,
                    onValueChange = { variantName = it },
                    label = { Text("Variant Name *") },
                    placeholder = { Text("e.g. Regalia Gold, Tata Neu") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CardNetwork.entries.forEach { n ->
                        FilterChip(
                            selected = network == n,
                            onClick = { network = n },
                            label = { Text(n.displayName) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Lifetime Free (LTF)", fontWeight = FontWeight.Medium)
                    Switch(checked = isLtf, onCheckedChange = { isLtf = it })
                }
                if (!isLtf) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = annualFee,
                            onValueChange = { annualFee = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Annual Fee") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = waiver,
                            onValueChange = { waiver = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Waiver Target") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (variantName.isNotBlank()) {
                        onSave(
                            variantName,
                            network,
                            isLtf,
                            annualFee.toDoubleOrNull() ?: 0.0,
                            waiver.toDoubleOrNull() ?: 0.0
                        )
                    }
                }
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
