package com.cardnest.vault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cardnest.vault.domain.model.FinanceCalculators
import com.cardnest.vault.ui.theme.EmeraldPrimary
import com.cardnest.vault.ui.theme.UtilizationAmber
import java.time.LocalDate

/**
 * Shared dialog for both Card EMIs and Loans providing:
 * 1. Month-by-month Installment Schedule Table with individual Paid/Unpaid toggle.
 * 2. India-specific Foreclosure Charge + 18% GST Estimator.
 */
@Composable
fun InstallmentScheduleDialog(
    title: String,
    totalMonths: Int,
    monthlyEmi: Double,
    principalAmount: Double,
    annualInterestRatePercent: Double,
    firstEmiDate: LocalDate?,
    dueDay: Int,
    paidInstallmentsCsv: String,
    fallbackPaidCount: Int,
    initialForeclosurePercent: Double,
    onToggleInstallment: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Schedule, 1 = Foreclosure + GST
    var foreclosurePctText by remember { mutableStateOf(initialForeclosurePercent.toString()) }

    val paidSet = remember(paidInstallmentsCsv) {
        FinanceCalculators.parsePaidInstallmentsCsv(paidInstallmentsCsv)
    }
    val schedule = remember(totalMonths, monthlyEmi, principalAmount, annualInterestRatePercent, firstEmiDate, dueDay, paidSet, fallbackPaidCount) {
        FinanceCalculators.buildInstallmentSchedule(
            totalMonths = totalMonths,
            monthlyEmi = monthlyEmi,
            principalAmount = principalAmount,
            annualInterestRatePercent = annualInterestRatePercent,
            firstEmiDate = firstEmiDate,
            dueDay = dueDay,
            paidSet = paidSet,
            fallbackPaidCount = fallbackPaidCount
        )
    }
    val paidCount = schedule.count { it.isPaid }
    val unpaidRows = schedule.filterNot { it.isPaid }
    val remainingPrincipal = unpaidRows.sumOf { it.principalPart }
    val remainingEmisTotal = unpaidRows.sumOf { it.emiAmount }
    val foreclosurePct = foreclosurePctText.toDoubleOrNull() ?: initialForeclosurePercent
    val estimate = FinanceCalculators.estimateForeclosure(
        remainingPrincipal = remainingPrincipal,
        foreclosurePercent = foreclosurePct,
        remainingEmisTotal = remainingEmisTotal
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "$paidCount/${schedule.size} paid • Left ${Formatters.currency(remainingEmisTotal)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Schedule", "Foreclosure + GST").forEachIndexed { idx, label ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                            onClick = { activeTab = idx },
                            selected = activeTab == idx
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }

                if (activeTab == 0) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(schedule, key = { it.number }) { row ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (row.isPaid) {
                                    EmeraldPrimary.copy(alpha = 0.10f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleInstallment(row.number) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (row.isPaid) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = if (row.isPaid) "Paid" else "Unpaid",
                                        tint = if (row.isPaid) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "#${row.number} • ${Formatters.shortDate(row.dueDate)}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            "P: ${Formatters.currency(row.principalPart)} • I: ${Formatters.currency(row.interestPart)} • Bal: ${Formatters.currency(row.closingBalance)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        Formatters.currency(row.emiAmount),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "Tap any installment row to toggle Paid / Unpaid.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    OutlinedTextField(
                        value = foreclosurePctText,
                        onValueChange = { foreclosurePctText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Bank Foreclosure Charge (%)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            SummaryRow("Remaining Principal", Formatters.currency(estimate.remainingPrincipal))
                            SummaryRow("Foreclosure Charge (${estimate.foreclosurePercent}%)", Formatters.currency(estimate.foreclosureCharge))
                            SummaryRow("GST on Charge (18%)", Formatters.currency(estimate.gstOnCharge))
                            Spacer(modifier = Modifier.height(2.dp).fillMaxWidth().background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)))
                            SummaryRow("Total Closure Cost Today", Formatters.currency(estimate.totalClosureCost), bold = true)
                            SummaryRow("Remaining Scheduled EMIs", Formatters.currency(estimate.remainingScheduledPayments))
                            SummaryRow(
                                label = if (estimate.isWorthClosing) "Estimated Net Savings" else "Extra Cost vs Continuing",
                                value = Formatters.currency(kotlin.math.abs(estimate.netSavings)),
                                bold = true,
                                valueColor = if (estimate.isWorthClosing) EmeraldPrimary else UtilizationAmber
                            )
                        }
                    }
                    Text(
                        if (estimate.isWorthClosing) {
                            "Closing early saves you ~${Formatters.currency(estimate.netSavings)} after foreclosure charge + 18% GST."
                        } else {
                            "Continuing the scheduled EMIs is cheaper than foreclosing right now."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun SummaryRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
