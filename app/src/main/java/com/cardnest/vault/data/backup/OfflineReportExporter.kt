package com.cardnest.vault.data.backup

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.cardnest.vault.domain.model.CreditCard
import com.cardnest.vault.domain.model.EmiReminder
import com.cardnest.vault.domain.model.Loan
import com.cardnest.vault.domain.model.PaymentRecord
import com.cardnest.vault.domain.model.Subscription
import com.cardnest.vault.domain.repository.CardRepository
import java.io.OutputStream
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale

/**
 * Generates offline privacy-safe PDF and CSV summary reports (masked last 4 digits only —
 * NEVER writes full card numbers or CVV). Uses Android's built-in [PdfDocument].
 */
object OfflineReportExporter {

    private val inrFormatter: NumberFormat
        get() = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }

    suspend fun exportCsv(repository: CardRepository, out: OutputStream): String {
        val cards = repository.getAllCardsOnce()
        val emis = repository.getAllActiveEmisOnce()
        val loans = repository.getAllActiveLoansOnce()
        val subs = repository.getAllSubscriptionsOnce()
        val history = repository.getAllPaymentHistoryOnce()

        val sb = StringBuilder()
        sb.appendLine("CardNest Offline Summary Report,Generated ${LocalDate.now()}")
        sb.appendLine()
        sb.appendLine("CREDIT CARDS")
        sb.appendLine("Nickname,Bank,Variant,Last4,Network,Limit,Billed,Unbilled,Util%,NextDue,FeeType,AnnualFee,Forex%,SpendCap,MonthSpend,NetROI")
        cards.forEach { c ->
            sb.appendLine(
                listOf(
                    csv(c.nickname),
                    csv(c.bankName),
                    csv(c.variantName),
                    csv(c.lastFour),
                    csv(c.network.displayName),
                    c.creditLimit.toLong(),
                    c.billedBalance.toLong(),
                    c.unbilledBalance.toLong(),
                    "%.1f".format(Locale.US, c.utilizationPercent),
                    c.nextDueDate,
                    if (c.isLifetimeFree) "LTF" else "Annual Fee",
                    c.annualFee.toLong(),
                    c.forexMarkupPercent,
                    c.monthlySpendCap.toLong(),
                    c.effectiveCurrentMonthSpend.toLong(),
                    c.roiSummary.netAnnualValue.toLong()
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("ACTIVE CARD EMIS")
        sb.appendLine("Name,CardLast4,MonthlyEMI,Principal,Rate%,ProcessingFee,Paid/Total,NextDue,EndDate,RemainingPayable")
        val cardsById = cards.associateBy { it.id }
        emis.forEach { e ->
            sb.appendLine(
                listOf(
                    csv(e.name),
                    csv(cardsById[e.cardId]?.lastFour.orEmpty()),
                    e.monthlyAmount.toLong(),
                    e.principalAmount.toLong(),
                    e.interestRatePercent,
                    e.processingFee.toLong(),
                    "${e.effectivePaidMonths}/${e.effectiveTotalMonths}",
                    e.nextDueDate,
                    e.endDate?.toString().orEmpty(),
                    e.totalRemainingPayable.toLong()
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("ACTIVE LOANS")
        sb.appendLine("Name,Lender,Type,Principal,Rate%,MonthlyEMI,Paid/Total,Outstanding,NextDue,EndDate")
        loans.forEach { l ->
            sb.appendLine(
                listOf(
                    csv(l.name),
                    csv(l.lenderName),
                    csv(l.loanType.displayName),
                    l.principalAmount.toLong(),
                    l.interestRatePercent,
                    l.monthlyEmi.toLong(),
                    "${l.effectivePaidMonths}/${l.effectiveTotalMonths}",
                    l.outstandingBalance.toLong(),
                    l.nextDueDate,
                    l.endDate?.toString().orEmpty()
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("SUBSCRIPTIONS")
        sb.appendLine("Name,Category,Amount,Cycle,MonthlyEq,NextRenewal,Active,CardLast4")
        subs.forEach { s ->
            sb.appendLine(
                listOf(
                    csv(s.name),
                    csv(s.category),
                    s.amount.toLong(),
                    s.billingCycle.label,
                    s.monthlyEquivalent.toLong(),
                    s.nextRenewalDate,
                    if (s.isActive) "Yes" else "Paused",
                    csv(s.linkedCardId?.let { cardsById[it]?.lastFour }.orEmpty())
                ).joinToString(",")
            )
        }

        sb.appendLine()
        sb.appendLine("RECENT PAYMENT HISTORY")
        sb.appendLine("Type,Title,Subtitle,Amount,PaidDate,OnTime")
        history.take(100).forEach { h ->
            sb.appendLine(
                listOf(
                    h.itemType.name,
                    csv(h.title),
                    csv(h.subtitle),
                    h.amount.toLong(),
                    h.paidDate,
                    if (h.wasOnTime) "Yes" else "Late"
                ).joinToString(",")
            )
        }

        out.write(sb.toString().toByteArray(Charsets.UTF_8))
        out.flush()
        return "Exported CSV (${cards.size} cards, ${emis.size} EMIs, ${loans.size} loans, ${subs.size} subs)"
    }

    suspend fun exportPdf(repository: CardRepository, out: OutputStream): String {
        val cards = repository.getAllCardsOnce()
        val emis = repository.getAllActiveEmisOnce()
        val loans = repository.getAllActiveLoansOnce()
        val subs = repository.getAllSubscriptionsOnce()
        val history = repository.getAllPaymentHistoryOnce()

        val doc = PdfDocument()
        val writer = PdfWriter(doc)
        val inr = inrFormatter

        writer.title("CardNest Offline Financial Report")
        writer.subtitle("Generated: ${LocalDate.now()}  |  Masked Summary (No Full Card Numbers / No CVV)")
        writer.gap(10f)

        val totalLimit = cards.filter { it.isActive }.sumOf { it.creditLimit }
        val totalUsed = cards.filter { it.isActive }.sumOf { it.totalOutstanding }
        val monthlyEmis = emis.sumOf { it.monthlyAmount }
        val monthlyLoans = loans.sumOf { it.monthlyEmi }
        val monthlySubs = subs.filter { it.isActive }.sumOf { it.monthlyEquivalent }
        writer.line("Total Credit Limit: ${inr.format(totalLimit)}   |   Used: ${inr.format(totalUsed)}")
        writer.line("Monthly Card EMIs: ${inr.format(monthlyEmis)}   |   Loans: ${inr.format(monthlyLoans)}   |   Subs: ${inr.format(monthlySubs)}")
        writer.line("Total Fixed Monthly Outflow: ${inr.format(monthlyEmis + monthlyLoans + monthlySubs)}")
        writer.gap(12f)

        writer.section("Credit Cards (${cards.size})")
        cards.forEach { c ->
            val fee = if (c.isLifetimeFree) "LTF" else "Fee ${inr.format(c.annualFee)}"
            val roi = inr.format(c.roiSummary.netAnnualValue)
            writer.line(
                "• ${c.nickname} (${c.bankName} ••${c.lastFour}) — Used ${inr.format(c.totalOutstanding)}/${inr.format(c.creditLimit)} " +
                    "(${"%.0f".format(Locale.US, c.utilizationPercent)}%) | Due ${c.nextDueDate} | $fee | Forex ${c.forexMarkupPercent}% | ROI $roi"
            )
        }
        writer.gap(10f)

        writer.section("Active Card EMIs (${emis.size})")
        val cardsById = cards.associateBy { it.id }
        if (emis.isEmpty()) {
            writer.line("None")
        } else {
            emis.forEach { e ->
                val endTxt = e.endDate?.toString() ?: "—"
                writer.line(
                    "• ${e.name} (••${cardsById[e.cardId]?.lastFour ?: "----"}) — ${inr.format(e.monthlyAmount)}/mo | " +
                        "${e.effectivePaidMonths}/${e.effectiveTotalMonths} paid | Next ${e.nextDueDate} | Ends $endTxt"
                )
            }
        }
        writer.gap(10f)

        writer.section("Active Loans (${loans.size})")
        if (loans.isEmpty()) {
            writer.line("None")
        } else {
            loans.forEach { l ->
                val endTxt = l.endDate?.toString() ?: "—"
                writer.line(
                    "• ${l.name} (${l.lenderName}) — ${inr.format(l.monthlyEmi)}/mo | " +
                        "${l.effectivePaidMonths}/${l.effectiveTotalMonths} paid | Bal ${inr.format(l.outstandingBalance)} | Ends $endTxt"
                )
            }
        }
        writer.gap(10f)

        writer.section("Subscriptions (${subs.size})")
        if (subs.isEmpty()) {
            writer.line("None")
        } else {
            subs.forEach { s ->
                val status = if (s.isActive) "Active" else "Paused"
                writer.line(
                    "• ${s.name} (${s.category}) — ${inr.format(s.amount)}/${s.billingCycle.label} | " +
                        "Renews ${s.nextRenewalDate} | $status"
                )
            }
        }
        writer.gap(10f)

        writer.section("Recent Payments (${minOf(history.size, 25)})")
        if (history.isEmpty()) {
            writer.line("No payment history yet.")
        } else {
            history.take(25).forEach { h ->
                writer.line("• ${h.paidDate} | ${h.itemType.name} | ${h.title} — ${inr.format(h.amount)}")
            }
        }

        writer.finish()
        doc.writeTo(out)
        doc.close()
        out.flush()
        return "Exported PDF (${cards.size} cards, ${emis.size} EMIs, ${loans.size} loans, ${subs.size} subs)"
    }

    private fun csv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private class PdfWriter(private val doc: PdfDocument) {
        private val pageWidth = 595 // A4 pt
        private val pageHeight = 842
        private val margin = 34f
        private var pageNumber = 1
        private var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        private var y = margin + 12f

        private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 9.5f
        }
        private val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#059669")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1E293B")
            textSize = 9f
        }
        private val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 8f
        }

        private fun ensureSpace(heightNeeded: Float) {
            if (y + heightNeeded > pageHeight - margin - 20f) {
                drawFooter()
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                y = margin + 12f
            }
        }

        fun title(text: String) {
            ensureSpace(26f)
            page.canvas.drawText(text, margin, y, titlePaint)
            y += 20f
        }

        fun subtitle(text: String) {
            ensureSpace(16f)
            page.canvas.drawText(text, margin, y, subtitlePaint)
            y += 14f
        }

        fun section(text: String) {
            ensureSpace(24f)
            page.canvas.drawText(text, margin, y, sectionPaint)
            y += 5f
            page.canvas.drawLine(margin, y, pageWidth - margin, y, subtitlePaint)
            y += 13f
        }

        fun line(text: String) {
            val maxChars = 98
            var remaining = text
            while (remaining.isNotEmpty()) {
                ensureSpace(13f)
                val chunk = if (remaining.length <= maxChars) remaining else remaining.substring(0, maxChars)
                page.canvas.drawText(chunk, margin, y, bodyPaint)
                y += 12.5f
                remaining = if (remaining.length <= maxChars) "" else remaining.substring(maxChars)
            }
        }

        fun gap(pt: Float) {
            y += pt
        }

        private fun drawFooter() {
            page.canvas.drawText(
                "CardNest • Offline Encrypted Vault • Developed by Raman Mehta • Page $pageNumber",
                margin,
                pageHeight - 16f,
                footerPaint
            )
        }

        fun finish() {
            drawFooter()
            doc.finishPage(page)
        }
    }
}
