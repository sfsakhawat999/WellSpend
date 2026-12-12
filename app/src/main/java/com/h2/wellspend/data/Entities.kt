package com.h2.wellspend.data

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Keep
enum class TransactionType {
    EXPENSE, INCOME, TRANSFER
}

@Keep
enum class TransactionKind {
    STANDARD,
    BALANCE_ADJUSTMENT,
    LOAN_INITIAL,
    LOAN_INCREASE,
    LOAN_REPAYMENT,
    RECURRING_GENERATED
}

@Keep
enum class BudgetPeriod {
    DAILY, WEEKLY, MONTHLY, YEARLY
}

@Keep
enum class SystemCategory {
    Shopping, Snacks, Food, Rent, Internet, Phone, Education,
    Transport, Groceries, Clothing, Health, Entertainment, Utilities, Insurance, Savings, Gifts,
    Travel, Subscriptions, Work, Pets, Family, Fitness, Beauty, Donations, Investments,
    Electronics, Hobbies, TransactionFee, Loan, BalanceAdjustment, Others;

    companion object {
        val INTERNAL_KEYS: Set<String> = setOf(
            TransactionFee.name,
            Loan.name,
            BalanceAdjustment.name,
            Others.name
        )

        val INTERNAL_CATEGORIES: List<SystemCategory> = listOf(
            TransactionFee,
            Loan,
            BalanceAdjustment,
            Others
        )
    }
}

@Keep
@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["systemKey"], unique = true),
        Index(value = ["sortOrder"])
    ]
)
data class Category(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val iconName: String,
    val color: Long,
    val isSystem: Boolean = false,
    val systemKey: String? = null,
    val sortOrder: Int = 0
) {
    val isInternalSystem: Boolean
        get() = isSystem || systemKey != null
}

@Keep
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["transferTargetAccountId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Loan::class,
            parentColumns = ["id"],
            childColumns = ["loanId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = RecurringConfig::class,
            parentColumns = ["id"],
            childColumns = ["recurringConfigId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = AccountFeeConfig::class,
            parentColumns = ["id"],
            childColumns = ["feeConfigId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["date", "createdAt"]),
        Index(value = ["transactionType"]),
        Index(value = ["kind"]),
        Index(value = ["categoryId"]),
        Index(value = ["accountId"]),
        Index(value = ["transferTargetAccountId"]),
        Index(value = ["loanId"]),
        Index(value = ["recurringConfigId"]),
        Index(value = ["feeConfigId"])
    ]
)
data class Transaction(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val categoryId: String? = null,
    val title: String,
    val note: String? = null,
    val date: String, // Canonical ISO-8601 date: YYYY-MM-DD
    val time: String? = null, // Optional 24-hour time: HH:mm
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val kind: TransactionKind = TransactionKind.STANDARD,
    val accountId: String? = null,
    val transferTargetAccountId: String? = null,
    val feeAmount: Double = 0.0,
    val feeConfigId: String? = null,
    val feeConfigName: String? = null,
    val loanId: String? = null,
    val recurringConfigId: String? = null
) {
    val isLoanTransaction: Boolean
        get() = loanId != null ||
            kind == TransactionKind.LOAN_INITIAL ||
            kind == TransactionKind.LOAN_INCREASE ||
            kind == TransactionKind.LOAN_REPAYMENT

    val isInitialLoanTransaction: Boolean
        get() = kind == TransactionKind.LOAN_INITIAL && loanId != null

    val isBalanceAdjustment: Boolean
        get() = kind == TransactionKind.BALANCE_ADJUSTMENT

    val isEditable: Boolean
        get() = !isBalanceAdjustment && !isInitialLoanTransaction

    val isDeletable: Boolean
        get() = !isInitialLoanTransaction
}

@Keep
enum class LoanType {
    LEND, BORROW
}

@Keep
@Entity(
    tableName = "loans",
    indices = [
        Index(value = ["type"]),
        Index(value = ["createdAt"])
    ]
)
data class Loan(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val type: LoanType,
    val description: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val excludeFromSummary: Boolean = false
)

@Keep
@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["categoryId", "period"], unique = true)
    ]
)
data class Budget(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val categoryId: String,
    val limitAmount: Double,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY
)

@Keep
enum class RecurringFrequency {
    WEEKLY, MONTHLY
}

@Keep
@Entity(
    tableName = "recurring_configs",
    foreignKeys = [
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["transferTargetAccountId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = AccountFeeConfig::class,
            parentColumns = ["id"],
            childColumns = ["feeConfigId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["accountId"]),
        Index(value = ["transferTargetAccountId"]),
        Index(value = ["feeConfigId"]),
        Index(value = ["isActive", "nextDueDate"])
    ]
)
data class RecurringConfig(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val amount: Double,
    val categoryId: String? = null,
    val title: String,
    val note: String? = null,
    val frequency: RecurringFrequency,
    val nextDueDate: String, // Canonical ISO-8601 date: YYYY-MM-DD
    val transactionType: TransactionType = TransactionType.EXPENSE,
    val accountId: String? = null,
    val transferTargetAccountId: String? = null,
    val feeAmount: Double = 0.0,
    val feeConfigId: String? = null,
    val feeConfigName: String? = null,
    val isActive: Boolean = true
)

@Keep
@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey val key: String,
    val value: String
)
