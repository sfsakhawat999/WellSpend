package com.h2.wellspend.data

import androidx.compose.ui.graphics.toArgb
import androidx.room.withTransaction
import com.h2.wellspend.ui.getSystemCategoryColor
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.util.UUID
import kotlin.math.abs

class WellSpendRepository(private val database: AppDatabase) {

    private val recurringMutex = Mutex()

    val transactions: Flow<List<Transaction>> = database.transactionDao().getAllTransactions()
    val transactionsWithDetails: Flow<List<TransactionWithDetails>> =
        database.transactionDao().getAllTransactionsWithDetails()
    val budgets: Flow<List<Budget>> = database.budgetDao().getAllBudgets()
    val budgetsWithCategory: Flow<List<BudgetWithCategory>> =
        database.budgetDao().getAllBudgetsWithCategory()
    val recurringConfigs: Flow<List<RecurringConfig>> = database.recurringDao().getAllRecurringConfigs()
    val recurringConfigsWithDetails: Flow<List<RecurringConfigWithDetails>> =
        database.recurringDao().getAllRecurringConfigsWithDetails()
    val accounts: Flow<List<Account>> = database.accountDao().getAllAccounts()
    val accountsWithFeeConfigs: Flow<List<AccountWithFeeConfigs>> =
        database.accountDao().getAllAccountsWithFeeConfigs()
    val accountBalances: Flow<Map<String, Double>> =
        database.accountDao().getAccountBalances().map { rows ->
            rows.associate { it.accountId to it.balance }
        }
    val loans: Flow<List<Loan>> = database.loanDao().getAllLoans()
    val loansWithTransactions: Flow<List<LoanWithTransactions>> =
        database.loanDao().getAllLoansWithTransactions()
    val sortedCategories: Flow<List<Category>> = database.categoryDao().getAllCategories()
    val categoriesWithBudgets: Flow<List<CategoryWithBudgets>> =
        database.categoryDao().getAllCategoriesWithBudgets()

    // Settings Flows
    val currency: Flow<String?> = database.settingDao().getSettingFlow("currency")
    val themeMode: Flow<String?> = database.settingDao().getSettingFlow("theme_mode")
    val dynamicColor: Flow<String?> = database.settingDao().getSettingFlow("dynamic_color")
    val excludeLoanTransactions: Flow<String?> = database.settingDao().getSettingFlow("exclude_loan_transactions")
    val onboardingCompleted: Flow<String?> = database.settingDao().getSettingFlow("onboarding_completed")
    val showAccountsOnHomepage: Flow<String?> = database.settingDao().getSettingFlow("show_accounts_on_homepage")
    val showLoansOnHomepage: Flow<String?> = database.settingDao().getSettingFlow("show_loans_on_homepage")
    val groupIncomeByAccount: Flow<String?> = database.settingDao().getSettingFlow("group_income_by_account")
    val startOfWeek: Flow<String?> = database.settingDao().getSettingFlow("start_of_week")

    // Startup Snapshot (non-blocking suspend helper replacing runBlocking in MainActivity)
    data class StartupSettings(
        val themeMode: String,
        val dynamicColor: Boolean,
        val onboardingCompleted: Boolean
    )

    suspend fun loadStartupSettings(): StartupSettings {
        val settingDao = database.settingDao()
        val theme = settingDao.getSetting("theme_mode") ?: "SYSTEM"
        val dynamic = settingDao.getSetting("dynamic_color")?.toBoolean() ?: true
        var onboarding = settingDao.getSetting("onboarding_completed")?.toBoolean() ?: false
        if (!onboarding) {
            val existingAccounts = database.accountDao().getAllAccountsOneShot()
            if (existingAccounts.isNotEmpty()) {
                onboarding = true
                settingDao.upsertSetting(Setting("onboarding_completed", "true"))
            }
        }
        return StartupSettings(theme, dynamic, onboarding)
    }

    // Balance & Range Queries
    fun getAccountBalancesUpToDate(endDate: String): Flow<Map<String, Double>> =
        database.accountDao().getAccountBalancesUpToDate(endDate).map { rows ->
            rows.associate { it.accountId to it.balance }
        }

    fun searchTransactions(
        query: String,
        searchField: String,
        type: TransactionType?,
        excludeLoans: Boolean,
        startDate: LocalDate?,
        endDate: LocalDate?,
        sortBy: String,
        sortDesc: Boolean
    ): Flow<List<Transaction>> = database.transactionDao().searchTransactions(
        query = query.trim(),
        searchField = searchField,
        type = type?.name,
        excludeLoans = if (excludeLoans) 1 else 0,
        startDate = startDate?.toString(),
        endDate = endDate?.toString(),
        sortBy = sortBy,
        sortDesc = if (sortDesc) 1 else 0
    )

    // Transactions
    suspend fun addTransaction(
        transaction: Transaction,
        recurringConfig: RecurringConfig? = null
    ) {
        database.withTransaction {
            // Insert parent RecurringConfig first so FK transactions.recurringConfigId is satisfied
            if (recurringConfig != null) {
                database.recurringDao().upsertRecurringConfig(sanitizeRecurringConfig(recurringConfig))
            }
            val sanitized = sanitizeTransaction(transaction)
            database.transactionDao().upsertTransaction(sanitized)
        }
    }

    suspend fun updateTransaction(transaction: Transaction) {
        database.withTransaction {
            val existing = database.transactionDao().getTransactionById(transaction.id)
            val preserved = transaction.copy(
                createdAt = existing?.createdAt ?: transaction.createdAt,
                updatedAt = System.currentTimeMillis()
            )
            database.transactionDao().upsertTransaction(sanitizeTransaction(preserved))
        }
    }

    suspend fun deleteTransaction(id: String) {
        database.withTransaction {
            val existing = database.transactionDao().getTransactionById(id) ?: return@withTransaction
            if (!existing.isDeletable) return@withTransaction
            database.transactionDao().deleteTransactionById(id)
        }
    }

    // Accounts & Fee Configs
    suspend fun saveAccountWithFeeConfigs(
        account: Account,
        feeConfigs: List<AccountFeeConfig>,
        balanceAdjustment: Double? = null
    ) {
        database.withTransaction {
            val existing = database.accountDao().getAccountById(account.id)
            val resolvedSortOrder = existing?.sortOrder
                ?: if (account.sortOrder > 0) account.sortOrder else database.accountDao().getAllAccountsOneShot().size
            val cleanAccount = account.copy(
                name = account.name.trim(),
                initialBalance = MoneyUtils.round(account.initialBalance),
                sortOrder = resolvedSortOrder
            )
            database.accountDao().upsertAccount(cleanAccount)

            // Sync normalized account_fee_configs cleanly without cascading deletes to existing valid IDs
            val dedupedFees = mutableListOf<AccountFeeConfig>()
            val seenNames = mutableSetOf<String>()
            feeConfigs.forEachIndexed { idx, fc ->
                val trimmedName = fc.name.trim()
                if (trimmedName.isNotEmpty() && seenNames.add(trimmedName.lowercase())) {
                    dedupedFees.add(
                        fc.copy(
                            accountId = cleanAccount.id,
                            name = trimmedName,
                            sortOrder = idx
                        )
                    )
                }
            }
            if (dedupedFees.isEmpty()) {
                database.accountFeeConfigDao().deleteAllForAccount(cleanAccount.id)
            } else {
                database.accountFeeConfigDao().deleteFeeConfigsNotIn(
                    cleanAccount.id,
                    dedupedFees.map { it.id }
                )
                database.accountFeeConfigDao().upsertFeeConfigs(dedupedFees)
            }

            if (balanceAdjustment != null && abs(balanceAdjustment) > 0.009) {
                val adjAmount = MoneyUtils.round(abs(balanceAdjustment))
                val txType = if (balanceAdjustment > 0) TransactionType.INCOME else TransactionType.EXPENSE
                val now = System.currentTimeMillis()
                ensureSystemCategoryExists(SystemCategory.BalanceAdjustment)
                database.transactionDao().upsertTransaction(
                    Transaction(
                        amount = adjAmount,
                        categoryId = SystemCategory.BalanceAdjustment.name,
                        title = "Balance Adjustment: ${cleanAccount.name}",
                        date = LocalDate.now().toString(),
                        time = null,
                        createdAt = now,
                        updatedAt = now,
                        transactionType = txType,
                        kind = TransactionKind.BALANCE_ADJUSTMENT,
                        accountId = cleanAccount.id,
                        feeAmount = 0.0
                    )
                )
            }
        }
    }

    suspend fun deleteAccount(account: Account) {
        database.withTransaction {
            val now = System.currentTimeMillis()
            ensureSystemCategoryExists(SystemCategory.Others)
            // 1. Transfers targeting this account become EXPENSE on the source account
            database.transactionDao().convertOrphanedTargetTransfersToExpense(
                deletedAccountId = account.id,
                fallbackCategoryId = SystemCategory.Others.name,
                now = now
            )
            // 2. Unlink all source references (preserves Expenses, Incomes, AND Loans safely!)
            database.transactionDao().unlinkSourceAccount(account.id, now)
            // 3. Pause recurring transfers that depended on this account
            database.recurringDao().deactivateBrokenTransfersForAccount(account.id)
            // 4. Delete account (FK CASCADE deletes account_fee_configs; FK SET NULL clears remaining recurring refs)
            database.accountDao().deleteAccount(account)
        }
    }

    suspend fun reorderAccounts(accounts: List<Account>) {
        database.withTransaction {
            accounts.forEachIndexed { index, account ->
                database.accountDao().updateSortOrder(account.id, index)
            }
        }
    }

    // Loans
    suspend fun addLoanWithInitialTransaction(
        name: String,
        amount: Double,
        type: LoanType,
        description: String?,
        accountId: String?,
        feeAmount: Double,
        feeConfigId: String?,
        feeConfigName: String?,
        date: LocalDate,
        excludeFromSummary: Boolean
    ) {
        database.withTransaction {
            ensureSystemCategoryExists(SystemCategory.Loan)
            val loanId = UUID.randomUUID().toString()
            val cleanName = name.trim()
            val createdAtMillis = date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            val now = System.currentTimeMillis()

            val loan = Loan(
                id = loanId,
                name = cleanName,
                type = type,
                description = description?.trim()?.takeIf { it.isNotEmpty() },
                createdAt = createdAtMillis,
                excludeFromSummary = excludeFromSummary
            )
            database.loanDao().upsertLoan(loan)

            val txType = if (type == LoanType.LEND) TransactionType.EXPENSE else TransactionType.INCOME
            val cleanFee = MoneyUtils.round(feeAmount)
            val initialTxn = Transaction(
                amount = MoneyUtils.round(amount),
                categoryId = SystemCategory.Loan.name,
                title = "New Loan: $cleanName",
                date = date.toString(),
                time = null,
                createdAt = now,
                updatedAt = now,
                transactionType = txType,
                kind = TransactionKind.LOAN_INITIAL,
                accountId = accountId,
                feeAmount = cleanFee,
                feeConfigId = if (cleanFee > 0.0) feeConfigId else null,
                feeConfigName = if (cleanFee > 0.0) cleanFeeName(feeConfigName) else null,
                loanId = loanId
            )
            database.transactionDao().upsertTransaction(initialTxn)
        }
    }

    suspend fun updateLoan(loan: Loan) {
        database.withTransaction {
            val cleanLoan = loan.copy(
                name = loan.name.trim(),
                description = loan.description?.trim()?.takeIf { it.isNotEmpty() }
            )
            val existing = database.loanDao().getLoanWithTransactionsById(cleanLoan.id)
            database.loanDao().upsertLoan(cleanLoan)

            // Keep auto-generated loan transaction titles in sync when loan is renamed
            if (existing != null && existing.loan.name != cleanLoan.name) {
                val oldName = existing.loan.name
                val now = System.currentTimeMillis()
                val renamedTxns = existing.transactions.mapNotNull { txn ->
                    val newTitle = when (txn.title) {
                        "New Loan: $oldName" -> "New Loan: ${cleanLoan.name}"
                        "Loan Payment: $oldName" -> "Loan Payment: ${cleanLoan.name}"
                        "Loan Increase: $oldName" -> "Loan Increase: ${cleanLoan.name}"
                        else -> null
                    }
                    newTitle?.let { txn.copy(title = it, updatedAt = now) }
                }
                if (renamedTxns.isNotEmpty()) {
                    database.transactionDao().upsertTransactions(renamedTxns)
                }
            }
        }
    }

    suspend fun addLoanTransaction(
        loanId: String,
        loanName: String,
        amount: Double,
        isPayment: Boolean,
        accountId: String?,
        loanType: LoanType,
        feeAmount: Double,
        feeConfigId: String?,
        feeConfigName: String?,
        date: LocalDate,
        note: String?
    ) {
        database.withTransaction {
            ensureSystemCategoryExists(SystemCategory.Loan)
            val txType = if (loanType == LoanType.LEND) {
                if (isPayment) TransactionType.INCOME else TransactionType.EXPENSE
            } else {
                if (isPayment) TransactionType.EXPENSE else TransactionType.INCOME
            }
            val kind = if (isPayment) TransactionKind.LOAN_REPAYMENT else TransactionKind.LOAN_INCREASE
            val title = if (isPayment) "Loan Payment: $loanName" else "Loan Increase: $loanName"
            val cleanFee = MoneyUtils.round(feeAmount)
            val now = System.currentTimeMillis()

            val txn = Transaction(
                amount = MoneyUtils.round(amount),
                categoryId = SystemCategory.Loan.name,
                title = title,
                note = note?.trim()?.takeIf { it.isNotEmpty() },
                date = date.toString(),
                time = null,
                createdAt = now,
                updatedAt = now,
                transactionType = txType,
                kind = kind,
                accountId = accountId,
                feeAmount = cleanFee,
                feeConfigId = if (cleanFee > 0.0) feeConfigId else null,
                feeConfigName = if (cleanFee > 0.0) cleanFeeName(feeConfigName) else null,
                loanId = loanId
            )
            database.transactionDao().upsertTransaction(txn)
        }
    }

    suspend fun deleteLoan(loan: Loan, deleteTransactions: Boolean) {
        database.withTransaction {
            if (deleteTransactions) {
                database.transactionDao().deleteTransactionsByLoanId(loan.id)
            } else {
                database.transactionDao().unlinkLoanTransactions(loan.id, loan.name, System.currentTimeMillis())
            }
            database.loanDao().deleteLoan(loan)
        }
    }

    // Categories
    suspend fun ensureCategoriesInitialized() {
        database.withTransaction {
            val existing = database.categoryDao().getAllCategoriesOneShot()
            val existingIds = existing.map { it.id }.toSet()
            val existingKeys = existing.mapNotNull { it.systemKey }.toSet()
            var nextSort = (database.categoryDao().getMaxSortOrder() ?: -1) + 1

            val missingSystemCategories = SystemCategory.INTERNAL_CATEGORIES.filter { sysCat ->
                !existingIds.contains(sysCat.name) && !existingKeys.contains(sysCat.name)
            }.map { sysCat ->
                Category(
                    id = sysCat.name,
                    name = sysCat.name,
                    iconName = sysCat.name,
                    color = getSystemCategoryColor(sysCat).toArgb().toLong(),
                    isSystem = true,
                    systemKey = sysCat.name,
                    sortOrder = nextSort++
                )
            }
            if (missingSystemCategories.isNotEmpty()) {
                database.categoryDao().upsertCategories(missingSystemCategories)
            }
        }
    }

    private suspend fun ensureSystemCategoryExists(sysCat: SystemCategory) {
        if (database.categoryDao().getCategoryById(sysCat.name) == null) {
            val nextSort = (database.categoryDao().getMaxSortOrder() ?: -1) + 1
            database.categoryDao().upsertCategory(
                Category(
                    id = sysCat.name,
                    name = sysCat.name,
                    iconName = sysCat.name,
                    color = getSystemCategoryColor(sysCat).toArgb().toLong(),
                    isSystem = true,
                    systemKey = sysCat.name,
                    sortOrder = nextSort
                )
            )
        }
    }

    suspend fun upsertCategory(category: Category): Boolean {
        return database.withTransaction {
            val trimmedName = category.name.trim()
            if (trimmedName.isEmpty()) return@withTransaction false

            val existing = database.categoryDao().getCategoryById(category.id)
            // Enforce immutable identity & name on internal system categories
            val sanitized = if (existing != null && existing.isInternalSystem) {
                existing.copy(
                    iconName = category.iconName.ifBlank { existing.iconName },
                    color = category.color
                )
            } else {
                // Check case-insensitive duplicate name against other categories
                val duplicate = database.categoryDao().getCategoryByName(trimmedName)
                if (duplicate != null && duplicate.id != category.id) {
                    return@withTransaction false
                }
                val sortOrder = existing?.sortOrder
                    ?: ((database.categoryDao().getMaxSortOrder() ?: -1) + 1)
                category.copy(
                    name = trimmedName,
                    isSystem = false,
                    systemKey = null,
                    sortOrder = sortOrder
                )
            }
            database.categoryDao().upsertCategory(sanitized)
            true
        }
    }

    suspend fun addCategories(categories: List<Category>) {
        database.withTransaction {
            var nextSort = (database.categoryDao().getMaxSortOrder() ?: -1) + 1
            categories.forEach { cat ->
                val trimmed = cat.name.trim()
                if (trimmed.isNotEmpty() && database.categoryDao().getCategoryByName(trimmed) == null) {
                    database.categoryDao().upsertCategory(
                        cat.copy(
                            name = trimmed,
                            isSystem = false,
                            systemKey = null,
                            sortOrder = nextSort++
                        )
                    )
                }
            }
        }
    }

    suspend fun deleteCategory(category: Category) {
        if (category.isInternalSystem) return
        database.withTransaction {
            ensureSystemCategoryExists(SystemCategory.Others)
            val now = System.currentTimeMillis()
            // Remap existing expenses & recurring configs to "Others" instead of leaving dangling refs
            database.transactionDao().remapCategory(category.id, SystemCategory.Others.name, now)
            database.recurringDao().remapCategory(category.id, SystemCategory.Others.name)
            // FK CASCADE deletes associated Budget automatically
            database.categoryDao().deleteCategory(category)
        }
    }

    suspend fun updateCategoryOrder(reorderedCategories: List<Category>, isSubset: Boolean = false) {
        database.withTransaction {
            if (!isSubset) {
                reorderedCategories.forEachIndexed { index, cat ->
                    database.categoryDao().updateSortOrder(cat.id, index)
                }
            } else {
                // Keep non-included (system) categories ordered cleanly after user categories without index collision
                val allExisting = database.categoryDao().getAllCategoriesOneShot()
                val reorderedIds = reorderedCategories.map { it.id }.toSet()
                val remaining = allExisting.filter { !reorderedIds.contains(it.id) }
                val combined = reorderedCategories + remaining
                combined.forEachIndexed { index, cat ->
                    database.categoryDao().updateSortOrder(cat.id, index)
                }
            }
        }
    }

    // Budgets (1:N per category, unique per (categoryId, period))
    suspend fun upsertBudget(budget: Budget): Boolean {
        return database.withTransaction {
            val roundedLimit = MoneyUtils.round(budget.limitAmount)
            if (roundedLimit <= 0.0) return@withTransaction false
            val conflict = database.budgetDao().getBudgetByCategoryAndPeriod(budget.categoryId, budget.period)
            if (conflict != null && conflict.id != budget.id) {
                return@withTransaction false
            }
            database.budgetDao().upsertBudget(budget.copy(limitAmount = roundedLimit))
            true
        }
    }

    suspend fun deleteBudget(id: String) {
        database.budgetDao().deleteBudgetById(id)
    }

    // Recurring Configs
    suspend fun upsertRecurringConfig(config: RecurringConfig) {
        database.recurringDao().upsertRecurringConfig(sanitizeRecurringConfig(config))
    }

    suspend fun setRecurringConfigActive(config: RecurringConfig, isActive: Boolean) {
        database.recurringDao().updateRecurringConfig(config.copy(isActive = isActive))
    }

    suspend fun deleteRecurringConfig(id: String) {
        database.recurringDao().deleteRecurringConfigById(id)
    }

    suspend fun processDueRecurringConfigs(today: LocalDate = LocalDate.now()) {
        recurringMutex.withLock {
            database.withTransaction {
                val dueConfigs = database.recurringDao().getActiveDueConfigs(today.toString())
                if (dueConfigs.isEmpty()) return@withTransaction

                val newTransactions = mutableListOf<Transaction>()
                val updatedConfigs = mutableListOf<RecurringConfig>()
                val nowMillis = System.currentTimeMillis()

                dueConfigs.forEach { config ->
                    // Skip broken transfer rules missing either account
                    if (config.transactionType == TransactionType.TRANSFER &&
                        (config.accountId == null || config.transferTargetAccountId == null)
                    ) {
                        updatedConfigs.add(config.copy(isActive = false))
                        return@forEach
                    }

                    var nextDate = try {
                        LocalDate.parse(config.nextDueDate.take(10))
                    } catch (_: Exception) {
                        return@forEach
                    }
                    var changed = false
                    var offsetMs = 0L

                    while (!nextDate.isAfter(today)) {
                        changed = true
                        val txTime = nowMillis + offsetMs++
                        newTransactions.add(
                            Transaction(
                                id = UUID.randomUUID().toString(),
                                amount = MoneyUtils.round(config.amount),
                                categoryId = if (config.transactionType == TransactionType.EXPENSE) {
                                    config.categoryId ?: SystemCategory.Others.name
                                } else null,
                                title = config.title,
                                note = config.note,
                                date = nextDate.toString(),
                                time = null,
                                createdAt = txTime,
                                updatedAt = txTime,
                                transactionType = config.transactionType,
                                kind = TransactionKind.RECURRING_GENERATED,
                                accountId = config.accountId,
                                transferTargetAccountId = config.transferTargetAccountId,
                                feeAmount = MoneyUtils.round(config.feeAmount),
                                feeConfigId = config.feeConfigId,
                                feeConfigName = config.feeConfigName,
                                recurringConfigId = config.id
                            )
                        )
                        nextDate = when (config.frequency) {
                            RecurringFrequency.WEEKLY -> nextDate.plusWeeks(1)
                            RecurringFrequency.MONTHLY -> nextDate.plusMonths(1)
                        }
                    }

                    if (changed) {
                        updatedConfigs.add(config.copy(nextDueDate = nextDate.toString()))
                    }
                }

                if (newTransactions.isNotEmpty()) {
                    database.transactionDao().upsertTransactions(newTransactions)
                }
                if (updatedConfigs.isNotEmpty()) {
                    database.recurringDao().updateRecurringConfigs(updatedConfigs)
                }
            }
        }
    }

    // Settings
    suspend fun setCurrency(symbol: String) = database.settingDao().upsertSetting(Setting("currency", symbol))
    suspend fun setThemeMode(mode: String) = database.settingDao().upsertSetting(Setting("theme_mode", mode))
    suspend fun setDynamicColor(enabled: Boolean) = database.settingDao().upsertSetting(Setting("dynamic_color", enabled.toString()))
    suspend fun setExcludeLoanTransactions(exclude: Boolean) = database.settingDao().upsertSetting(Setting("exclude_loan_transactions", exclude.toString()))
    suspend fun setOnboardingCompleted(completed: Boolean) = database.settingDao().upsertSetting(Setting("onboarding_completed", completed.toString()))
    suspend fun setShowAccountsOnHomepage(show: Boolean) = database.settingDao().upsertSetting(Setting("show_accounts_on_homepage", show.toString()))
    suspend fun setShowLoansOnHomepage(show: Boolean) = database.settingDao().upsertSetting(Setting("show_loans_on_homepage", show.toString()))
    suspend fun setGroupIncomeByAccount(group: Boolean) = database.settingDao().upsertSetting(Setting("group_income_by_account", group.toString()))
    suspend fun setStartOfWeek(day: String) = database.settingDao().upsertSetting(Setting("start_of_week", day))

    // Export / Import (Atomic & FK-ordered)
    suspend fun exportBackup(): BackupData {
        return database.withTransaction {
            BackupData(
                schemaVersion = BackupData.CURRENT_SCHEMA_VERSION,
                exportedAt = System.currentTimeMillis(),
                categories = database.categoryDao().getAllCategoriesOneShot(),
                accounts = database.accountDao().getAllAccountsOneShot(),
                accountFeeConfigs = database.accountFeeConfigDao().getAllFeeConfigsOneShot(),
                loans = database.loanDao().getAllLoansOneShot(),
                recurringConfigs = database.recurringDao().getAllRecurringConfigsOneShot(),
                transactions = database.transactionDao().getAllTransactionsOneShot(),
                budgets = database.budgetDao().getAllBudgetsOneShot(),
                settings = database.settingDao().getAllSettingsOneShot()
            )
        }
    }

    suspend fun restoreBackup(backup: BackupData) {
        database.withTransaction {
            val wasOnboarded = database.settingDao().getSetting("onboarding_completed")?.toBoolean() ?: false

            // Clear in reverse FK order
            database.budgetDao().deleteAllBudgets()
            database.transactionDao().clearAll()
            database.recurringDao().clearAll()
            database.loanDao().clearAll()
            database.accountFeeConfigDao().clearAll()
            database.accountDao().clearAll()
            database.categoryDao().clearAll()

            // Insert in FK dependency order
            database.categoryDao().upsertCategories(backup.categories)
            database.accountDao().upsertAccounts(backup.accounts)
            database.accountFeeConfigDao().upsertFeeConfigs(backup.accountFeeConfigs)
            database.loanDao().upsertLoans(backup.loans)
            database.recurringDao().upsertRecurringConfigs(backup.recurringConfigs)
            database.transactionDao().upsertTransactions(backup.transactions)
            database.budgetDao().upsertBudgets(backup.budgets)

            if (backup.settings.isNotEmpty()) {
                database.settingDao().upsertSettings(backup.settings)
            }
            if (wasOnboarded) {
                database.settingDao().upsertSetting(Setting("onboarding_completed", "true"))
            }
        }
    }

    private fun cleanFeeName(raw: String?): String? =
        raw?.trim()?.takeIf { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }

    private fun sanitizeTransaction(txn: Transaction): Transaction {
        val cleanFee = MoneyUtils.round(txn.feeAmount)
        return txn.copy(
            amount = MoneyUtils.round(txn.amount),
            categoryId = when (txn.kind) {
                TransactionKind.BALANCE_ADJUSTMENT -> SystemCategory.BalanceAdjustment.name
                TransactionKind.LOAN_INITIAL,
                TransactionKind.LOAN_INCREASE,
                TransactionKind.LOAN_REPAYMENT -> SystemCategory.Loan.name
                else -> if (txn.transactionType == TransactionType.EXPENSE) {
                    txn.categoryId ?: SystemCategory.Others.name
                } else {
                    null
                }
            },
            title = txn.title.trim(),
            note = txn.note?.trim()?.takeIf { it.isNotEmpty() },
            date = DateUtils.normalizeDate(txn.date),
            time = DateUtils.normalizeTime(txn.time),
            feeAmount = cleanFee,
            feeConfigId = if (cleanFee > 0.0) txn.feeConfigId else null,
            feeConfigName = if (cleanFee > 0.0) cleanFeeName(txn.feeConfigName) else null
        )
    }

    private fun sanitizeRecurringConfig(config: RecurringConfig): RecurringConfig {
        val cleanFee = MoneyUtils.round(config.feeAmount)
        return config.copy(
            amount = MoneyUtils.round(config.amount),
            categoryId = if (config.transactionType == TransactionType.EXPENSE) {
                config.categoryId ?: SystemCategory.Others.name
            } else {
                null
            },
            title = config.title.trim(),
            note = config.note?.trim()?.takeIf { it.isNotEmpty() },
            nextDueDate = DateUtils.normalizeDate(config.nextDueDate),
            feeAmount = cleanFee,
            feeConfigId = if (cleanFee > 0.0) config.feeConfigId else null,
            feeConfigName = if (cleanFee > 0.0) cleanFeeName(config.feeConfigName) else null
        )
    }
}
