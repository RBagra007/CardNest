package com.cardnest.vault.domain.model

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Pure Kotlin billing-cycle, statement-grace, and interest-free days helpers.
 * Handles variable month lengths (e.g., statement/due day 31 clamps to Feb 28/29 or Apr 30).
 */
object BillingCycleCalculator {

    /**
     * Computes the nearest upcoming due date (today or in the future) for a given day-of-month.
     */
    fun computeUpcomingDueDate(dueDay: Int, fromDate: LocalDate = LocalDate.now()): LocalDate {
        val currentMonthDate = safeDateInMonth(YearMonth.from(fromDate), dueDay)
        return if (!currentMonthDate.isBefore(fromDate)) {
            currentMonthDate
        } else {
            safeDateInMonth(YearMonth.from(fromDate).plusMonths(1), dueDay)
        }
    }

    /**
     * Computes the upcoming due date derived from the bank's statement day + grace period days.
     * Example: Statement on day 5 + 20 grace days → bill due on the 25th (or next month if passed).
     */
    fun computeDueDateFromStatement(
        statementDay: Int,
        graceDaysAfterStatement: Int,
        fromDate: LocalDate = LocalDate.now()
    ): LocalDate {
        val safeGrace = graceDaysAfterStatement.coerceIn(1, 60).toLong()
        val prevStatement = safeDateInMonth(YearMonth.from(fromDate).minusMonths(1), statementDay)
        val currStatement = safeDateInMonth(YearMonth.from(fromDate), statementDay)
        val nextStatement = safeDateInMonth(YearMonth.from(fromDate).plusMonths(1), statementDay)

        val candidates = listOf(
            prevStatement.plusDays(safeGrace),
            currStatement.plusDays(safeGrace),
            nextStatement.plusDays(safeGrace)
        )
        return candidates.firstOrNull { !it.isBefore(fromDate) } ?: nextStatement.plusDays(safeGrace)
    }

    /**
     * Computes the day-of-month corresponding to `statementDay + graceDaysAfterStatement`
     * in the current reference month (used to keep manual/display `dueDay` in sync).
     */
    fun suggestedDueDay(
        statementDay: Int,
        graceDaysAfterStatement: Int,
        referenceDate: LocalDate = LocalDate.now()
    ): Int {
        val stmt = safeDateInMonth(YearMonth.from(referenceDate), statementDay)
        return stmt.plusDays(graceDaysAfterStatement.coerceIn(1, 60).toLong()).dayOfMonth
    }

    /**
     * Computes the next statement generation date strictly after or equal to [fromDate].
     */
    fun computeNextStatementDate(
        statementDay: Int,
        fromDate: LocalDate = LocalDate.now()
    ): LocalDate {
        val currentMonthStmt = safeDateInMonth(YearMonth.from(fromDate), statementDay)
        return if (!currentMonthStmt.isBefore(fromDate)) {
            currentMonthStmt
        } else {
            safeDateInMonth(YearMonth.from(fromDate).plusMonths(1), statementDay)
        }
    }

    /**
     * Calculates how many interest-free credit days a user gets if they spend on this card TODAY.
     *
     * A purchase made on [today] lands on the upcoming statement date (`nextStatement`), and
     * becomes due `graceDaysAfterStatement` days after that statement generates!
     * Higher number = better card to swipe today.
     */
    fun interestFreeDaysIfSpentToday(
        statementDay: Int,
        graceDaysAfterStatement: Int,
        today: LocalDate = LocalDate.now()
    ): Long {
        val currStmt = safeDateInMonth(YearMonth.from(today), statementDay)
        // Purchases on statement day typically land on the next cycle depending on bank cutoff;
        // using strictly-after gives the realistic upcoming cycle end.
        val billedOnStatement = if (currStmt.isAfter(today)) {
            currStmt
        } else {
            safeDateInMonth(YearMonth.from(today).plusMonths(1), statementDay)
        }
        val paymentDueDate = billedOnStatement.plusDays(graceDaysAfterStatement.coerceIn(1, 60).toLong())
        return ChronoUnit.DAYS.between(today, paymentDueDate).coerceAtLeast(0L)
    }

    /**
     * Advances the tracked bill due date to the next billing cycle after marking a bill paid.
     */
    fun advanceToNextCycle(currentDueDate: LocalDate, dueDay: Int): LocalDate {
        val nextMonth = YearMonth.from(currentDueDate).plusMonths(1)
        return safeDateInMonth(nextMonth, dueDay)
    }

    /**
     * Steps the tracked bill due date back by one billing month.
     */
    fun previousCycleDate(currentDueDate: LocalDate, dueDay: Int): LocalDate {
        val prevMonth = YearMonth.from(currentDueDate).minusMonths(1)
        return safeDateInMonth(prevMonth, dueDay)
    }

    /**
     * Returns true when a bill can safely step backward by one billing cycle without
     * going earlier than the minimum active upcoming due date (today or later).
     *
     * If [previousDueDate] was recorded on the immediately preceding "Mark Paid" tap,
     * one undo step back to that exact date is also permitted.
     */
    fun canStepBillUnpaid(
        currentDueDate: LocalDate,
        dueDay: Int,
        previousDueDate: LocalDate? = null,
        today: LocalDate = LocalDate.now()
    ): Boolean {
        if (previousDueDate != null && previousDueDate.isBefore(currentDueDate)) {
            return true
        }
        val steppedBack = previousCycleDate(currentDueDate, dueDay)
        return !steppedBack.isBefore(today)
    }

    /**
     * Computes the last valid calendar day of the card's expiry month (MM/YY).
     */
    fun cardExpiryDate(expiryMonth: Int, expiryYear: Int): LocalDate {
        val month = expiryMonth.coerceIn(1, 12)
        val fullYear = if (expiryYear < 100) 2000 + expiryYear else expiryYear
        return YearMonth.of(fullYear, month).atEndOfMonth()
    }

    /**
     * Whole days from [today] until [targetDate] (negative if overdue / expired).
     */
    fun daysUntil(targetDate: LocalDate, today: LocalDate = LocalDate.now()): Long {
        return ChronoUnit.DAYS.between(today, targetDate)
    }

    /**
     * Creates a valid [LocalDate] clamping day-of-month to the target month's length.
     */
    fun safeDateInMonth(yearMonth: YearMonth, desiredDay: Int): LocalDate {
        val safeDay = desiredDay.coerceIn(1, yearMonth.lengthOfMonth())
        return yearMonth.atDay(safeDay)
    }
}
