package com.h2.wellspend.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Transaction as RoomTransaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @RoomTransaction
    @Query("SELECT * FROM transactions ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    fun getAllTransactionsWithDetails(): Flow<List<TransactionWithDetails>>

    @Query("SELECT * FROM transactions ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    suspend fun getAllTransactionsOneShot(): List<Transaction>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: String): Transaction?

    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    fun getTransactionsInRange(startDate: String, endDate: String): Flow<List<Transaction>>

    @RoomTransaction
    @Query("SELECT * FROM transactions WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    fun getTransactionsWithDetailsInRange(startDate: String, endDate: String): Flow<List<TransactionWithDetails>>

    @Query("SELECT * FROM transactions WHERE loanId = :loanId ORDER BY date DESC, COALESCE(time, '') DESC, createdAt DESC")
    suspend fun getTransactionsByLoanId(loanId: String): List<Transaction>

    @Query(
        """
        SELECT t.* FROM transactions t
        LEFT JOIN categories c ON t.categoryId = c.id
        WHERE (:type IS NULL OR t.transactionType = :type)
          AND (:excludeLoans = 0 OR (t.loanId IS NULL AND t.kind NOT IN ('LOAN_INITIAL', 'LOAN_INCREASE', 'LOAN_REPAYMENT')))
          AND (:startDate IS NULL OR t.date >= :startDate)
          AND (:endDate IS NULL OR t.date <= :endDate)
          AND (
              :query = '' OR
              (:searchField = 'ALL' AND (
                  t.title LIKE '%' || :query || '%' COLLATE NOCASE OR
                  COALESCE(t.note, '') LIKE '%' || :query || '%' COLLATE NOCASE OR
                  CAST(CAST(t.amount AS INTEGER) AS TEXT) LIKE '%' || :query || '%' OR
                  CAST(t.amount AS TEXT) LIKE '%' || :query || '%' OR
                  COALESCE(c.name, '') LIKE '%' || :query || '%' COLLATE NOCASE
              )) OR
              (:searchField = 'TITLE' AND t.title LIKE '%' || :query || '%' COLLATE NOCASE) OR
              (:searchField = 'NOTE' AND COALESCE(t.note, '') LIKE '%' || :query || '%' COLLATE NOCASE) OR
              (:searchField = 'AMOUNT' AND (
                  CAST(CAST(t.amount AS INTEGER) AS TEXT) LIKE '%' || :query || '%' OR
                  CAST(t.amount AS TEXT) LIKE '%' || :query || '%'
              )) OR
              (:searchField = 'CATEGORY' AND COALESCE(c.name, '') LIKE '%' || :query || '%' COLLATE NOCASE)
          )
        ORDER BY
            CASE WHEN :sortBy = 'DATE' AND :sortDesc = 1 THEN t.date END DESC,
            CASE WHEN :sortBy = 'DATE' AND :sortDesc = 0 THEN t.date END ASC,
            CASE WHEN :sortBy = 'DATE' AND :sortDesc = 1 THEN COALESCE(t.time, '') END DESC,
            CASE WHEN :sortBy = 'DATE' AND :sortDesc = 0 THEN COALESCE(t.time, '') END ASC,
            CASE WHEN :sortBy = 'AMOUNT' AND :sortDesc = 1 THEN t.amount END DESC,
            CASE WHEN :sortBy = 'AMOUNT' AND :sortDesc = 0 THEN t.amount END ASC,
            CASE WHEN :sortBy = 'TITLE' AND :sortDesc = 1 THEN LOWER(t.title) END DESC,
            CASE WHEN :sortBy = 'TITLE' AND :sortDesc = 0 THEN LOWER(t.title) END ASC,
            t.createdAt DESC
        """
    )
    fun searchTransactions(
        query: String,
        searchField: String,
        type: String?,
        excludeLoans: Int,
        startDate: String?,
        endDate: String?,
        sortBy: String,
        sortDesc: Int
    ): Flow<List<Transaction>>

    @Upsert
    suspend fun upsertTransaction(transaction: Transaction)

    @Upsert
    suspend fun upsertTransactions(transactions: List<Transaction>)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteTransactionById(id: String)

    @Delete
    suspend fun deleteTransactions(transactions: List<Transaction>)

    @Query("DELETE FROM transactions WHERE loanId = :loanId")
    suspend fun deleteTransactionsByLoanId(loanId: String)

    @Query("UPDATE transactions SET categoryId = :newCategoryId, updatedAt = :now WHERE categoryId = :oldCategoryId")
    suspend fun remapCategory(oldCategoryId: String, newCategoryId: String?, now: Long)

    @Query(
        """
        UPDATE transactions
        SET loanId = NULL,
            title = title || ' (Deleted Loan: ' || :deletedLoanName || ')',
            updatedAt = :now
        WHERE loanId = :loanId
        """
    )
    suspend fun unlinkLoanTransactions(loanId: String, deletedLoanName: String, now: Long)

    @Query(
        """
        UPDATE transactions
        SET transferTargetAccountId = NULL,
            transactionType = 'EXPENSE',
            categoryId = COALESCE(categoryId, :fallbackCategoryId),
            updatedAt = :now
        WHERE transferTargetAccountId = :deletedAccountId
          AND transactionType = 'TRANSFER'
        """
    )
    suspend fun convertOrphanedTargetTransfersToExpense(
        deletedAccountId: String,
        fallbackCategoryId: String?,
        now: Long
    )

    @Query("UPDATE transactions SET accountId = NULL, updatedAt = :now WHERE accountId = :deletedAccountId")
    suspend fun unlinkSourceAccount(deletedAccountId: String, now: Long)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets ORDER BY period ASC, limitAmount DESC")
    fun getAllBudgets(): Flow<List<Budget>>

    @RoomTransaction
    @Query("SELECT * FROM budgets ORDER BY period ASC, limitAmount DESC")
    fun getAllBudgetsWithCategory(): Flow<List<BudgetWithCategory>>

    @Query("SELECT * FROM budgets")
    suspend fun getAllBudgetsOneShot(): List<Budget>

    @Query("SELECT * FROM budgets WHERE categoryId = :categoryId AND period = :period LIMIT 1")
    suspend fun getBudgetByCategoryAndPeriod(categoryId: String, period: BudgetPeriod): Budget?

    @Upsert
    suspend fun upsertBudget(budget: Budget)

    @Upsert
    suspend fun upsertBudgets(budgets: List<Budget>)

    @Delete
    suspend fun deleteBudget(budget: Budget)

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteBudgetById(id: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAllBudgets()
}

@Dao
interface RecurringDao {
    @Query("SELECT * FROM recurring_configs ORDER BY nextDueDate ASC, title ASC")
    fun getAllRecurringConfigs(): Flow<List<RecurringConfig>>

    @RoomTransaction
    @Query("SELECT * FROM recurring_configs ORDER BY nextDueDate ASC, title ASC")
    fun getAllRecurringConfigsWithDetails(): Flow<List<RecurringConfigWithDetails>>

    @Query("SELECT * FROM recurring_configs ORDER BY nextDueDate ASC, title ASC")
    suspend fun getAllRecurringConfigsOneShot(): List<RecurringConfig>

    @Query("SELECT * FROM recurring_configs WHERE isActive = 1 AND nextDueDate <= :today ORDER BY nextDueDate ASC")
    suspend fun getActiveDueConfigs(today: String): List<RecurringConfig>

    @Upsert
    suspend fun upsertRecurringConfig(config: RecurringConfig)

    @Upsert
    suspend fun upsertRecurringConfigs(configs: List<RecurringConfig>)

    @Update
    suspend fun updateRecurringConfig(config: RecurringConfig)

    @Update
    suspend fun updateRecurringConfigs(configs: List<RecurringConfig>)

    @Query("DELETE FROM recurring_configs WHERE id = :id")
    suspend fun deleteRecurringConfigById(id: String)

    @Query("UPDATE recurring_configs SET categoryId = :newCategoryId WHERE categoryId = :oldCategoryId")
    suspend fun remapCategory(oldCategoryId: String, newCategoryId: String?)

    @Query(
        """
        UPDATE recurring_configs
        SET isActive = 0
        WHERE transactionType = 'TRANSFER'
          AND (accountId = :deletedAccountId OR transferTargetAccountId = :deletedAccountId)
        """
    )
    suspend fun deactivateBrokenTransfersForAccount(deletedAccountId: String)

    @Query("DELETE FROM recurring_configs")
    suspend fun clearAll()
}

@Dao
interface SettingDao {
    @Query("SELECT value FROM settings WHERE key = :key")
    fun getSettingFlow(key: String): Flow<String?>

    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun getSetting(key: String): String?

    @Query("SELECT * FROM settings")
    suspend fun getAllSettingsOneShot(): List<Setting>

    @Upsert
    suspend fun upsertSetting(setting: Setting)

    @Upsert
    suspend fun upsertSettings(settings: List<Setting>)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun getAllCategories(): Flow<List<Category>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllCategoriesOneShot(): List<Category>

    @RoomTransaction
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun getAllCategoriesWithBudgets(): Flow<List<CategoryWithBudgets>>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getCategoryById(id: String): Category?

    @Query("SELECT * FROM categories WHERE systemKey = :systemKey LIMIT 1")
    suspend fun getCategoryBySystemKey(systemKey: String): Category?

    @Query("SELECT * FROM categories WHERE name = :name LIMIT 1")
    suspend fun getCategoryByName(name: String): Category?

    @Query("SELECT MAX(sortOrder) FROM categories")
    suspend fun getMaxSortOrder(): Int?

    @Upsert
    suspend fun upsertCategory(category: Category)

    @Upsert
    suspend fun upsertCategories(categories: List<Category>)

    @Query("UPDATE categories SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int)

    @Delete
    suspend fun deleteCategory(category: Category)

    @Query("DELETE FROM categories")
    suspend fun clearAll()
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllAccountsOneShot(): List<Account>

    @RoomTransaction
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    fun getAllAccountsWithFeeConfigs(): Flow<List<AccountWithFeeConfigs>>

    @RoomTransaction
    @Query("SELECT * FROM accounts ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllAccountsWithFeeConfigsOneShot(): List<AccountWithFeeConfigs>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: String): Account?

    @RoomTransaction
    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountWithFeeConfigsById(id: String): AccountWithFeeConfigs?

    @Query(
        """
        SELECT a.id AS accountId,
               ROUND(
                   a.initialBalance + COALESCE(SUM(
                       CASE
                           WHEN t.transactionType = 'INCOME' AND t.accountId = a.id THEN (t.amount - t.feeAmount)
                           WHEN t.transactionType = 'EXPENSE' AND t.accountId = a.id THEN -(t.amount + t.feeAmount)
                           WHEN t.transactionType = 'TRANSFER' AND t.accountId = a.id AND t.transferTargetAccountId = a.id THEN -t.feeAmount
                           WHEN t.transactionType = 'TRANSFER' AND t.accountId = a.id THEN -(t.amount + t.feeAmount)
                           WHEN t.transactionType = 'TRANSFER' AND t.transferTargetAccountId = a.id THEN t.amount
                           ELSE 0.0
                       END
                   ), 0.0),
                   2
               ) AS balance
        FROM accounts a
        LEFT JOIN transactions t ON (t.accountId = a.id OR t.transferTargetAccountId = a.id)
        GROUP BY a.id
        """
    )
    fun getAccountBalances(): Flow<List<AccountBalanceRow>>

    @Query(
        """
        SELECT a.id AS accountId,
               ROUND(
                   a.initialBalance + COALESCE(SUM(
                       CASE
                           WHEN t.transactionType = 'INCOME' AND t.accountId = a.id THEN (t.amount - t.feeAmount)
                           WHEN t.transactionType = 'EXPENSE' AND t.accountId = a.id THEN -(t.amount + t.feeAmount)
                           WHEN t.transactionType = 'TRANSFER' AND t.accountId = a.id AND t.transferTargetAccountId = a.id THEN -t.feeAmount
                           WHEN t.transactionType = 'TRANSFER' AND t.accountId = a.id THEN -(t.amount + t.feeAmount)
                           WHEN t.transactionType = 'TRANSFER' AND t.transferTargetAccountId = a.id THEN t.amount
                           ELSE 0.0
                       END
                   ), 0.0),
                   2
               ) AS balance
        FROM accounts a
        LEFT JOIN transactions t
          ON (t.accountId = a.id OR t.transferTargetAccountId = a.id)
         AND t.date <= :endDate
        GROUP BY a.id
        """
    )
    fun getAccountBalancesUpToDate(endDate: String): Flow<List<AccountBalanceRow>>

    @Upsert
    suspend fun upsertAccount(account: Account)

    @Upsert
    suspend fun upsertAccounts(accounts: List<Account>)

    @Query("UPDATE accounts SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateSortOrder(id: String, sortOrder: Int)

    @Delete
    suspend fun deleteAccount(account: Account)

    @Query("DELETE FROM accounts")
    suspend fun clearAll()
}

@Dao
interface AccountFeeConfigDao {
    @Query("SELECT * FROM account_fee_configs ORDER BY sortOrder ASC, name ASC")
    fun getAllFeeConfigs(): Flow<List<AccountFeeConfig>>

    @Query("SELECT * FROM account_fee_configs ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllFeeConfigsOneShot(): List<AccountFeeConfig>

    @Query("SELECT * FROM account_fee_configs WHERE accountId = :accountId ORDER BY sortOrder ASC, name ASC")
    suspend fun getFeeConfigsByAccountId(accountId: String): List<AccountFeeConfig>

    @Upsert
    suspend fun upsertFeeConfig(config: AccountFeeConfig)

    @Upsert
    suspend fun upsertFeeConfigs(configs: List<AccountFeeConfig>)

    @Delete
    suspend fun deleteFeeConfig(config: AccountFeeConfig)

    @Query("DELETE FROM account_fee_configs WHERE accountId = :accountId AND id NOT IN (:keepIds)")
    suspend fun deleteFeeConfigsNotIn(accountId: String, keepIds: List<String>)

    @Query("DELETE FROM account_fee_configs WHERE accountId = :accountId")
    suspend fun deleteAllForAccount(accountId: String)

    @Query("DELETE FROM account_fee_configs")
    suspend fun clearAll()
}

@Dao
interface LoanDao {
    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    fun getAllLoans(): Flow<List<Loan>>

    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    suspend fun getAllLoansOneShot(): List<Loan>

    @RoomTransaction
    @Query("SELECT * FROM loans ORDER BY createdAt DESC")
    fun getAllLoansWithTransactions(): Flow<List<LoanWithTransactions>>

    @RoomTransaction
    @Query("SELECT * FROM loans WHERE id = :id")
    suspend fun getLoanWithTransactionsById(id: String): LoanWithTransactions?

    @Upsert
    suspend fun upsertLoan(loan: Loan)

    @Upsert
    suspend fun upsertLoans(loans: List<Loan>)

    @Delete
    suspend fun deleteLoan(loan: Loan)

    @Query("DELETE FROM loans")
    suspend fun clearAll()
}
