package com.h2.wellspend.data

import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DomainLogicTest {

    @Test
    fun moneyUtils_preventsFloatingPointDrift() {
        assertEquals(0.30, MoneyUtils.sum(listOf(0.1, 0.2)), 0.0)
        assertEquals(0.0, MoneyUtils.subtract(0.3, MoneyUtils.sum(listOf(0.1, 0.2))), 0.0)
        assertEquals(18.50, MoneyUtils.calculateFee(1000.0, 1.85, isPercentage = true), 0.0)
        assertEquals(15.00, MoneyUtils.calculateFee(1000.0, 15.0, isPercentage = false), 0.0)
    }

    @Test
    fun dateUtils_splitsLegacyDateTimeCorrectly() {
        assertEquals("2026-04-12" to null, DateUtils.splitLegacyDateTime("2026-04-12"))
        assertEquals("2026-04-12" to null, DateUtils.splitLegacyDateTime("2026-04-12T00:00"))
        assertEquals("2026-04-12" to "00:00", DateUtils.splitLegacyDateTime("2026-04-12T00:00:00"))
        assertEquals("2026-04-12" to "14:35", DateUtils.splitLegacyDateTime("2026-04-12T14:35:00"))
    }

    @Test
    fun dateUtils_previousCustomRangeHandlesMultiMonthDuration() {
        // Jan 1 to Mar 1 (2026) = 60 days; previous 60-day range should end Dec 31, 2025 and start Nov 2, 2025
        val range = LocalDate.of(2026, 1, 1) to LocalDate.of(2026, 3, 1)
        val prev = DateUtils.getPreviousCustomRange(range)
        assertEquals(LocalDate.of(2025, 11, 2), prev.first)
        assertEquals(LocalDate.of(2025, 12, 31), prev.second)
    }

    @Test
    fun loanWithTransactions_computesSingleSourceOfTruthBalances() {
        val lendLoan = Loan(id = "l1", name = "Alice", type = LoanType.LEND)
        val lendSummary = LoanWithTransactions(
            loan = lendLoan,
            transactions = listOf(
                Transaction(
                    id = "t1",
                    amount = 500.0,
                    categoryId = SystemCategory.Loan.name,
                    title = "New Loan: Alice",
                    date = "2026-01-01",
                    transactionType = TransactionType.EXPENSE,
                    kind = TransactionKind.LOAN_INITIAL,
                    loanId = "l1"
                ),
                Transaction(
                    id = "t2",
                    amount = 200.0,
                    categoryId = SystemCategory.Loan.name,
                    title = "Loan Increase: Alice",
                    date = "2026-01-05",
                    transactionType = TransactionType.EXPENSE,
                    kind = TransactionKind.LOAN_INCREASE,
                    loanId = "l1"
                ),
                Transaction(
                    id = "t3",
                    amount = 350.0,
                    categoryId = SystemCategory.Loan.name,
                    title = "Loan Payment: Alice",
                    date = "2026-01-10",
                    transactionType = TransactionType.INCOME,
                    kind = TransactionKind.LOAN_REPAYMENT,
                    loanId = "l1"
                )
            )
        )

        assertEquals(500.0, lendSummary.initialAmount, 0.0)
        assertEquals(700.0, lendSummary.totalPrincipal, 0.0)
        assertEquals(350.0, lendSummary.repaidAmount, 0.0)
        assertEquals(350.0, lendSummary.remainingBalance, 0.0)
        assertEquals(0.5f, lendSummary.progress, 0.001f)
        assertEquals("t1", lendSummary.initialTransaction?.id)
        assertEquals(2, lendSummary.otherTransactions.size)
    }

    @Test
    fun transactionFlags_relyOnExplicitKindRatherThanTitlePrefix() {
        val activeInitial = Transaction(
            amount = 100.0,
            title = "Custom Title Without Prefix",
            date = "2026-01-01",
            kind = TransactionKind.LOAN_INITIAL,
            loanId = "loan-1"
        )
        assertTrue(activeInitial.isLoanTransaction)
        assertTrue(activeInitial.isInitialLoanTransaction)
        assertFalse(activeInitial.isEditable)
        assertFalse(activeInitial.isDeletable)

        val unlinkedHistoricalLoan = activeInitial.copy(loanId = null)
        assertTrue(unlinkedHistoricalLoan.isLoanTransaction)
        assertFalse(unlinkedHistoricalLoan.isInitialLoanTransaction)
        assertTrue(unlinkedHistoricalLoan.isEditable)
        assertTrue(unlinkedHistoricalLoan.isDeletable)

        val balanceAdjustment = Transaction(
            amount = 20.0,
            title = "Balance Adjustment",
            date = "2026-01-01",
            kind = TransactionKind.BALANCE_ADJUSTMENT
        )
        assertTrue(balanceAdjustment.isBalanceAdjustment)
        assertFalse(balanceAdjustment.isEditable)
        assertTrue(balanceAdjustment.isDeletable)
        assertNull(balanceAdjustment.time)
    }
}
