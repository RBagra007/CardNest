package com.cardnest.vault.ui.screens.addedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.domain.model.CardColorPreset
import com.cardnest.vault.domain.model.CardNetwork
import com.cardnest.vault.security.SecureScreenEffect
import com.cardnest.vault.ui.components.CreditCardPreview
import com.cardnest.vault.ui.components.Formatters
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardScreen(
    viewModel: AddEditCardViewModel,
    flagSecureGlobal: Boolean,
    onBack: () -> Unit,
    onScanCardClick: () -> Unit,
    onManageBanksClick: () -> Unit
) {
    SecureScreenEffect(enforceAlways = true, globalPreferenceEnabled = flagSecureGlobal)

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val savedBanks by viewModel.savedBanks.collectAsStateWithLifecycle()
    var showCardNumber by remember { mutableStateOf(false) }

    val matchedBank = remember(savedBanks, state.bankName) {
        savedBanks.firstOrNull { it.name.equals(state.bankName.trim(), ignoreCase = true) }
    }

    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.isEditing) "Edit Card" else "Add Card") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live card preview
            CreditCardPreview(
                bankName = if (state.variantName.isNotBlank()) "${state.bankName} • ${state.variantName}" else state.bankName,
                nickname = state.nickname,
                cardholderName = state.cardholderName,
                displayNumber = if (showCardNumber && state.cardNumber.isNotEmpty()) {
                    state.cardNumber.chunked(4).joinToString(" ")
                } else {
                    "•••• •••• •••• ${state.previewLastFour}"
                },
                expiryText = state.previewExpiry,
                network = state.network,
                colorPreset = state.colorPreset,
                badgeLabel = if (state.isLifetimeFree) "LTF" else null
            )

            // Offline OCR Scan button
            OutlinedButton(
                onClick = onScanCardClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Scan Card Offline (ML Kit • No CVV)")
            }

            // Explicit No-CVV privacy reminder
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CVV/CVC is optional — if entered, it is encrypted with SQLCipher AES-256 and never scanned by OCR.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // 1. Saved Bank Category Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle("Bank & Card Variant")
                TextButton(onClick = onManageBanksClick) {
                    Icon(Icons.Rounded.AccountBalance, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Manage Banks")
                }
            }

            if (savedBanks.isNotEmpty()) {
                Text(
                    text = "Tap a saved bank (auto-fills grace days, color & variants):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    savedBanks.forEach { bank ->
                        FilterChip(
                            selected = bank.name.equals(state.bankName.trim(), ignoreCase = true),
                            onClick = { viewModel.selectSavedBank(bank) },
                            label = { Text("${bank.name} (${bank.defaultGraceDays}d)") }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.bankName,
                onValueChange = viewModel::updateBankName,
                label = { Text("Bank Name *") },
                placeholder = { Text("Select above or type a new bank") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            // Bank-specific Card Variants selector
            if (matchedBank != null && matchedBank.variants.isNotEmpty()) {
                Text(
                    text = "${matchedBank.name} Variants:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    matchedBank.variants.forEach { variant ->
                        FilterChip(
                            selected = variant.variantName.equals(state.variantName.trim(), ignoreCase = true),
                            onClick = { viewModel.selectSavedVariant(variant) },
                            label = {
                                Text(
                                    if (variant.defaultIsLifetimeFree) "${variant.variantName} (LTF)"
                                    else variant.variantName
                                )
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = state.variantName,
                onValueChange = viewModel::updateVariantName,
                label = { Text("Card Variant (saved under bank)") },
                placeholder = { Text("e.g. Millennia, Infinia, Amazon Pay") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.nickname,
                onValueChange = viewModel::updateNickname,
                label = { Text("Card Nickname *") },
                placeholder = { Text("e.g. Online Shopping Card") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Color Theme Picker
            Text("Card Color Theme", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CardColorPreset.entries.forEach { preset ->
                    val selected = preset == state.colorPreset
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { viewModel.updateColorPreset(preset) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(preset.startColorArgb), Color(preset.endColorArgb))
                                    )
                                )
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = preset.label.substringBefore(' '),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Network & Card Credentials
            SectionTitle("Card Details")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CardNetwork.entries.forEach { net ->
                    FilterChip(
                        selected = state.network == net,
                        onClick = { viewModel.updateNetwork(net) },
                        label = { Text(net.displayName) }
                    )
                }
            }

            OutlinedTextField(
                value = state.cardholderName,
                onValueChange = viewModel::updateCardholderName,
                label = { Text("Cardholder Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.cardNumber,
                onValueChange = viewModel::updateCardNumber,
                label = { Text("Card Number (Masked by default) *") },
                singleLine = true,
                visualTransformation = if (showCardNumber) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showCardNumber = !showCardNumber }) {
                        Icon(
                            imageVector = if (showCardNumber) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (showCardNumber) "Hide number" else "Show number"
                        )
                    }
                },
                supportingText = if (state.luhnWarning) {
                    { Text("Checksum mismatch — please double-check the digits.", color = UtilizationAmber) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            var showCvv by remember { mutableStateOf(false) }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.expiryMonthYear,
                    onValueChange = viewModel::updateExpiry,
                    label = { Text("Expiry (MMYY) *") },
                    placeholder = { Text("0829") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.cvv,
                    onValueChange = viewModel::updateCvv,
                    label = { Text("CVV (Optional)") },
                    placeholder = { Text("3–4 digits") },
                    singleLine = true,
                    visualTransformation = if (showCvv) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showCvv = !showCvv }) {
                            Icon(
                                imageVector = if (showCvv) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (showCvv) "Hide CVV" else "Show CVV"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            // 2. Statement Date + Bank-Specific Days After Statement
            SectionTitle("Statement Date & Grace Period")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.statementDay,
                    onValueChange = viewModel::updateStatementDay,
                    label = { Text("Statement Day *") },
                    supportingText = { Text("Day 1–31") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.graceDaysAfterStatement,
                    onValueChange = viewModel::updateGraceDays,
                    label = { Text("Days After Stmt *") },
                    supportingText = { Text("e.g. 15 / 18 / 20") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Auto-calculate Bill Due Date", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text("Uses Statement Day + bank grace days", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = state.autoCalcDueDate, onCheckedChange = viewModel::updateAutoCalcDueDate)
            }

            if (!state.autoCalcDueDate) {
                OutlinedTextField(
                    value = state.dueDay,
                    onValueChange = viewModel::updateDueDay,
                    label = { Text("Custom Bill Due Day *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Live Countdown Preview Card
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Next due: ${Formatters.fullDate(state.computedNextDueDate)} (${Formatters.dueStatusText(state.daysUntilNextDue)})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "Spend today → ~${state.interestFreeDaysIfSpentToday} interest-free days",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // Credit Limit & Balances
            SectionTitle("Credit Limit & Balances")
            OutlinedTextField(
                value = state.creditLimit,
                onValueChange = viewModel::updateCreditLimit,
                label = { Text("Credit Limit *") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.billedBalance,
                    onValueChange = viewModel::updateBilledBalance,
                    label = { Text("Billed Balance") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.unbilledBalance,
                    onValueChange = viewModel::updateUnbilledBalance,
                    label = { Text("Unbilled Balance") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            // 3. Lifetime Free (LTF) vs Annual Fee Toggle
            SectionTitle("Fee Type")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = state.isLifetimeFree,
                    onClick = { viewModel.updateIsLifetimeFree(true) },
                    label = { Text("Lifetime Free (LTF)") },
                    leadingIcon = if (state.isLifetimeFree) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = !state.isLifetimeFree,
                    onClick = { viewModel.updateIsLifetimeFree(false) },
                    label = { Text("Annual Fee") },
                    leadingIcon = if (!state.isLifetimeFree) {
                        { Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    } else null,
                    modifier = Modifier.weight(1f)
                )
            }

            if (state.isLifetimeFree) {
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Marked Lifetime Free (LTF) — no renewal charges or fee reminders.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.annualFee,
                        onValueChange = viewModel::updateAnnualFee,
                        label = { Text("Annual Fee") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.annualFeeDateText,
                        onValueChange = viewModel::updateAnnualFeeDateText,
                        label = { Text("Fee Date (YYYY-MM-DD)") },
                        placeholder = { Text("2027-06-15") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.feeWaiverTarget,
                        onValueChange = viewModel::updateFeeWaiverTarget,
                        label = { Text("Waiver Spend Target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.annualSpendProgress,
                        onValueChange = viewModel::updateAnnualSpendProgress,
                        label = { Text("Spent This Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionTitle("Benefits, Lounge Access & Support")
            OutlinedTextField(
                value = state.loungeAccessNotes,
                onValueChange = viewModel::updateLoungeNotes,
                label = { Text("Lounge Access Rules") },
                placeholder = { Text("e.g. 2 domestic / quarter, 4 international / year") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.benefitsNotes,
                onValueChange = viewModel::updateBenefitsNotes,
                label = { Text("Cashback & Benefits Notes") },
                placeholder = { Text("e.g. 5% on online shopping, 1% fuel surcharge waiver") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.rewardMilestones,
                onValueChange = viewModel::updateRewardMilestones,
                label = { Text("Reward Milestones") },
                placeholder = { Text("e.g. ₹1L/quarter → ₹1,000 voucher") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = state.customerCareNumber,
                onValueChange = viewModel::updateCustomerCare,
                label = { Text("Bank Customer Care Number") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.fillMaxWidth()
            )

            SectionTitle("Rewards & Lounge Visit Quotas")
            Text("Best Spend Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("General", "Online", "Dining", "Travel", "Fuel", "Groceries").forEach { cat ->
                    FilterChip(
                        selected = state.bestCategory.equals(cat, ignoreCase = true),
                        onClick = { viewModel.updateBestCategory(cat) },
                        label = { Text(cat) }
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.rewardPoints,
                    onValueChange = viewModel::updateRewardPoints,
                    label = { Text("Reward Points") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.pointValueInr,
                    onValueChange = viewModel::updatePointValueInr,
                    label = { Text("₹ / Point") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = state.rewardExpiryDateText,
                onValueChange = viewModel::updateRewardExpiryDate,
                label = { Text("Points Expiry (YYYY-MM-DD, optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.domesticLoungeTotal,
                    onValueChange = viewModel::updateDomesticLoungeTotal,
                    label = { Text("Domestic Lounge") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.intlLoungeTotal,
                    onValueChange = viewModel::updateIntlLoungeTotal,
                    label = { Text("Intl Lounge") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Quarterly", "Yearly").forEach { period ->
                    FilterChip(
                        selected = state.loungeResetPeriod == period,
                        onClick = { viewModel.updateLoungeResetPeriod(period) },
                        label = { Text("Resets $period") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            SectionTitle("Forex, Spend Cap & ROI Values")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.forexMarkupPercent,
                    onValueChange = viewModel::updateForexMarkup,
                    label = { Text("Forex Markup (%)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.monthlySpendCap,
                    onValueChange = viewModel::updateMonthlySpendCap,
                    label = { Text("Monthly Cap (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = state.annualCashbackEarned,
                onValueChange = viewModel::updateAnnualCashbackEarned,
                label = { Text("Annual Cashback Earned (₹)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = state.domesticLoungeValueInr,
                    onValueChange = viewModel::updateDomesticLoungeValue,
                    label = { Text("Dom. Lounge ₹/visit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.intlLoungeValueInr,
                    onValueChange = viewModel::updateIntlLoungeValue,
                    label = { Text("Intl Lounge ₹/visit") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Text(
                    text = state.errorMessage.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = viewModel::saveCard,
                enabled = !state.isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (state.isEditing) "Update Card" else "Save Card to Encrypted Vault",
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 6.dp)
    )
}
