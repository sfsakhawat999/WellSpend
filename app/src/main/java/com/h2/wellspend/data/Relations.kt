package com.h2.wellspend.data

import androidx.room.Embedded
import androidx.room.Relation
import com.h2.wellspend.utils.MoneyUtils

data class AccountWithFeeConfigs(
    @Embedded val account: Account,
    @Relation(
        parentColumn = "id",
        entityColumn = "accountId"
    )
    val feeConfigs: List<AccountFeeConfig>
) {
    val sortedFeeConfigs: List<AccountFeeConfig>
        get() = feeConfigs.sortedWith(compareBy<AccountFeeConfig> { it.sortOrder }.thenBy { it.name })
}

data class AccountBalanceRow(
    val accountId: String,
    val balance: Double
)

data class LoanWithTransactions(
    @Embedded val loan: Loan,
    @Relation(
        parentColumn = "id",
        entityColumn = "loanId"
    )
    val transactions: List<Transaction>
) {
    val initialTransaction: Transaction?
        get() = transactions.firstOrNull { it.kind == TransactionKind.LOAN_INITIAL }

    val initialAmount: Double
        get() = MoneyUtils.sum(
            transactions
                .filter { it.kind == TransactionKind.LOAN_INITIAL }
                .map { it.amount }
        )

    val otherTransactions: List<Transaction>
        get() = transactions
            .filter { it.kind != TransactionKind.LOAN_INITIAL }
            .sortedWith(
                compareByDescending<Transaction> { it.date }
                    .thenByDescending { it.time ?: "" }
                    .thenByDescending { it.createdAt }
            )

    val totalPrincipal: Double
        get() = MoneyUtils.sum(
            transactions.filter { isPrincipalEvent(it) }.map { it.amount }
        )

    val repaidAmount: Double
        get() = MoneyUtils.sum(
            transactions.filter { isRepaymentEvent(it) }.map { it.amount }
        )

    val remainingBalance: Double
        get() = MoneyUtils.subtract(totalPrincipal, repaidAmount)

    val progress: Float
        get() = if (totalPrincipal > 0.0) {
            (repaidAmount / totalPrincipal).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

    private fun isPrincipalEvent(txn: Transaction): Boolean = when (txn.kind) {
        TransactionKind.LOAN_INITIAL, TransactionKind.LOAN_INCREASE -> true
        TransactionKind.LOAN_REPAYMENT -> false
        else -> (loan.type == LoanType.LEND && txn.transactionType == TransactionType.EXPENSE) ||
            (loan.type == LoanType.BORROW && txn.transactionType == TransactionType.INCOME)
    }

    private fun isRepaymentEvent(txn: Transaction): Boolean = when (txn.kind) {
        TransactionKind.LOAN_REPAYMENT -> true
        TransactionKind.LOAN_INITIAL, TransactionKind.LOAN_INCREASE -> false
        else -> (loan.type == LoanType.LEND && txn.transactionType == TransactionType.INCOME) ||
            (loan.type == LoanType.BORROW && txn.transactionType == TransactionType.EXPENSE)
    }
}

data class TransactionWithDetails(
    @Embedded val transaction: Transaction,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: Category?,
    @Relation(
        parentColumn = "accountId",
        entityColumn = "id"
    )
    val account: Account?,
    @Relation(
        parentColumn = "transferTargetAccountId",
        entityColumn = "id"
    )
    val transferTargetAccount: Account?,
    @Relation(
        parentColumn = "loanId",
        entityColumn = "id"
    )
    val loan: Loan?,
    @Relation(
        parentColumn = "recurringConfigId",
        entityColumn = "id"
    )
    val recurringConfig: RecurringConfig?,
    @Relation(
        parentColumn = "feeConfigId",
        entityColumn = "id"
    )
    val feeConfig: AccountFeeConfig?
)

data class RecurringConfigWithDetails(
    @Embedded val config: RecurringConfig,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: Category?,
    @Relation(
        parentColumn = "accountId",
        entityColumn = "id"
    )
    val account: Account?,
    @Relation(
        parentColumn = "transferTargetAccountId",
        entityColumn = "id"
    )
    val transferTargetAccount: Account?,
    @Relation(
        parentColumn = "feeConfigId",
        entityColumn = "id"
    )
    val feeConfig: AccountFeeConfig?
)

data class CategoryWithBudgets(
    @Embedded val category: Category,
    @Relation(
        parentColumn = "id",
        entityColumn = "categoryId"
    )
    val budgets: List<Budget>
)

data class BudgetWithCategory(
    @Embedded val budget: Budget,
    @Relation(
        parentColumn = "categoryId",
        entityColumn = "id"
    )
    val category: Category?
)
