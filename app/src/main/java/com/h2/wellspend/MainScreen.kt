package com.h2.wellspend

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import android.app.Activity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.h2.wellspend.data.Account
import com.h2.wellspend.data.AccountWithFeeConfigs
import com.h2.wellspend.data.Budget
import com.h2.wellspend.data.Category
import com.h2.wellspend.data.Loan
import com.h2.wellspend.data.LoanType
import com.h2.wellspend.data.LoanWithTransactions
import com.h2.wellspend.data.RecurringConfig
import com.h2.wellspend.data.RecurringFrequency
import com.h2.wellspend.data.SystemCategory
import com.h2.wellspend.data.TimeRange
import com.h2.wellspend.data.Transaction
import com.h2.wellspend.data.TransactionType
import com.h2.wellspend.ui.CategoryColors
import com.h2.wellspend.ui.components.BudgetInputScreen
import com.h2.wellspend.ui.components.TransactionForm
import com.h2.wellspend.ui.components.DateSelector
import com.h2.wellspend.ui.components.ChartData
import com.h2.wellspend.ui.components.DonutChart
import com.h2.wellspend.ui.components.ExpenseList
import com.h2.wellspend.ui.components.FinancialReport
import com.h2.wellspend.ui.AccountScreen
import com.h2.wellspend.ui.components.GroupingMode
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.material3.FilterChip
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import com.h2.wellspend.ui.components.MoreScreen
import com.h2.wellspend.ui.components.SettingsScreen
import com.h2.wellspend.ui.components.BudgetScreen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.MoreVert
import com.h2.wellspend.ui.components.TransactionItem
import com.h2.wellspend.ui.components.SearchScreen
import com.h2.wellspend.ui.components.SearchFilterDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.h2.wellspend.ui.components.UpdateScreen
import com.h2.wellspend.ui.viewmodel.UpdateViewModel
import com.h2.wellspend.ui.viewmodel.UpdateState
import androidx.compose.material3.LocalContentColor
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Update


import com.h2.wellspend.ui.components.LoanScreen
import com.h2.wellspend.ui.components.RecurringConfigScreen
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip

enum class Screen {
    HOME, ACCOUNTS, INCOME, EXPENSES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: MainViewModel,
    updateViewModel: UpdateViewModel = viewModel()
) {
    var currentDate by remember { mutableStateOf(LocalDate.now()) }
    var transactionToEdit by remember { mutableStateOf<Transaction?>(null) }
    var editingRecurringConfig by remember { mutableStateOf<RecurringConfig?>(null) }
    var defaultTransactionType by remember { mutableStateOf<TransactionType?>(null) }
    val listState = rememberLazyListState()
    val homeListState = rememberLazyListState()
    val incomeListState = rememberLazyListState()
    val transferListState = rememberLazyListState()
    val loanListState = rememberLazyListState()

    // Expanded States
    val expandedExpenseIds = rememberSaveable(saver = listSaver(
        save = { it.toList() },
        restore = { mutableStateListOf(*it.toTypedArray()) }
    )) { mutableStateListOf<String>() }
    
    val expandedIncomeIds = rememberSaveable(saver = listSaver(
        save = { it.toList() },
        restore = { mutableStateListOf(*it.toTypedArray()) }
    )) { mutableStateListOf<String>() }
    
    val expandedLoanIds = rememberSaveable(saver = listSaver(
        save = { it.toList() },
        restore = { mutableStateListOf(*it.toTypedArray()) }
    )) { mutableStateListOf<String>() }

    // Tab States
    var loanSelectedTab by rememberSaveable { mutableIntStateOf(0) }

    
    // Navigation State
    var currentScreen by remember { mutableStateOf(Screen.HOME) }
    // Overlay States (Sub-screens)
    var showAddExpense by remember { mutableStateOf(false) }
    var showReport by remember { mutableStateOf(false) }
    var showBudgets by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showTransfers by remember { mutableStateOf(false) }
    var showLoans by remember { mutableStateOf(false) }
    var showRecurringConfigs by remember { mutableStateOf(false) }
    var showCategoryManagement by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    var showSearchFilterDialog by remember { mutableStateOf(false) }
    var showUpdateScreen by remember { mutableStateOf(false) }
    var isRecurringConfigMode by remember { mutableStateOf(false) }

    var loanTransactionToEdit by remember { mutableStateOf<Transaction?>(null) }
    var recurringFrequencyToEdit by remember { mutableStateOf<RecurringFrequency?>(null) }
    var previewTransactionId by remember { mutableStateOf<String?>(null) }

    var showAccountInput by remember { mutableStateOf(false) }
    var accountToEdit by remember { mutableStateOf<AccountWithFeeConfigs?>(null) }

    var showBudgetInput by remember { mutableStateOf(false) }
    var budgetToEdit by remember { mutableStateOf<Budget?>(null) }

    // Data
    val expenses by viewModel.transactions.collectAsState(initial = emptyList())
    val budgets by viewModel.budgets.collectAsState(initial = emptyList())
    val budgetsWithCategory by viewModel.budgetsWithCategory.collectAsState(initial = emptyList())
    val currency by viewModel.currency.collectAsState(initial = "$")
    val existingCategoryNames by viewModel.existingCategoryNames.collectAsState(initial = emptySet())
    val themeMode by viewModel.themeMode.collectAsState(initial = "SYSTEM")
    val dynamicColor by viewModel.dynamicColor.collectAsState(initial = false)
    val accountsWithFees by viewModel.accountsWithFeeConfigs.collectAsState(initial = emptyList())
    val accounts by viewModel.accounts.collectAsState(initial = emptyList())
    val loansWithTransactions by viewModel.loansWithTransactions.collectAsState(initial = emptyList())
    val loans by viewModel.loans.collectAsState(initial = emptyList())
    val totalDue by viewModel.totalDue.collectAsState(initial = 0.0)
    val debtAmount by viewModel.debtAmount.collectAsState(initial = 0.0)
    val balances by viewModel.accountBalances.collectAsState(initial = emptyMap())
    val excludeLoanTransactions by viewModel.excludeLoanTransactions.collectAsState()
    val showAccountsOnHomepage by viewModel.showAccountsOnHomepage.collectAsState()
    val showLoansOnHomepage by viewModel.showLoansOnHomepage.collectAsState()
    val allCategories by viewModel.categoryOrder.collectAsState(initial = emptyList())
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchFilter by viewModel.searchFilter.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState(initial = emptyList())
    val recurringConfigsWithDetails by viewModel.recurringConfigsWithDetails.collectAsState(initial = emptyList())
    val groupIncomeByAccount by viewModel.groupIncomeByAccount.collectAsState()
    val startOfWeek by viewModel.startOfWeek.collectAsState()

    val transactionToPreview = remember(previewTransactionId, expenses) {
        previewTransactionId?.let { id -> expenses.find { it.id == id } }
    }

    val updateState by updateViewModel.updateState.collectAsState()
    val isUpdateAvailable = updateState is UpdateState.Available

    var expenseGroupingMode by remember { mutableStateOf(GroupingMode.CATEGORY) }

    // Loans
    var isCreatingLoan by remember { mutableStateOf(false) }
    var newLoanType by remember { mutableStateOf(LoanType.LEND) }
    var editingLoan by remember { mutableStateOf<LoanWithTransactions?>(null) }
    var loanForTransaction by remember { mutableStateOf<Loan?>(null) }

    // Monthly Report
    var showReportCompareDialog by remember { mutableStateOf(false) }
    var reportComparisonDate by remember { mutableStateOf<java.time.LocalDate?>(null) }
    var reportComparisonCustomRange by remember { mutableStateOf<Pair<LocalDate, LocalDate>?>(null) }

    // Track if initial data has loaded (show skeleton until first real data arrives)
    var isDataLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(expenses, accounts) {
        // Consider data loaded once we have attempted to fetch (even if empty after load)
        // We use a small delay to ensure skeleton shows briefly for smooth UX
        if (!isDataLoaded && (expenses.isNotEmpty() || accounts.isNotEmpty())) {
            isDataLoaded = true
        }
        // Also mark as loaded after a timeout to handle empty database case
        kotlinx.coroutines.delay(500)
        isDataLoaded = true
    }

    val canNavigateBack = showAddExpense || showReport || showBudgets || showBudgetInput || showSettings || showTransfers || showLoans || showRecurringConfigs || showCategoryManagement || showAccountInput || loanTransactionToEdit != null || transactionToPreview != null || currentScreen != Screen.HOME || (showLoans && (isCreatingLoan || editingLoan != null || loanForTransaction != null)) || showSearch || showUpdateScreen
    androidx.activity.compose.BackHandler(enabled = canNavigateBack) {
        when {
            loanTransactionToEdit != null -> loanTransactionToEdit = null
            showAddExpense -> { showAddExpense = false; defaultTransactionType = null; editingRecurringConfig = null }
            showAccountInput -> { showAccountInput = false; accountToEdit = null }
            showBudgetInput -> { showBudgetInput = false; budgetToEdit = null }
            transactionToPreview != null -> previewTransactionId = null
            showReport -> showReport = false
            showBudgets -> showBudgets = false
            showSettings -> showSettings = false
            showTransfers -> showTransfers = false
            // Handle Loan Sub-screens
            showLoans && loanForTransaction != null -> loanForTransaction = null
            showLoans && (isCreatingLoan || editingLoan != null) -> { 
                isCreatingLoan = false; editingLoan = null; newLoanType = com.h2.wellspend.data.LoanType.LEND 
            }
            showLoans -> showLoans = false
            showRecurringConfigs -> showRecurringConfigs = false
            showCategoryManagement -> showCategoryManagement = false
            showSearch -> {
                 showSearch = false
                 viewModel.updateSearchQuery("") // Clear query on exit
                 viewModel.updateSearchFilter(MainViewModel.SearchFilter()) // Clear filters on exit
            }
            showUpdateScreen -> showUpdateScreen = false
            currentScreen != Screen.HOME -> currentScreen = Screen.HOME
        }
    }

    var timeRange by remember { mutableStateOf(TimeRange.MONTHLY) }
    var customDateRange by remember { mutableStateOf<Pair<LocalDate, LocalDate>?>(null) }

    val filteredTransactions = remember(expenses, currentDate, timeRange, startOfWeek, customDateRange) {
        DateUtils.filterByTimeRange(expenses, currentDate, timeRange, startOfWeek, customDateRange)
            .sortedWith(
                compareByDescending<Transaction> { it.date }
                    .thenByDescending { it.time ?: "" }
                    .thenByDescending { it.createdAt }
            )
    }

    // SQL-backed total balance up to the end of the selected period (fixes missing startOfWeek/customDateRange!)
    val rangeEndDate = remember(currentDate, timeRange, startOfWeek, customDateRange) {
        DateUtils.getEndOfRange(currentDate, timeRange, startOfWeek, customDateRange)
    }
    val rangeEndBalanceFlow = remember(rangeEndDate) {
        viewModel.getTotalBalanceUpToDate(rangeEndDate)
    }
    val rangeEndBalance by rangeEndBalanceFlow.collectAsState(initial = 0.0)

    // Consistent loan exclusion (applies to BOTH base amounts AND fees!)
    val validTransactions = remember(filteredTransactions, excludeLoanTransactions) {
        if (excludeLoanTransactions) {
            filteredTransactions.filter { !it.isLoanTransaction }
        } else {
            filteredTransactions
        }
    }

    val totalFees = remember(validTransactions) {
        MoneyUtils.sum(validTransactions.map { it.feeAmount })
    }
    val totalSpend = remember(validTransactions, totalFees) {
        MoneyUtils.sum(
            validTransactions
                .filter { it.transactionType == TransactionType.EXPENSE }
                .map { it.amount } + listOf(totalFees)
        )
    }

    val othersCategoryId = remember(allCategories) {
        allCategories.find { it.systemKey == SystemCategory.Others.name }?.id ?: SystemCategory.Others.name
    }
    val expensesByCat = remember(validTransactions, othersCategoryId) {
        validTransactions
            .filter { it.transactionType == TransactionType.EXPENSE }
            .groupBy { it.categoryId ?: othersCategoryId }
    }

    val accountColors = listOf(
        Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFFC107), Color(0xFFE91E63),
        Color(0xFF9C27B0), Color(0xFF00BCD4), Color(0xFF8BC34A), Color(0xFFFF5722),
        Color(0xFF795548), Color(0xFF607D8B)
    )
    val expenseChartDataList = if (expenseGroupingMode == GroupingMode.ACCOUNT) {
        val expensesByAccount = validTransactions.groupBy { it.accountId }

        expensesByAccount.mapNotNull { (accountId, list) ->
            val expenseAmount = MoneyUtils.sum(
                list.filter { it.transactionType == TransactionType.EXPENSE }.map { it.amount }
            )
            val feeAmount = MoneyUtils.sum(list.map { it.feeAmount })
            val totalValue = MoneyUtils.round(expenseAmount + feeAmount)

            if (totalValue > 0) {
                val account = accounts.find { it.id == accountId }
                if (account != null) {
                    val colorIndex = kotlin.math.abs(account.id.hashCode()) % accountColors.size
                    ChartData(
                        name = account.name,
                        value = totalValue,
                        color = accountColors[colorIndex]
                    )
                } else {
                    ChartData(
                        name = "Unassigned",
                        value = totalValue,
                        color = CategoryColors[SystemCategory.Others] ?: Color.Gray
                    )
                }
            } else null
        }.toMutableList()
    } else {
        expensesByCat.map { (catId, list) ->
            val categoryObj = allCategories.find { it.id == catId }
            ChartData(
                name = categoryObj?.name ?: catId,
                value = MoneyUtils.sum(list.map { it.amount }),
                color = categoryObj?.let { Color(it.color) }
                    ?: CategoryColors[SystemCategory.Others]
                    ?: Color.Gray
            )
        }.toMutableList()
    }

    if (totalFees > 0 && expenseGroupingMode != GroupingMode.ACCOUNT) {
        val txFeeCat = allCategories.find { it.systemKey == SystemCategory.TransactionFee.name }
        expenseChartDataList.add(
            ChartData(
                name = "TrxFee",
                value = totalFees,
                color = txFeeCat?.let { Color(it.color) }
                    ?: CategoryColors[SystemCategory.TransactionFee]
                    ?: Color.Gray
            )
        )
    }
    val expenseChartData = expenseChartDataList.sortedByDescending { it.value }

    val validIncomes = validTransactions.filter { it.transactionType == TransactionType.INCOME }
    val incomesByAccount = validIncomes.groupBy { it.accountId }

    val incomeChartData = incomesByAccount.map { (accountId, list) ->
        val account = accounts.find { it.id == accountId }
        if (account != null) {
            val colorIndex = kotlin.math.abs(account.id.hashCode()) % accountColors.size
            ChartData(
                name = account.name,
                value = MoneyUtils.sum(list.map { it.amount }),
                color = accountColors[colorIndex]
            )
        } else {
            ChartData(
                name = "Unknown Account",
                value = MoneyUtils.sum(list.map { it.amount }),
                color = Color.Gray
            )
        }
    }.sortedByDescending { it.value }

    val totalIncomeAmount = MoneyUtils.sum(incomeChartData.map { it.value })


    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.exportData(uri, context.contentResolver) { _, message ->
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.importData(uri, context.contentResolver) { _, message ->
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    val isBottomBarVisible = !showAddExpense && !showReport && !showBudgets && !showBudgetInput && !showSettings && !showTransfers && !showLoans && !showAccountInput && !showCategoryManagement && loanTransactionToEdit == null && !showSearch && !showRecurringConfigs && transactionToPreview == null && !showUpdateScreen


    // Cache states for exit animations to prevent layout shifts
    var lastTransactionToEdit by remember { mutableStateOf<Transaction?>(null) }
    if (showAddExpense) lastTransactionToEdit = transactionToEdit

    var lastAccountToEdit by remember { mutableStateOf<AccountWithFeeConfigs?>(null) }
    if (showAccountInput) lastAccountToEdit = accountToEdit

    var lastBudgetToEdit by remember { mutableStateOf<Budget?>(null) }
    if (showBudgetInput) lastBudgetToEdit = budgetToEdit

    var lastLoanTransactionToEdit by remember { mutableStateOf<Transaction?>(null) }
    if (loanTransactionToEdit != null) lastLoanTransactionToEdit = loanTransactionToEdit

    var lastLoanForTransaction by remember { mutableStateOf<Loan?>(null) }
    if (loanForTransaction != null) lastLoanForTransaction = loanForTransaction

    var lastEditingLoan by remember { mutableStateOf<LoanWithTransactions?>(null) }
    if (isCreatingLoan || editingLoan != null) lastEditingLoan = editingLoan


    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,


    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize()) {
    val targetState = when {


                showAddExpense -> "OVERLAY_ADD"
                showAccountInput -> "OVERLAY_ACCOUNT_INPUT"
                loanTransactionToEdit != null -> "OVERLAY_EDIT_LOAN_TRANSACTION"
                // Hoisted Loan States
                loanForTransaction != null -> "OVERLAY_LOANS_TRANSACTION"
                isCreatingLoan -> "OVERLAY_LOANS_ADD"
                editingLoan != null -> "OVERLAY_LOANS_EDIT"
                
                transactionToPreview != null -> "OVERLAY_PREVIEW"
                
                showLoans -> "OVERLAY_LOANS_LIST"
                
                showRecurringConfigs -> "OVERLAY_RECURRING_CONFIGS"
                
                showReport -> "OVERLAY_REPORT"
                showBudgetInput -> "OVERLAY_BUDGET_INPUT"
                showBudgets -> "OVERLAY_BUDGETS"
                showSettings -> "OVERLAY_SETTINGS"
                showTransfers -> "OVERLAY_TRANSFERS"
                showCategoryManagement -> "OVERLAY_CATEGORIES"
                showSearch -> "OVERLAY_SEARCH"
                showUpdateScreen -> "OVERLAY_UPDATE"
                else -> currentScreen.name
            }

            AnimatedContent(
                targetState = targetState,
                transitionSpec = {
                    val isOverlayTarget = targetState.startsWith("OVERLAY_")
                    val isOverlayInitial = initialState.startsWith("OVERLAY_")
                    
                    val isLoanSubScreenTarget = targetState.startsWith("OVERLAY_LOANS_") && targetState != "OVERLAY_LOANS_LIST"
                    val isLoanSubScreenInitial = initialState.startsWith("OVERLAY_LOANS_") && initialState != "OVERLAY_LOANS_LIST"

                    // Determine animation type
                    val isPush = when {
                        // 1. Enter Loan Sub-screen from Loan List
                        isLoanSubScreenTarget && initialState == "OVERLAY_LOANS_LIST" -> true

                        // 1b. Enter Budget Input from Budgets List
                        targetState == "OVERLAY_BUDGET_INPUT" && initialState == "OVERLAY_BUDGETS" -> true
                        
                        // 2. Enter Preview (from anywhere BUT NOT BACK FROM EDIT)
                        targetState == "OVERLAY_PREVIEW" && !(initialState == "OVERLAY_ADD" || initialState == "OVERLAY_EDIT_LOAN_TRANSACTION" || initialState == "OVERLAY_ACCOUNT_INPUT") -> true
                        
                        // 3. Preview -> Edit (Forward)
                        initialState == "OVERLAY_PREVIEW" && (targetState == "OVERLAY_ADD" || targetState == "OVERLAY_EDIT_LOAN_TRANSACTION" || targetState == "OVERLAY_ACCOUNT_INPUT") -> true
                        
                        // 4. Entering any Overlay from Base (if not covered above)
                        isOverlayTarget && !isOverlayInitial -> true
                        
                        else -> false
                    }

                    val isPop = when {
                        // 1. Exit Loan Sub-screen back to Loan List
                        isLoanSubScreenInitial && targetState == "OVERLAY_LOANS_LIST" -> true

                        // 1b. Exit Budget Input back to Budgets List
                        initialState == "OVERLAY_BUDGET_INPUT" && targetState == "OVERLAY_BUDGETS" -> true
                        
                        // 2. Exit Preview (Back)
                        initialState == "OVERLAY_PREVIEW" && !(targetState == "OVERLAY_ADD" || targetState == "OVERLAY_EDIT_LOAN_TRANSACTION" || targetState == "OVERLAY_ACCOUNT_INPUT") -> true

                        // 3. Back to Preview from Edit (Pop)
                        targetState == "OVERLAY_PREVIEW" && (initialState == "OVERLAY_ADD" || initialState == "OVERLAY_EDIT_LOAN_TRANSACTION" || initialState == "OVERLAY_ACCOUNT_INPUT") -> true
                        
                        // 4. Exiting any Overlay to Base
                        !isOverlayTarget && isOverlayInitial -> true
                        
                        else -> false
                    }

                    if (isPush) {
                         slideInHorizontally(initialOffsetX = { fullWidth -> fullWidth }, animationSpec = tween(300)) togetherWith
                         fadeOut(animationSpec = tween(200)) using SizeTransform(clip = false)
                    } else if (isPop) {
                         fadeIn(animationSpec = tween(300)) togetherWith
                         slideOutHorizontally(targetOffsetX = { fullWidth -> fullWidth }, animationSpec = tween(300)) using SizeTransform(clip = false)
                    } else {
                        // Tab changes or unknown Overlay-to-Overlay (default fade/scale)
                        (fadeIn(animationSpec = tween(300)) + scaleIn(initialScale = 0.95f, animationSpec = tween(300))) togetherWith
                        (fadeOut(animationSpec = tween(200)) + scaleOut(targetScale = 0.95f, animationSpec = tween(200))) using SizeTransform(clip = false)
                    }
                },
                label = "MainContentTransition"
            ) { state ->
                Column(modifier = Modifier.fillMaxSize()) {
                    val title = when(state) {
                        "OVERLAY_PREVIEW" -> "Transaction Details"
                        "OVERLAY_ADD" -> if(lastTransactionToEdit != null) "Edit Expense" else "Add Expense"
                        "OVERLAY_REPORT" -> "Financial Report"
                        "OVERLAY_BUDGETS" -> "Budgets"
                        "OVERLAY_BUDGET_INPUT" -> if (lastBudgetToEdit != null) "Edit Budget" else "Add Budget"
                        "OVERLAY_SETTINGS" -> "Settings"
                        "OVERLAY_TRANSFERS" -> "Transfers"
                        "OVERLAY_LOANS_ADD" -> "New Loan"
                        "OVERLAY_LOANS_EDIT" -> "Edit Loan"
                        "OVERLAY_LOANS_TRANSACTION" -> "${lastLoanForTransaction?.name ?: ""} Transaction"
                        "OVERLAY_LOANS_LIST" -> "Loans"
                        "OVERLAY_CATEGORIES" -> "Categories"
                        "OVERLAY_UPDATE" -> "Update"
                        "OVERLAY_ACCOUNT_INPUT" -> if(lastAccountToEdit != null) "Edit Account" else "Add Account"
                        "OVERLAY_EDIT_LOAN_TRANSACTION" -> "Edit Loan Transaction"
                        "OVERLAY_RECURRING_CONFIGS" -> "Recurring Transactions"
                        "HOME" -> "Dashboard"
                        "ACCOUNTS" -> "Accounts"
                        "INCOME" -> "Income"
                        "EXPENSES" -> "Expenses"
                        else -> "WellSpend"
                    }
                    
                    val isOverlay = state.startsWith("OVERLAY_")
                    

                    
                    if (state == "OVERLAY_SEARCH") {
                         val focusRequester = remember { FocusRequester() }
                         LaunchedEffect(Unit) {
                             focusRequester.requestFocus()
                         }
                         
                         TopAppBar(
                            title = {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { viewModel.updateSearchQuery(it) },
                                    placeholder = { Text("Search transactions...") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(focusRequester),
                                    singleLine = true,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        disabledContainerColor = Color.Transparent,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                                Icon(Icons.Default.Close, "Clear")
                                            }
                                        }
                                    }
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = { 
                                     showSearch = false
                                     viewModel.updateSearchQuery("")
                                     viewModel.updateSearchFilter(MainViewModel.SearchFilter())
                                }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                                }
                            },
                            actions = {
                                IconButton(onClick = { showSearchFilterDialog = true }) {
                                    Icon(
                                        Icons.Default.FilterList, 
                                        "Filter",
                                        tint = if (searchFilter.type != null || searchFilter.startDate != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                             colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                titleContentColor = MaterialTheme.colorScheme.onBackground
                            )
                         )
                    } else if (state != "OVERLAY_ADD") {
                        val isAddLoan = state == "OVERLAY_LOANS_ADD"
                        
                        WellSpendTopAppBar(
                            title = if (!isAddLoan) title else null,
                            titleContent = {
                                if (isAddLoan) {
                                    var showTypeMenu by remember { mutableStateOf(false) }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "New Loan",
                                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                            fontWeight = FontWeight.Bold
                                        )
                                        
                                        Spacer(modifier = Modifier.width(16.dp))
                                        
                                        Box {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                modifier = Modifier
                                                    .widthIn(min = 120.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha=0.5f), RoundedCornerShape(8.dp))
                                                    .clickable { showTypeMenu = true }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = if(newLoanType == com.h2.wellspend.data.LoanType.LEND) "Lend" else "Borrow",
                                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Type", tint = MaterialTheme.colorScheme.onSurface)
                                            }
                                            
                                            DropdownMenu(
                                                expanded = showTypeMenu,
                                                onDismissRequest = { showTypeMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Lend (I give)") },
                                                    onClick = { newLoanType = com.h2.wellspend.data.LoanType.LEND; showTypeMenu = false }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Borrow (I take)") },
                                                    onClick = { newLoanType = com.h2.wellspend.data.LoanType.BORROW; showTypeMenu = false }
                                                )
                                            }
                                        }
                                    }
                                } else {
                                     Text(
                                        title ?: "", 
                                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                        fontWeight = FontWeight.Bold 
                                    ) 
                                }
                            },
                            // Enable back if it's an overlay (except root tabs), OR if we are in a loan sub-screen
                            canNavigateBack = (isOverlay && state != "HOME" && state != "ACCOUNTS" && state != "INCOME" && state != "EXPENSES") || 
                                              (state.startsWith("OVERLAY_LOANS_") && state != "OVERLAY_LOANS_LIST"),
                            onBack = {
                                when(state) {
                                    "OVERLAY_PREVIEW" -> previewTransactionId = null
                                    "OVERLAY_EDIT_LOAN_TRANSACTION" -> loanTransactionToEdit = null
                                    "OVERLAY_ACCOUNT_INPUT" -> { showAccountInput = false; accountToEdit = null }
                                    "OVERLAY_REPORT" -> showReport = false
                                    "OVERLAY_BUDGET_INPUT" -> { showBudgetInput = false; budgetToEdit = null }
                                    "OVERLAY_BUDGETS" -> showBudgets = false
                                    "OVERLAY_SETTINGS" -> showSettings = false
                                    "OVERLAY_TRANSFERS" -> showTransfers = false
                                    "OVERLAY_LOANS_TRANSACTION" -> loanForTransaction = null
                                    "OVERLAY_LOANS_ADD", "OVERLAY_LOANS_EDIT" -> {
                                        isCreatingLoan = false
                                        editingLoan = null
                                        newLoanType = com.h2.wellspend.data.LoanType.LEND
                                    }
                                    "OVERLAY_LOANS_LIST" -> showLoans = false
                                    "OVERLAY_RECURRING_CONFIGS" -> {
                                         if (showAddExpense) {
                                             showAddExpense = false
                                             isRecurringConfigMode = false
                                         } else {
                                             showRecurringConfigs = false
                                         }
                                    }
                                    "OVERLAY_CATEGORIES" -> showCategoryManagement = false
                                    "OVERLAY_UPDATE" -> showUpdateScreen = false
                                    "OVERLAY_SEARCH" -> { /* Handled above */ }
                                }
                            },
                            actions = {
                                var showMenu by remember { mutableStateOf(false) }
                                when(state) {
                                    "OVERLAY_BUDGETS", "OVERLAY_BUDGET_INPUT" -> { /* No Actions */ }
                                    "OVERLAY_REPORT" -> {
                                        IconButton(onClick = { showReportCompareDialog = true }) {
                                            Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = "Compare", tint = MaterialTheme.colorScheme.primary)
                                        }
                                        val reportExpenses = remember(expenses, currentDate, timeRange, startOfWeek, customDateRange) {
                                            DateUtils.filterByTimeRange(expenses, currentDate, timeRange, startOfWeek, customDateRange)
                                        }
                                        val localContext = androidx.compose.ui.platform.LocalContext.current
                                        IconButton(onClick = {
                                            try {
                                                 val csvContent = viewModel.buildCsvContent(reportExpenses, allCategories, accounts)
                                                 
                                                 val dateString = DateUtils.formatDateForRange(currentDate, timeRange, startOfWeek, customDateRange)
                                                 val safeDateString = dateString.replace(" - ", "_to_").replace(", ", "_").replace(" ", "_")
                                                 val fileName = "expenses_${safeDateString}.csv"
                                                 val file = java.io.File(localContext.cacheDir, fileName)
                                                 file.writeText(csvContent)
                                                 val uri = androidx.core.content.FileProvider.getUriForFile(localContext, "com.h2.wellspend.fileprovider", file)
                                                 val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                                     type = "text/csv"
                                                     putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                                     addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                 }
                                                 localContext.startActivity(android.content.Intent.createChooser(sendIntent, "Export Expenses"))
                                            } catch(e: Exception) { e.printStackTrace() }
                                        }) { Icon(Icons.Default.Download, contentDescription = "Export") }
                                    }
                                    "OVERLAY_LOANS" -> { /* No Actions */ }
                                    "OVERLAY_ACCOUNT_INPUT", "OVERLAY_EDIT_LOAN_TRANSACTION" -> { /* No Actions */ }
                                    else -> {
                                        // Only show the menu on main root tabs
                                        if (state == "HOME" || state == "ACCOUNTS" || state == "INCOME" || state == "EXPENSES") {
                                            IconButton(onClick = { showSearch = true }) {
                                                Icon(Icons.Default.Search, contentDescription = "Search")
                                            }
                                            IconButton(onClick = { showMenu = true }) { 
                                                if (isUpdateAvailable) {
                                                    Box {
                                                        Icon(Icons.Default.MoreVert, "Menu")
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(Color.Red)
                                                                .align(Alignment.TopEnd)
                                                        )
                                                    }
                                                } else {
                                                    Icon(Icons.Default.MoreVert, "Menu") 
                                                }
                                            }
                                            DropdownMenu(
                                                expanded = showMenu, 
                                                onDismissRequest = { showMenu = false },
                                                modifier = Modifier.width(200.dp)
                                            ) {
                                                DropdownMenuItem(text = { Text("Budgets") }, onClick = { showMenu = false; showBudgets = true }, leadingIcon = { Icon(Icons.Default.BarChart, null) })
                                                DropdownMenuItem(text = { Text("Transfers") }, onClick = { showMenu = false; showTransfers = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.CompareArrows, null) })
                                                DropdownMenuItem(text = { Text("Loans") }, onClick = { showMenu = false; showLoans = true }, leadingIcon = { Icon(Icons.Default.AttachMoney, null) })
                                                DropdownMenuItem(text = { Text("Recurring") }, onClick = { showMenu = false; showRecurringConfigs = true }, leadingIcon = { Icon(Icons.Default.Repeat, null) })
                                                DropdownMenuItem(text = { Text("Categories") }, onClick = { showMenu = false; showCategoryManagement = true }, leadingIcon = { Icon(Icons.AutoMirrored.Filled.Label, null) })
                                                DropdownMenuItem(text = { Text("Financial Report") }, onClick = { showMenu = false; showReport = true }, leadingIcon = { Icon(Icons.Default.Description, null) })
                                                DropdownMenuItem(
                                                    text = { 
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Text(if (isUpdateAvailable) "Update Available" else "Check for Updates")
                                                            if (isUpdateAvailable) {
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                                Box(
                                                                    modifier = Modifier
                                                                        .size(8.dp)
                                                                        .clip(CircleShape)
                                                                        .background(Color.Red)
                                                                )
                                                            }
                                                        }
                                                    }, 
                                                    onClick = { showMenu = false; showUpdateScreen = true }, 
                                                    leadingIcon = { 
                                                        Icon(if (isUpdateAvailable) Icons.Default.CloudDownload else Icons.Default.Update, null, tint = if(isUpdateAvailable) Color.Red else LocalContentColor.current) 
                                                    }
                                                )
                                                DropdownMenuItem(text = { Text("Settings") }, onClick = { showMenu = false; showSettings = true }, leadingIcon = { Icon(Icons.Default.Settings, null) })
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                    
                    Box(modifier = Modifier.weight(1f)) {
                when (state) {
                    "OVERLAY_PREVIEW" -> {
                         if (transactionToPreview != null) {
                             com.h2.wellspend.ui.components.TransactionPreviewScreen(
                                transaction = transactionToPreview,
                                categories = allCategories,
                                accounts = accounts,
                                loans = loans,
                                currency = currency,
                                onDismiss = { previewTransactionId = null },
                                onEdit = {
                                    if (it.loanId != null) {
                                        loanTransactionToEdit = it
                                    } else {
                                        transactionToEdit = it
                                        editingRecurringConfig = null
                                        showAddExpense = true
                                        isRecurringConfigMode = false
                                    }
                                },
                                onDelete = { id -> viewModel.deleteTransaction(id); previewTransactionId = null }
                             )
                         }
                    }
                    "OVERLAY_ADD" -> {
                        val categoryOrder by viewModel.categoryOrder.collectAsState()
                        TransactionForm(
                            currency = currency,
                            accounts = accountsWithFees,
                            accountBalances = balances,
                            categories = categoryOrder,
                            initialTransaction = lastTransactionToEdit,
                            initialTransactionType = defaultTransactionType,
                            initialFrequency = recurringFrequencyToEdit,
                            isRecurringConfigMode = isRecurringConfigMode,
                            onAdd = { amount, desc, cat, date, time, isRecurring, freq, type, accId, targetAccId, fee, feeId, feeName, note ->
                                if (isRecurringConfigMode) {
                                    val config = RecurringConfig(
                                        id = editingRecurringConfig?.id ?: java.util.UUID.randomUUID().toString(),
                                        amount = amount,
                                        categoryId = if (type == TransactionType.EXPENSE) {
                                            cat?.id ?: SystemCategory.Others.name
                                        } else null,
                                        title = desc,
                                        note = note,
                                        frequency = freq,
                                        nextDueDate = DateUtils.normalizeDate(date),
                                        transactionType = type,
                                        accountId = accId,
                                        transferTargetAccountId = targetAccId,
                                        feeAmount = fee,
                                        feeConfigId = feeId,
                                        feeConfigName = feeName,
                                        isActive = editingRecurringConfig?.isActive ?: true
                                    )
                                    viewModel.upsertRecurringConfig(config)
                                } else if (lastTransactionToEdit != null) {
                                    viewModel.updateTransaction(
                                        original = lastTransactionToEdit!!,
                                        amount = amount,
                                        title = desc,
                                        category = cat,
                                        date = date,
                                        time = time,
                                        transactionType = type,
                                        accountId = accId,
                                        targetAccountId = targetAccId,
                                        feeAmount = fee,
                                        feeConfigId = feeId,
                                        feeConfigName = feeName,
                                        note = note
                                    )
                                } else {
                                    viewModel.addTransaction(
                                        amount = amount,
                                        title = desc,
                                        category = cat,
                                        date = date,
                                        time = time,
                                        isRecurring = isRecurring,
                                        frequency = freq,
                                        transactionType = type,
                                        accountId = accId,
                                        targetAccountId = targetAccId,
                                        feeAmount = fee,
                                        feeConfigId = feeId,
                                        feeConfigName = feeName,
                                        note = note
                                    )
                                }
                                showAddExpense = false
                                isRecurringConfigMode = false
                                editingRecurringConfig = null
                                defaultTransactionType = null
                                recurringFrequencyToEdit = null
                            },
                            onCancel = {
                                showAddExpense = false
                                isRecurringConfigMode = false
                                editingRecurringConfig = null
                                defaultTransactionType = null
                                recurringFrequencyToEdit = null
                            },
                            onReorder = { viewModel.updateCategoryOrder(it, isSubset = true) },
                            onAddCategory = { viewModel.addCategory(it) }
                        )
                    }
                    "OVERLAY_EDIT_LOAN_TRANSACTION" -> {
                        if (loanTransactionToEdit != null) {
                            val associatedLoan = loans.find { it.id == loanTransactionToEdit!!.loanId }

                            if (associatedLoan != null) {
                                com.h2.wellspend.ui.components.EditLoanTransactionDialog(
                                    initialTransaction = loanTransactionToEdit!!,
                                    loan = associatedLoan,
                                    accounts = accountsWithFees,
                                    accountBalances = balances,
                                    currency = currency,
                                    onSave = { amt, desc, accId, fee, feeId, feeName, date, note ->
                                        viewModel.updateTransaction(
                                            original = loanTransactionToEdit!!,
                                            amount = amt,
                                            title = desc,
                                            category = allCategories.find { it.systemKey == SystemCategory.Loan.name },
                                            date = date,
                                            time = loanTransactionToEdit!!.time,
                                            transactionType = loanTransactionToEdit!!.transactionType,
                                            accountId = accId,
                                            targetAccountId = null,
                                            feeAmount = fee,
                                            feeConfigId = feeId,
                                            feeConfigName = feeName,
                                            note = note
                                        )
                                        loanTransactionToEdit = null
                                    }
                                )
                            }
                        }
                    }
                    "OVERLAY_REPORT" -> {
                        FinancialReport(
                            expenses = expenses,
                            categories = allCategories,
                            currency = currency,
                            currentDate = currentDate,
                            onDateChange = { currentDate = it }, // Connected
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it; reportComparisonCustomRange = null },
                            reportComparisonCustomRange = reportComparisonCustomRange,
                            onReportComparisonCustomRangeChange = { reportComparisonCustomRange = it },
                            showCompareDialog = showReportCompareDialog,
                            onDismissCompareDialog = { showReportCompareDialog = false },
                            comparisonDate = reportComparisonDate,
                            onComparisonDateChange = { reportComparisonDate = it },
                            excludeLoanTransactions = excludeLoanTransactions,
                            startOfWeek = startOfWeek
                        )
                    }
                    "OVERLAY_BUDGETS" -> {
                        BudgetScreen(
                            budgetsWithCategory = budgetsWithCategory,
                            transactions = expenses,
                            categories = allCategories,
                            currency = currency,
                            excludeLoanTransactions = excludeLoanTransactions,
                            startOfWeek = startOfWeek,
                            onAddBudget = {
                                budgetToEdit = null
                                showBudgetInput = true
                            },
                            onEditBudget = { budget ->
                                budgetToEdit = budget
                                showBudgetInput = true
                            },
                            onDeleteBudget = { id ->
                                viewModel.deleteBudget(id)
                            }
                        )
                    }
                    "OVERLAY_BUDGET_INPUT" -> {
                        BudgetInputScreen(
                            initialBudget = lastBudgetToEdit,
                            existingBudgets = budgets,
                            categories = allCategories,
                            currency = currency,
                            startOfWeek = startOfWeek,
                            onSave = { budget ->
                                viewModel.saveBudget(budget)
                                showBudgetInput = false
                                budgetToEdit = null
                            }
                        )
                    }
                    "OVERLAY_TRANSFERS" -> {
                        TransferListScreen(
                            currentDate = currentDate,
                            onDateChange = { currentDate = it },
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it },
                            expenses = filteredTransactions,
                            accounts = accounts,
                            currency = currency,
                            onDelete = { viewModel.deleteTransaction(it) },
                            onEdit = {
                                transactionToEdit = it
                                editingRecurringConfig = null
                                showAddExpense = true
                            },
                            onTransactionClick = { previewTransactionId = it.id },
                            startOfWeek = startOfWeek,
                            state = transferListState
                        )
                    }
                    "OVERLAY_LOANS_TRANSACTION" -> {
                        val loan = lastLoanForTransaction
                        if (loan != null) {
                            com.h2.wellspend.ui.components.AddLoanTransactionScreen(
                                loan = loan,
                                accounts = accountsWithFees,
                                accountBalances = balances,
                                currency = currency,
                                onSave = { amount, isPayment, accId, fee, feeId, feeName, date, note ->
                                    viewModel.addLoanTransaction(loan.id, loan.name, amount, isPayment, accId, loan.type, fee, feeId, feeName, date, note)
                                    loanForTransaction = null
                                }
                            )
                        } else { Box(Modifier.fillMaxSize()) }
                    }
                    "OVERLAY_LOANS_ADD", "OVERLAY_LOANS_EDIT" -> {
                        com.h2.wellspend.ui.components.LoanInputScreen(
                            initialLoanSummary = lastEditingLoan,
                            accounts = accountsWithFees,
                            accountBalances = balances,
                            currency = currency,
                            selectedType = lastEditingLoan?.loan?.type ?: newLoanType,
                            onSave = { name, amount, type, desc, accId, fee, feeId, feeName, date, excludeFromSummary ->
                                if (lastEditingLoan != null) {
                                    viewModel.updateLoan(lastEditingLoan!!.loan.copy(
                                        name = name,
                                        description = desc,
                                        type = type,
                                        excludeFromSummary = excludeFromSummary
                                    ))
                                    editingLoan = null
                                } else {
                                    viewModel.addLoan(name, amount, type, desc, accId, fee, feeId, feeName, date, excludeFromSummary)
                                    isCreatingLoan = false
                                    newLoanType = LoanType.LEND
                                }
                            }
                        )
                    }
                    "OVERLAY_LOANS_LIST" -> {
                        LoanScreen(
                            loansWithTransactions = loansWithTransactions,
                            accounts = accounts,
                            currency = currency,
                            onTransactionClick = { loanForTransaction = it },
                            onEditLoan = { editingLoan = it },
                            onDeleteLoan = { loan, deleteTransactions -> viewModel.deleteLoan(loan, deleteTransactions) },
                            onEditTransaction = { expense ->
                                loanTransactionToEdit = expense
                            },
                            onDeleteTransaction = { expenseId -> viewModel.deleteTransaction(expenseId) },
                            onAddLoanStart = {
                                isCreatingLoan = true
                                newLoanType = LoanType.LEND
                            },
                            onTransactionItemClick = { previewTransactionId = it.id },
                            state = loanListState,
                            expandedIds = expandedLoanIds,
                            onToggleExpand = { id ->
                                if (expandedLoanIds.contains(id)) expandedLoanIds.remove(id)
                                else expandedLoanIds.add(id)
                            },
                            selectedTab = loanSelectedTab,
                            onTabChange = { loanSelectedTab = it }
                        )
                    }
                    "OVERLAY_RECURRING_CONFIGS" -> {
                        RecurringConfigScreen(
                            configs = recurringConfigsWithDetails,
                            currency = currency,
                            onEdit = { config ->
                                val pseudoTxn = Transaction(
                                    id = config.id,
                                    amount = config.amount,
                                    categoryId = config.categoryId,
                                    title = config.title,
                                    note = config.note,
                                    date = config.nextDueDate,
                                    time = null,
                                    transactionType = config.transactionType,
                                    accountId = config.accountId,
                                    transferTargetAccountId = config.transferTargetAccountId,
                                    feeAmount = config.feeAmount,
                                    feeConfigId = config.feeConfigId,
                                    feeConfigName = config.feeConfigName
                                )
                                editingRecurringConfig = config
                                transactionToEdit = pseudoTxn
                                isRecurringConfigMode = true
                                recurringFrequencyToEdit = config.frequency
                                showAddExpense = true
                            },
                            onDelete = { viewModel.deleteRecurringConfig(it) },
                            onToggleActive = { config, active -> viewModel.setRecurringConfigActive(config, active) },
                            onAdd = {
                                editingRecurringConfig = null
                                transactionToEdit = null
                                isRecurringConfigMode = true
                                recurringFrequencyToEdit = null
                                showAddExpense = true
                            },
                            onBack = { showRecurringConfigs = false }
                        )
                    }
                    "OVERLAY_SETTINGS" -> {
                            SettingsScreen(
                                currentCurrency = currency,
                                currentThemeMode = themeMode,
                                currentDynamicColor = dynamicColor,
                                excludeLoanTransactions = excludeLoanTransactions,
                                showAccountsOnHomepage = showAccountsOnHomepage,
                                showLoansOnHomepage = showLoansOnHomepage,
                                onCurrencyChange = { newCurrency ->
                                     viewModel.updateCurrency(newCurrency)
                                },
                                onThemeModeChange = { viewModel.updateThemeMode(it) },
                                onDynamicColorChange = { viewModel.updateDynamicColor(it) },
                                onExcludeLoanTransactionsChange = { viewModel.updateExcludeLoanTransactions(it) },
                                onShowAccountsOnHomepageChange = { viewModel.updateShowAccountsOnHomepage(it) },
                                onShowLoansOnHomepageChange = { viewModel.updateShowLoansOnHomepage(it) },
                                onStartOfWeekChange = { viewModel.updateStartOfWeek(it) },
                                startOfWeek = startOfWeek,
                                onExport = {
                                    val timestamp = java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
                                    exportLauncher.launch("wellspend_backup_$timestamp.json")
                                },
                                onImport = { importLauncher.launch(arrayOf("application/json")) },
                                onBack = { showSettings = false }
                             )
                    }
                    "HOME" -> {
                        val totalIncome = MoneyUtils.sum(
                            validTransactions
                                .filter { it.transactionType == TransactionType.INCOME }
                                .map { it.amount - it.feeAmount }
                        )

                        DashboardScreen(
                            currentDate = currentDate,
                            onDateChange = { currentDate = it },
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it },
                            currency = currency,
                            totalBalance = rangeEndBalance,
                            totalBalanceDate = rangeEndDate,
                            totalIncome = totalIncome,
                            totalExpense = totalSpend,
                            totalDue = totalDue,
                            debtAmount = debtAmount,
                            recentTransactions = filteredTransactions,
                            allAccounts = accounts,
                            accountBalances = balances,
                            loans = loans,
                            showAccounts = showAccountsOnHomepage,
                            showLoansOnHomepage = showLoansOnHomepage,
                            showLoanExcludedLabel = excludeLoanTransactions,
                            isLoading = !isDataLoaded,
                            onEdit = { transaction ->
                                if (transaction.loanId != null) {
                                    loanTransactionToEdit = transaction
                                } else {
                                    transactionToEdit = transaction
                                    editingRecurringConfig = null
                                    showAddExpense = true
                                }
                            },
                            onDelete = { id -> viewModel.deleteTransaction(id) },
                            onBalanceClick = { currentScreen = Screen.ACCOUNTS },
                            onIncomeClick = { currentScreen = Screen.INCOME },
                            onExpenseClick = { currentScreen = Screen.EXPENSES },
                            onDueClick = { loanSelectedTab = 0; showLoans = true },
                            onDebtClick = { loanSelectedTab = 1; showLoans = true },
                            onAccountClick = { currentScreen = Screen.ACCOUNTS },
                            categories = allCategories,
                            onTransactionClick = { previewTransactionId = it.id },
                            startOfWeek = startOfWeek,
                            state = homeListState
                        )
                    }
                    "OVERLAY_ACCOUNT_INPUT" -> {
                        com.h2.wellspend.ui.AccountInputScreen(
                            accountWithFees = lastAccountToEdit,
                            currentBalance = lastAccountToEdit?.let { balances[it.account.id] },
                            currency = currency,
                            onSave = { account, feeConfigs, adjustment ->
                                viewModel.saveAccount(account, feeConfigs, adjustment)
                                showAccountInput = false
                                accountToEdit = null
                            }
                        )
                    }

                    "OVERLAY_CATEGORIES" -> {
                        com.h2.wellspend.ui.components.CategoryManagementScreen(
                            categories = allCategories,
                            onAddCategory = { viewModel.addCategory(it) },
                            onUpdateCategory = { viewModel.updateCategory(it) },
                            onDeleteCategory = { viewModel.deleteCategory(it) },
                            onReorder = { viewModel.updateCategoryOrder(it, isSubset = false) },
                            usedCategoryNames = existingCategoryNames,
                            showAddDialog = showAddCategoryDialog,
                            onDismissAddDialog = { showAddCategoryDialog = false }
                        )
                    }
                    "OVERLAY_SEARCH" -> {
                        SearchScreen(
                            searchResults = searchResults,
                            accounts = accounts,
                            loans = loans,
                            categories = allCategories,
                            currency = currency,
                            onEdit = { expense ->
                                if (expense.loanId != null) {
                                    loanTransactionToEdit = expense
                                } else {
                                    transactionToEdit = expense
                                    editingRecurringConfig = null
                                    showAddExpense = true
                                    isRecurringConfigMode = false
                                }
                            },
                            onDelete = { viewModel.deleteTransaction(it) },
                            onTransactionClick = { previewTransactionId = it.id }
                        )

                        if (showSearchFilterDialog) {
                            SearchFilterDialog(
                                currentFilter = searchFilter,
                                onApply = { viewModel.updateSearchFilter(it) },
                                onDismiss = { showSearchFilterDialog = false }
                            )
                        }
                    }
                    "ACCOUNTS" -> {
                        AccountScreen(
                            accounts = accountsWithFees,
                            balances = balances,
                            filteredTransactions = filteredTransactions,
                            currency = currency,
                            currentDate = currentDate,
                            onDateChange = { currentDate = it },
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it },
                            startOfWeek = startOfWeek,
                            onDeleteAccount = { viewModel.deleteAccount(it) },
                            onReorder = { viewModel.reorderAccounts(it) },
                            onAddAccount = {
                                accountToEdit = null
                                showAccountInput = true
                            },
                            onEditAccount = { acc ->
                                accountToEdit = acc
                                showAccountInput = true
                            }
                        )
                    }
                    "INCOME" -> {
                        IncomeListScreen(
                            state = incomeListState,
                            currentDate = currentDate,
                            onDateChange = { currentDate = it },
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it },
                            expenses = filteredTransactions,
                            accounts = accounts,
                            loans = loans,
                            currency = currency,
                            onDelete = { viewModel.deleteTransaction(it) },
                            onEdit = {
                                if (it.loanId != null) {
                                    loanTransactionToEdit = it
                                } else {
                                    transactionToEdit = it
                                    editingRecurringConfig = null
                                    showAddExpense = true
                                }
                            },
                            onTransactionClick = { previewTransactionId = it.id },
                            chartData = incomeChartData,
                            totalIncome = totalIncomeAmount,
                            showLoanExcludedLabel = excludeLoanTransactions,
                            groupIncomeByAccount = groupIncomeByAccount,
                            onGroupToggle = { viewModel.updateGroupIncomeByAccount(it) },
                            startOfWeek = startOfWeek,
                            expandedIds = expandedIncomeIds,
                            onToggleExpand = { id ->
                                if (expandedIncomeIds.contains(id)) expandedIncomeIds.remove(id)
                                else expandedIncomeIds.add(id)
                            }
                        )
                    }
                    "EXPENSES" -> {
                         ExpenseListScreen(
                            currentDate = currentDate,
                            onDateChange = { currentDate = it },
                            timeRange = timeRange,
                            onTimeRangeChange = { timeRange = it; currentDate = LocalDate.now() },
                            customDateRange = customDateRange,
                            onCustomDateRangeChange = { customDateRange = it },
                            expenses = filteredTransactions,
                            categories = allCategories,
                            accounts = accounts,
                            loans = loans,
                            currency = currency,
                            onDelete = { viewModel.deleteTransaction(it) },
                            onEdit = {
                                if (it.loanId != null) {
                                    loanTransactionToEdit = it
                                } else {
                                    transactionToEdit = it
                                    editingRecurringConfig = null
                                    showAddExpense = true
                                }
                            },
                            onTransactionClick = { previewTransactionId = it.id },
                            state = listState,
                            chartData = expenseChartData,
                            totalSpend = totalSpend,
                            showLoanExcludedLabel = excludeLoanTransactions,
                            groupingMode = expenseGroupingMode,
                            onGroupingChange = { expenseGroupingMode = it },
                            budgets = budgets,
                            startOfWeek = startOfWeek,
                            expandedIds = expandedExpenseIds,
                            onToggleExpand = { id ->
                                if (expandedExpenseIds.contains(id)) expandedExpenseIds.remove(id)
                                else expandedExpenseIds.add(id)
                            }
                        )
                    }
                    "OVERLAY_UPDATE" -> {
                        com.h2.wellspend.ui.components.UpdateScreen(viewModel = updateViewModel)
                    }
                     "MORE" -> {
                          // Deprecated
                          Box(modifier = Modifier.fillMaxSize())
                     }
                }
            }
                    }
                }

            // Floating Bottom Bar
            Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                 AnimatedVisibility(
                    visible = isBottomBarVisible,
                    enter = slideInVertically(animationSpec = tween(300)) { it },
                    exit = slideOutVertically(animationSpec = tween(300)) { it }
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 0.dp
                    ) {
                        NavigationBarItem(
                            selected = currentScreen == Screen.HOME,
                            onClick = { currentScreen = Screen.HOME },
                            icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                            label = { Text("Home") }
                        )
                        NavigationBarItem(
                            selected = currentScreen == Screen.ACCOUNTS,
                            onClick = { currentScreen = Screen.ACCOUNTS },
                            icon = { Icon(Icons.Default.AccountBalance, contentDescription = "Accounts") },
                            label = { Text("Accounts") }
                        )
                        NavigationBarItem(
                            selected = currentScreen == Screen.INCOME,
                            onClick = { currentScreen = Screen.INCOME },
                            icon = { Icon(Icons.Default.AttachMoney, contentDescription = "Income") },
                            label = { Text("Income") }
                        )
                        NavigationBarItem(
                            selected = currentScreen == Screen.EXPENSES,
                            onClick = { currentScreen = Screen.EXPENSES },
                            icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Expenses") },
                            label = { Text("Expenses") }
                        )
                    }
                }
            }



            // Floating Action Buttons (Custom Positioning)
            Box(modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = (if (isBottomBarVisible) 90.dp else 24.dp) + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding(), end = 24.dp)
            ) {
                if ((currentScreen == Screen.HOME || currentScreen == Screen.EXPENSES || currentScreen == Screen.INCOME || currentScreen == Screen.ACCOUNTS || currentScreen == Screen.ACCOUNTS || showTransfers || showLoans) && 
                    !showAddExpense && !showReport && !showBudgets && !showBudgetInput && !showSettings && !showAccountInput && loanTransactionToEdit == null && !showCategoryManagement && !showSearch && !showRecurringConfigs && !showUpdateScreen && transactionToPreview == null) {
                        // Logic for deciding which FAB to show
                        // If standard add expense/transaction
                        if (!showLoans || (showLoans && !isCreatingLoan && editingLoan == null && loanForTransaction == null)) {
                             FloatingActionButton(
                                onClick = { 
                                    if(showLoans) {
                                         isCreatingLoan = true
                                         newLoanType = com.h2.wellspend.data.LoanType.LEND
                                    } else if (showTransfers) {
                                         transactionToEdit = null
                                         editingRecurringConfig = null
                                         defaultTransactionType = TransactionType.TRANSFER
                                         showAddExpense = true
                                         isRecurringConfigMode = false
                                    } else if (currentScreen == Screen.ACCOUNTS) {
                                         accountToEdit = null
                                         showAccountInput = true
                                    } else if (currentScreen == Screen.INCOME) {
                                         transactionToEdit = null
                                         editingRecurringConfig = null
                                         defaultTransactionType = TransactionType.INCOME
                                         showAddExpense = true
                                         isRecurringConfigMode = false
                                    } else {
                                        transactionToEdit = null
                                        editingRecurringConfig = null
                                        defaultTransactionType = TransactionType.EXPENSE
                                        showAddExpense = true
                                        isRecurringConfigMode = false
                                    }
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add")
                            }
                        }
                } else if (showCategoryManagement && !showAddExpense && !showAccountInput && !showReport && !showBudgets && !showBudgetInput && !showSettings && !showLoans) {
                      FloatingActionButton(onClick = { showAddCategoryDialog = true }) {
                         Icon(Icons.Default.Add, contentDescription = "Add Category")
                    }
                }
            }

            // Dialog for Editing Loan Transaction
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WellSpendTopAppBar(
    title: String? = null,
    titleContent: @Composable () -> Unit = { 
        Text(
            title ?: "", 
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
            fontWeight = FontWeight.Bold 
        ) 
    },
    canNavigateBack: Boolean,
    onBack: () -> Unit,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {}
) {
    TopAppBar(
        title = titleContent,
        navigationIcon = {
            if (canNavigateBack) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        },
        actions = actions,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

// DateSelector moved to ui/components/DateSelector.kt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DashboardScreen(

    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,

    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    currency: String,
    totalBalance: Double,
    totalBalanceDate: LocalDate = LocalDate.now(),
    totalIncome: Double,
    totalExpense: Double,
    totalDue: Double = 0.0,
    debtAmount: Double = 0.0,
    recentTransactions: List<Transaction>,
    allAccounts: List<Account>,
    accountBalances: Map<String, Double>,
    loans: List<Loan>,
    showAccounts: Boolean,
    showLoansOnHomepage: Boolean = true,
    showLoanExcludedLabel: Boolean = false,
    isLoading: Boolean = false,
    onEdit: (Transaction) -> Unit,
    onDelete: (String) -> Unit,
    onBalanceClick: () -> Unit,
    onIncomeClick: () -> Unit,
    onExpenseClick: () -> Unit,
    onDueClick: () -> Unit = {},
    onDebtClick: () -> Unit = {},
    onAccountClick: (String) -> Unit,
    categories: List<Category>,
    onTransactionClick: (Transaction) -> Unit = {},
    startOfWeek: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
    state: LazyListState = rememberLazyListState()
) {
    Column(modifier = Modifier.fillMaxSize()) {


        if (isLoading) {
            // Skeleton Loading UI with shimmer effect
            val transition = rememberInfiniteTransition(label = "shimmer")
            val shimmerAlpha by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 0.7f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 800),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "shimmer_alpha"
            )
            
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                DateSelector(
                    currentDate = currentDate,
                    onDateChange = onDateChange,
                    timeRange = timeRange,
                    onTimeRangeChange = onTimeRangeChange,
                    customDateRange = customDateRange,
                    onCustomDateRangeChange = onCustomDateRangeChange,
                    startOfWeek = startOfWeek
                )

                // Skeleton Content Wrapper
                Column(modifier = Modifier.padding(16.dp)) {
                    // Summary skeleton
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(80.dp)
                            .height(16.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(4.dp))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(16.dp))
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(16.dp))
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(84.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(16.dp))
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Accounts skeleton
                if (showAccounts) {
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(16.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(4.dp))
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        repeat(3) {
                            Box(
                                modifier = Modifier
                                    .width(140.dp)
                                    .height(80.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(16.dp))
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                }
                
                // Transactions skeleton
                Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(16.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), RoundedCornerShape(4.dp))
                    )
                }
                repeat(5) { index ->
                    val shape = when(index) {
                        0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                        4 -> RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                        else -> RoundedCornerShape(3.dp)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .padding(vertical = 1.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha), shape)
                    )
                    }
            }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = state,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding())
            ) {
                item {
                    DateSelector(
                        currentDate = currentDate,
                        onDateChange = onDateChange,
                        timeRange = timeRange,
                        onTimeRangeChange = onTimeRangeChange,
                        customDateRange = customDateRange,
                        onCustomDateRangeChange = onCustomDateRangeChange,
                        startOfWeek = startOfWeek
                    )
                }

            // Summary Cards Section
            item {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SUMMARY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        if (showLoanExcludedLabel) {
                            Text(
                                " (LOANS EXCLUDED)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                    
                    // Summary Cards Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Total Balance Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onBalanceClick() }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                val isCurrentDateWindow = remember(currentDate, timeRange, startOfWeek, customDateRange) {
                                    val today = LocalDate.now()
                                    val (rangeStart, rangeEnd) = DateUtils.getDateBounds(
                                        currentDate,
                                        timeRange,
                                        startOfWeek,
                                        customDateRange
                                    )
                                    !today.isBefore(rangeStart) && !today.isAfter(rangeEnd)
                                }
                                val balanceDateLabel = remember(totalBalanceDate) {
                                    totalBalanceDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.US))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Total Balance",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                                    )
                                    AnimatedVisibility(
                                        visible = !isCurrentDateWindow,
                                        enter = fadeIn(animationSpec = tween(200)),
                                        exit = fadeOut(animationSpec = tween(200))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.1f))
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "As of $balanceDateLabel",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "$currency${if (totalBalance % 1.0 == 0.0) String.format("%.0f", totalBalance) else String.format("%.2f", totalBalance)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Income Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1B5E20).copy(alpha = 0.15f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onIncomeClick() }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Income",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF4CAF50)
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "+$currency${if (totalIncome % 1.0 == 0.0) String.format("%.0f", totalIncome) else String.format("%.2f", totalIncome)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF4CAF50)
                                )
                            }
                        }
                        
                        // Expense Card
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFB71C1C).copy(alpha = 0.15f)),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onExpenseClick() }
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    "Expenses",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFF44336)
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "-$currency${if (totalExpense % 1.0 == 0.0) String.format("%.0f", totalExpense) else String.format("%.2f", totalExpense)}",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFF44336)
                                )
                            }
                        }
                    }

                    if (showLoansOnHomepage) {
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Total Due Card
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFF0D47A1).copy(alpha = 0.15f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onDueClick() }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        "Total Due",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF2196F3)
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "$currency${if (totalDue % 1.0 == 0.0) String.format("%.0f", totalDue) else String.format("%.2f", totalDue)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2196F3)
                                    )
                                }
                            }

                            // Debt Amount Card
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE65100).copy(alpha = 0.15f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onDebtClick() }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        "Debt Amount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFFF9800)
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        "$currency${if (debtAmount % 1.0 == 0.0) String.format("%.0f", debtAmount) else String.format("%.2f", debtAmount)}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFFF9800)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            


            // Accounts Section (Conditional)
            if (showAccounts) {
                item {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ACCOUNTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(allAccounts.size) { index ->
                                val account = allAccounts[index]
                                val balance = accountBalances[account.id] ?: account.initialBalance
                                
                                Card(
                                    modifier = Modifier
                                        .widthIn(min = 140.dp)
                                        .clickable { onAccountClick(account.id) },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                       Box(
                                           modifier = Modifier
                                               .size(40.dp)
                                               .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                           contentAlignment = Alignment.Center
                                       ) {
                                           Icon(
                                               Icons.Default.AccountBalanceWallet,
                                               contentDescription = null,
                                               tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                               modifier = Modifier.size(24.dp)
                                           )
                                       }
                                       Spacer(modifier = Modifier.width(12.dp))
                                       Column {
                                           Text(
                                               text = account.name,
                                               style = MaterialTheme.typography.labelMedium,
                                               color = MaterialTheme.colorScheme.onSurfaceVariant
                                           )
                                           Spacer(modifier = Modifier.height(2.dp))
                                           Text(
                                                text = "$currency${String.format("%.2f", balance)}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                           )
                                       }
                                    } 
                                }
                            }
                        }
                    }
                }
            }

            // Transactions Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "TRANSACTIONS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (recentTransactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No transactions this month. Tap + to add one.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(recentTransactions.size) { index ->
                    val transaction = recentTransactions[index]
                    
                    val shape = when {
                        recentTransactions.size == 1 -> RoundedCornerShape(16.dp)
                        index == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 3.dp, bottomEnd = 3.dp)
                        index == recentTransactions.lastIndex -> RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
                        else -> RoundedCornerShape(3.dp)
                    }
                    
                    val backgroundShape = when {
                        recentTransactions.size == 1 -> RoundedCornerShape(17.dp)
                        index == 0 -> RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
                        index == recentTransactions.lastIndex -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 17.dp, bottomEnd = 17.dp)
                        else -> RoundedCornerShape(4.dp)
                    }
                    
                    val paddingModifier = Modifier.padding(
                        horizontal = 16.dp, 
                        vertical = 1.dp
                    )

                    com.h2.wellspend.ui.components.TransactionItem(
                        transaction = transaction,
                        accounts = allAccounts,
                        loans = loans,
                        categories = categories,
                        currency = currency,
                        onEdit = onEdit,
                        onDelete = onDelete,
                        modifier = paddingModifier,
                        shape = shape,
                        backgroundShape = backgroundShape,
                        onTransactionClick = onTransactionClick
                    )

                }
            }
            
            // Footer showing end of transactions
            if (recentTransactions.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No more transactions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
fun ExpenseListScreen(
    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,
    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    expenses: List<Transaction>,
    categories: List<Category>,
    accounts: List<Account>,
    loans: List<Loan>,
    currency: String,
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    state: LazyListState,
    chartData: List<ChartData>,
    totalSpend: Double,
    showLoanExcludedLabel: Boolean = false,
    groupingMode: GroupingMode = GroupingMode.CATEGORY,
    onGroupingChange: (GroupingMode) -> Unit = {},
    budgets: List<Budget>,
    onTransactionClick: (Transaction) -> Unit = {},
    startOfWeek: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
    expandedIds: List<String> = emptyList(),
    onToggleExpand: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val expenseList = expenses.filter {
            it.transactionType == TransactionType.EXPENSE || it.feeAmount > 0
        }
        ExpenseList(
            expenses = expenseList,
            categories = categories,
            accounts = accounts,
            loans = loans,
            currency = currency,
            budgets = budgets,
            currentDate = currentDate,
            onDateChange = onDateChange,
            timeRange = timeRange,

            onTimeRangeChange = onTimeRangeChange,
            customDateRange = customDateRange,
            onCustomDateRangeChange = onCustomDateRangeChange,
            onDelete = onDelete,
            onEdit = onEdit,
            state = state,
            onTransactionClick = onTransactionClick,
            groupingMode = groupingMode,
            onGroupingChange = onGroupingChange,

            startOfWeek = startOfWeek,
            headerContent = {
                // Donut Chart at the top (scrollable)
                DonutChart(
                    data = chartData,
                    totalAmount = totalSpend,
                    currency = currency,
                    additionalLabel = if (showLoanExcludedLabel) "(loans excluded)" else null
                )
            },
            expandedIds = expandedIds,
            onToggleExpand = onToggleExpand

        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferListScreen(
    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,
    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    expenses: List<Transaction>,
    accounts: List<Account>,
    currency: String,
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit = {},
    startOfWeek: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
    state: LazyListState = rememberLazyListState()
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val transfers = expenses
            .filter { it.transactionType == TransactionType.TRANSFER }
            .sortedWith(
                compareByDescending<Transaction> { it.date }
                    .thenByDescending { it.time ?: "" }
                    .thenByDescending { it.createdAt }
            )
        
        com.h2.wellspend.ui.components.TransferList(
            transfers = transfers,
            accounts = accounts,
            currency = currency,
            currentDate = currentDate,
            onDateChange = onDateChange,
            timeRange = timeRange,

            onTimeRangeChange = onTimeRangeChange,
            customDateRange = customDateRange,
            onCustomDateRangeChange = onCustomDateRangeChange,
            onDelete = onDelete,
            onEdit = onEdit,
            onTransactionClick = onTransactionClick,
            startOfWeek = startOfWeek,
            state = state
        )

    }
}

@Composable

fun IncomeListScreen(
    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,
    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    expenses: List<Transaction>,
    accounts: List<Account>,
    loans: List<Loan>,
    currency: String,
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit = {},
    chartData: List<ChartData>,
    totalIncome: Double,
    showLoanExcludedLabel: Boolean = false,
    groupIncomeByAccount: Boolean,
    onGroupToggle: (Boolean) -> Unit = {},
    startOfWeek: java.time.DayOfWeek = java.time.DayOfWeek.MONDAY,
    state: LazyListState = rememberLazyListState(),
    expandedIds: List<String> = emptyList(),
    onToggleExpand: (String) -> Unit = {}
) {
    Column(modifier = Modifier.fillMaxSize()) {
        val incomes = expenses
            .filter { it.transactionType == TransactionType.INCOME }
            .sortedWith(
                compareByDescending<Transaction> { it.date }
                    .thenByDescending { it.time ?: "" }
                    .thenByDescending { it.createdAt }
            )
        
        com.h2.wellspend.ui.components.IncomeList(
            incomes = incomes,
            accounts = accounts,
            loans = loans,
            currency = currency,
            currentDate = currentDate,
            onDateChange = onDateChange,
            timeRange = timeRange,
            onTimeRangeChange = onTimeRangeChange,
            customDateRange = customDateRange,
            onCustomDateRangeChange = onCustomDateRangeChange,
            onDelete = onDelete,
            onEdit = onEdit,
            onTransactionClick = onTransactionClick,
            startOfWeek = startOfWeek,
            headerContent = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    if (groupIncomeByAccount) {
                        DonutChart(
                            data = chartData,
                            totalAmount = totalIncome,
                            currency = currency,
                            centerLabel = "Total Income",
                            additionalLabel = if (showLoanExcludedLabel) "(loans excluded)" else null
                        )
                    } else {
                         Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Total Income",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$currency${String.format("%.2f", totalIncome)}",
                                style = MaterialTheme.typography.headlineLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 32.sp
                                ),
                                color = Color(0xFF10b981) // Green
                            )
                            if (showLoanExcludedLabel) {
                                Text(
                                    "(loans excluded)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 0.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Group by Account",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = groupIncomeByAccount,
                            onCheckedChange = onGroupToggle,
                             colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            },
            useGrouping = groupIncomeByAccount,
            state = state,
            expandedIds = expandedIds,
            onToggleExpand = onToggleExpand
        )
    }
}
