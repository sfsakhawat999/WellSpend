package com.h2.wellspend

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonSyntaxException
import com.h2.wellspend.data.Account
import com.h2.wellspend.data.AccountFeeConfig
import com.h2.wellspend.data.AccountWithFeeConfigs
import com.h2.wellspend.data.BackupManager
import com.h2.wellspend.data.Budget
import com.h2.wellspend.data.BudgetWithCategory
import com.h2.wellspend.data.Category
import com.h2.wellspend.data.Loan
import com.h2.wellspend.data.LoanType
import com.h2.wellspend.data.LoanWithTransactions
import com.h2.wellspend.data.RecurringConfig
import com.h2.wellspend.data.RecurringConfigWithDetails
import com.h2.wellspend.data.RecurringFrequency
import com.h2.wellspend.data.SystemCategory
import com.h2.wellspend.data.Transaction
import com.h2.wellspend.data.TransactionKind
import com.h2.wellspend.data.TransactionType
import com.h2.wellspend.data.WellSpendRepository
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repository: WellSpendRepository
) : ViewModel() {

    sealed interface StartupState {
        data object Loading : StartupState
        data class Ready(
            val initialThemeMode: String,
            val initialDynamicColor: Boolean,
            val initialOnboardingCompleted: Boolean
        ) : StartupState
    }

    private val _startupState = MutableStateFlow<StartupState>(StartupState.Loading)
    val startupState: StateFlow<StartupState> = _startupState.asStateFlow()

    // Core Relational Flows
    val transactions: StateFlow<List<Transaction>> =
        repository.transactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgets: StateFlow<List<Budget>> =
        repository.budgets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val budgetsWithCategory: StateFlow<List<BudgetWithCategory>> =
        repository.budgetsWithCategory.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringConfigsWithDetails: StateFlow<List<RecurringConfigWithDetails>> =
        repository.recurringConfigsWithDetails.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountsWithFeeConfigs: StateFlow<List<AccountWithFeeConfigs>> =
        repository.accountsWithFeeConfigs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accounts: StateFlow<List<Account>> =
        repository.accounts.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountBalances: StateFlow<Map<String, Double>> =
        repository.accountBalances.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val loansWithTransactions: StateFlow<List<LoanWithTransactions>> =
        repository.loansWithTransactions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val loans: StateFlow<List<Loan>> =
        repository.loans.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalDue: StateFlow<Double> = loansWithTransactions
        .map { list ->
            MoneyUtils.sum(
                list.filter { it.loan.type == LoanType.LEND && !it.loan.excludeFromSummary }
                    .map { it.remainingBalance }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val debtAmount: StateFlow<Double> = loansWithTransactions
        .map { list ->
            MoneyUtils.sum(
                list.filter { it.loan.type == LoanType.BORROW && !it.loan.excludeFromSummary }
                    .map { it.remainingBalance }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // Categories with optimistic reorder support
    private val _optimisticCategoryOrder = MutableStateFlow<List<Category>?>(null)

    val categoryOrder: StateFlow<List<Category>> = combine(
        repository.sortedCategories,
        _optimisticCategoryOrder
    ) { repo, optimistic ->
        optimistic ?: repo
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Case-insensitive set of ALL existing category names to prevent duplicate name violations
    val existingCategoryNames: StateFlow<Set<String>> = repository.sortedCategories
        .map { cats -> cats.map { it.name.trim().lowercase() }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    // Search State (SQL-backed via TransactionDao.searchTransactions)
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    enum class SearchField {
        ALL, TITLE, NOTE, AMOUNT, CATEGORY
    }

    enum class SortOption {
        DATE, AMOUNT, TITLE
    }

    enum class SortOrder {
        ASC, DESC
    }

    data class SearchFilter(
        val type: TransactionType? = null,
        val startDate: LocalDate? = null,
        val endDate: LocalDate? = null,
        val searchField: SearchField = SearchField.ALL,
        val sortOption: SortOption = SortOption.DATE,
        val sortOrder: SortOrder = SortOrder.DESC,
        val excludeLoans: Boolean = false
    )

    private val _searchFilter = MutableStateFlow(SearchFilter())
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    val searchResults: StateFlow<List<Transaction>> = combine(
        _searchQuery,
        _searchFilter
    ) { query, filter -> query to filter }
        .flatMapLatest { (query, filter) ->
            val hasCriteria = query.isNotBlank() ||
                filter.type != null ||
                filter.startDate != null ||
                filter.endDate != null
            if (!hasCriteria) {
                flowOf(emptyList())
            } else {
                repository.searchTransactions(
                    query = query,
                    searchField = filter.searchField.name,
                    type = filter.type,
                    excludeLoans = filter.excludeLoans,
                    startDate = filter.startDate,
                    endDate = filter.endDate,
                    sortBy = filter.sortOption.name,
                    sortDesc = filter.sortOrder == SortOrder.DESC
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Settings StateFlows
    val currency: StateFlow<String> = repository.currency
        .map { it ?: "$" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "$")

    val themeMode: StateFlow<String> = repository.themeMode
        .map { it ?: "SYSTEM" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "SYSTEM")

    val dynamicColor: StateFlow<Boolean> = repository.dynamicColor
        .map { it?.toBoolean() ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val excludeLoanTransactions: StateFlow<Boolean> = repository.excludeLoanTransactions
        .map { it?.toBoolean() ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val onboardingCompleted: StateFlow<Boolean> = repository.onboardingCompleted
        .map { it?.toBoolean() ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showAccountsOnHomepage: StateFlow<Boolean> = repository.showAccountsOnHomepage
        .map { it?.toBoolean() ?: false }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showLoansOnHomepage: StateFlow<Boolean> = repository.showLoansOnHomepage
        .map { it?.toBoolean() ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val groupIncomeByAccount: StateFlow<Boolean> = repository.groupIncomeByAccount
        .map { it?.toBoolean() ?: true }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val startOfWeek: StateFlow<DayOfWeek> = repository.startOfWeek
        .map {
            try {
                if (it != null) DayOfWeek.valueOf(it) else DayOfWeek.MONDAY
            } catch (_: Exception) {
                DayOfWeek.MONDAY
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DayOfWeek.MONDAY)

    init {
        viewModelScope.launch {
            repository.ensureCategoriesInitialized()
            val startup = repository.loadStartupSettings()
            _startupState.value = StartupState.Ready(
                initialThemeMode = startup.themeMode,
                initialDynamicColor = startup.dynamicColor,
                initialOnboardingCompleted = startup.onboardingCompleted
            )
            repository.processDueRecurringConfigs()
        }

        // Clear optimistic category reorder once Room catches up
        viewModelScope.launch {
            combine(repository.sortedCategories, _optimisticCategoryOrder) { repo, opt ->
                repo to opt
            }.collect { (repo, opt) ->
                if (opt != null && repo.map { it.id } == opt.map { it.id }) {
                    _optimisticCategoryOrder.value = null
                }
            }
        }
    }

    fun getTotalBalanceUpToDate(endDate: LocalDate): Flow<Double> {
        return repository.getAccountBalancesUpToDate(endDate.toString()).map { balancesMap ->
            MoneyUtils.sum(balancesMap.values)
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    // Transactions
    fun addTransaction(
        amount: Double,
        title: String,
        category: Category?,
        date: String,
        time: String?,
        isRecurring: Boolean,
        frequency: RecurringFrequency,
        transactionType: TransactionType,
        accountId: String?,
        targetAccountId: String?,
        feeAmount: Double,
        feeConfigId: String?,
        feeConfigName: String?,
        note: String? = null
    ) {
        viewModelScope.launch {
            val normalizedDate = DateUtils.normalizeDate(date)
            val normalizedTime = DateUtils.normalizeTime(time)
            val categoryId = if (transactionType == TransactionType.EXPENSE) {
                category?.id ?: SystemCategory.Others.name
            } else {
                null
            }
            val now = System.currentTimeMillis()
            val recurringConfig = if (isRecurring) {
                val startDate = LocalDate.parse(normalizedDate)
                val nextDate = when (frequency) {
                    RecurringFrequency.WEEKLY -> startDate.plusWeeks(1)
                    RecurringFrequency.MONTHLY -> startDate.plusMonths(1)
                }
                RecurringConfig(
                    id = UUID.randomUUID().toString(),
                    amount = amount,
                    categoryId = categoryId,
                    title = title,
                    note = note,
                    frequency = frequency,
                    nextDueDate = nextDate.toString(),
                    transactionType = transactionType,
                    accountId = accountId,
                    transferTargetAccountId = targetAccountId,
                    feeAmount = feeAmount,
                    feeConfigId = feeConfigId,
                    feeConfigName = feeConfigName,
                    isActive = true
                )
            } else null

            val transaction = Transaction(
                amount = amount,
                categoryId = categoryId,
                title = title,
                note = note,
                date = normalizedDate,
                time = normalizedTime,
                createdAt = now,
                updatedAt = now,
                transactionType = transactionType,
                kind = TransactionKind.STANDARD,
                accountId = accountId,
                transferTargetAccountId = targetAccountId,
                feeAmount = feeAmount,
                feeConfigId = feeConfigId,
                feeConfigName = feeConfigName,
                recurringConfigId = recurringConfig?.id
            )
            repository.addTransaction(transaction, recurringConfig)
        }
    }

    fun updateTransaction(
        original: Transaction,
        amount: Double,
        title: String,
        category: Category?,
        date: String,
        time: String?,
        transactionType: TransactionType,
        accountId: String?,
        targetAccountId: String?,
        feeAmount: Double,
        feeConfigId: String?,
        feeConfigName: String?,
        note: String? = null
    ) {
        viewModelScope.launch {
            val categoryId = when {
                original.isLoanTransaction -> SystemCategory.Loan.name
                original.isBalanceAdjustment -> SystemCategory.BalanceAdjustment.name
                transactionType == TransactionType.EXPENSE -> category?.id ?: SystemCategory.Others.name
                else -> null
            }
            val updated = original.copy(
                amount = amount,
                categoryId = categoryId,
                title = title,
                note = note,
                date = DateUtils.normalizeDate(date),
                time = DateUtils.normalizeTime(time),
                transactionType = transactionType,
                accountId = accountId,
                transferTargetAccountId = targetAccountId,
                feeAmount = feeAmount,
                feeConfigId = feeConfigId,
                feeConfigName = feeConfigName
            )
            repository.updateTransaction(updated)
        }
    }

    fun deleteTransaction(id: String) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
        }
    }

    // Loans
    fun addLoan(
        name: String,
        amount: Double,
        type: LoanType,
        description: String?,
        accountId: String?,
        feeAmount: Double,
        feeConfigId: String?,
        feeConfigName: String?,
        date: LocalDate,
        excludeFromSummary: Boolean = false
    ) {
        viewModelScope.launch {
            repository.addLoanWithInitialTransaction(
                name = name,
                amount = amount,
                type = type,
                description = description,
                accountId = accountId,
                feeAmount = feeAmount,
                feeConfigId = feeConfigId,
                feeConfigName = feeConfigName,
                date = date,
                excludeFromSummary = excludeFromSummary
            )
        }
    }

    fun updateLoan(loan: Loan) {
        viewModelScope.launch {
            repository.updateLoan(loan)
        }
    }

    fun addLoanTransaction(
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
        note: String? = null
    ) {
        viewModelScope.launch {
            repository.addLoanTransaction(
                loanId = loanId,
                loanName = loanName,
                amount = amount,
                isPayment = isPayment,
                accountId = accountId,
                loanType = loanType,
                feeAmount = feeAmount,
                feeConfigId = feeConfigId,
                feeConfigName = feeConfigName,
                date = date,
                note = note
            )
        }
    }

    fun deleteLoan(loan: Loan, deleteTransactions: Boolean = false) {
        viewModelScope.launch {
            repository.deleteLoan(loan, deleteTransactions)
        }
    }

    // Accounts
    fun saveAccount(
        account: Account,
        feeConfigs: List<AccountFeeConfig>,
        adjustment: Double? = null
    ) {
        viewModelScope.launch {
            repository.saveAccountWithFeeConfigs(account, feeConfigs, adjustment)
        }
    }

    fun deleteAccount(account: Account) {
        viewModelScope.launch {
            repository.deleteAccount(account)
        }
    }

    fun reorderAccounts(accounts: List<Account>) {
        viewModelScope.launch {
            repository.reorderAccounts(accounts)
        }
    }

    // Recurring Configs
    fun upsertRecurringConfig(config: RecurringConfig) {
        viewModelScope.launch {
            repository.upsertRecurringConfig(config)
        }
    }

    fun setRecurringConfigActive(config: RecurringConfig, isActive: Boolean) {
        viewModelScope.launch {
            repository.setRecurringConfigActive(config, isActive)
        }
    }

    fun deleteRecurringConfig(id: String) {
        viewModelScope.launch {
            repository.deleteRecurringConfig(id)
        }
    }

    // Categories
    fun addCategory(category: Category) {
        viewModelScope.launch {
            repository.upsertCategory(category)
        }
    }

    fun addCategories(categories: List<Category>) {
        viewModelScope.launch {
            repository.addCategories(categories)
        }
    }

    fun updateCategory(category: Category) {
        viewModelScope.launch {
            repository.upsertCategory(category)
        }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            repository.deleteCategory(category)
        }
    }

    fun updateCategoryOrder(newOrder: List<Category>, isSubset: Boolean = false) {
        if (!isSubset) {
            _optimisticCategoryOrder.value = newOrder
        }
        viewModelScope.launch {
            repository.updateCategoryOrder(newOrder, isSubset = isSubset)
        }
    }

    // Budgets & Currency (Cleanly Decoupled!)
    fun saveBudget(budget: Budget) {
        viewModelScope.launch {
            repository.upsertBudget(budget)
        }
    }

    fun deleteBudget(id: String) {
        viewModelScope.launch {
            repository.deleteBudget(id)
        }
    }

    fun updateCurrency(symbol: String) {
        viewModelScope.launch {
            repository.setCurrency(symbol)
        }
    }

    // Settings
    fun updateThemeMode(mode: String) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun updateDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repository.setDynamicColor(enabled) }
    }

    fun updateExcludeLoanTransactions(exclude: Boolean) {
        viewModelScope.launch { repository.setExcludeLoanTransactions(exclude) }
    }

    fun updateShowAccountsOnHomepage(show: Boolean) {
        viewModelScope.launch { repository.setShowAccountsOnHomepage(show) }
    }

    fun updateShowLoansOnHomepage(show: Boolean) {
        viewModelScope.launch { repository.setShowLoansOnHomepage(show) }
    }

    fun updateGroupIncomeByAccount(group: Boolean) {
        viewModelScope.launch { repository.setGroupIncomeByAccount(group) }
    }

    fun updateStartOfWeek(day: DayOfWeek) {
        viewModelScope.launch { repository.setStartOfWeek(day.name) }
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository.setOnboardingCompleted(true) }
    }

    // CSV Export helper (resolves category names and properly escapes CSV fields)
    fun buildCsvContent(
        reportTransactions: List<Transaction>,
        categories: List<Category>,
        accounts: List<Account>
    ): String {
        val catById = categories.associateBy { it.id }
        val accById = accounts.associateBy { it.id }
        val sb = StringBuilder()
        sb.append("Date,Time,Category,Type,Kind,Account,TargetAccount,Amount,Fee,Title,Note\n")
        reportTransactions.forEach { tx ->
            val catName = tx.categoryId?.let { catById[it]?.name } ?: ""
            val accName = tx.accountId?.let { accById[it]?.name } ?: ""
            val targetName = tx.transferTargetAccountId?.let { accById[it]?.name } ?: ""
            sb.append(csvEscape(tx.date)).append(',')
            sb.append(csvEscape(tx.time ?: "")).append(',')
            sb.append(csvEscape(catName)).append(',')
            sb.append(csvEscape(tx.transactionType.name)).append(',')
            sb.append(csvEscape(tx.kind.name)).append(',')
            sb.append(csvEscape(accName)).append(',')
            sb.append(csvEscape(targetName)).append(',')
            sb.append(tx.amount).append(',')
            sb.append(tx.feeAmount).append(',')
            sb.append(csvEscape(tx.title)).append(',')
            sb.append(csvEscape(tx.note ?: "")).append('\n')
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    // Export & Import JSON Backups (Versioned + Backward-Compatible)
    fun exportData(uri: Uri, contentResolver: ContentResolver, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val backup = repository.exportBackup()
                val jsonString = BackupManager.toJson(backup)
                contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(jsonString.toByteArray(Charsets.UTF_8))
                } ?: throw IllegalStateException("Unable to open output stream")

                withContext(Dispatchers.Main) {
                    onResult(true, "Export successful")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onResult(false, "Export failed: ${e.localizedMessage}")
                }
            }
        }
    }

    fun importData(uri: Uri, contentResolver: ContentResolver, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val jsonString = contentResolver.openInputStream(uri)?.use { inputStream ->
                    inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } ?: throw IllegalStateException("Unable to open input stream")

                val sanitizedBackup = BackupManager.parseAndSanitize(jsonString)
                if (sanitizedBackup == null) {
                    withContext(Dispatchers.Main) {
                        onResult(false, "Import failed: Invalid backup structure")
                    }
                    return@launch
                }

                repository.restoreBackup(sanitizedBackup)
                repository.processDueRecurringConfigs()

                withContext(Dispatchers.Main) {
                    onResult(true, "Import successful")
                }
            } catch (e: JsonSyntaxException) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onResult(false, "Import failed: Invalid JSON format")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                withContext(Dispatchers.Main) {
                    onResult(false, "Import failed: ${e.localizedMessage}")
                }
            }
        }
    }
}

class MainViewModelFactory(
    private val repository: WellSpendRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
