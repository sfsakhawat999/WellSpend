package com.h2.wellspend.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.h2.wellspend.data.Account
import com.h2.wellspend.data.Budget
import com.h2.wellspend.data.BudgetPeriod
import com.h2.wellspend.data.Category
import com.h2.wellspend.data.Loan
import com.h2.wellspend.data.SystemCategory
import com.h2.wellspend.data.TimeRange
import com.h2.wellspend.data.Transaction
import com.h2.wellspend.data.TransactionType
import com.h2.wellspend.ui.getGroupedItemBackgroundShape
import com.h2.wellspend.ui.getGroupedItemShape
import com.h2.wellspend.ui.getIconByName
import com.h2.wellspend.ui.theme.cardBackgroundColor
import com.h2.wellspend.utils.MoneyUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

enum class GroupingMode {
    CATEGORY, ACCOUNT
}

private sealed interface ExpenseDisplayRow {
    val stableKey: String

    data class Regular(val transaction: Transaction) : ExpenseDisplayRow {
        override val stableKey: String get() = transaction.id
    }

    data class FeeEntry(val parent: Transaction) : ExpenseDisplayRow {
        override val stableKey: String get() = "fee_${parent.id}"
    }

    data class AccountFeeSummary(val accountId: String?, val totalFees: Double) : ExpenseDisplayRow {
        override val stableKey: String get() = "total_fees_${accountId ?: "unassigned"}"
    }
}

private fun String.capitalizeLabel(): String =
    replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

private fun Budget.matchesTimeRange(timeRange: TimeRange): Boolean = when (period) {
    BudgetPeriod.DAILY -> timeRange == TimeRange.DAILY
    BudgetPeriod.WEEKLY -> timeRange == TimeRange.WEEKLY
    BudgetPeriod.MONTHLY -> timeRange == TimeRange.MONTHLY
    BudgetPeriod.YEARLY -> timeRange == TimeRange.YEARLY
}

@Composable
fun ExpenseList(
    expenses: List<Transaction>,
    categories: List<Category>,
    accounts: List<Account>,
    loans: List<Loan>,
    budgets: List<Budget> = emptyList(),
    currency: String,
    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,
    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit = {},
    state: LazyListState = rememberLazyListState(),
    headerContent: @Composable () -> Unit = {},
    groupingMode: GroupingMode = GroupingMode.CATEGORY,
    onGroupingChange: (GroupingMode) -> Unit = {},
    startOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    expandedIds: List<String> = emptyList(),
    onToggleExpand: (String) -> Unit = {}
) {
    fun getAccountColor(accountId: String): Color {
        val accountColors = listOf(
            Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFFC107), Color(0xFFE91E63),
            Color(0xFF9C27B0), Color(0xFF00BCD4), Color(0xFF8BC34A), Color(0xFFFF5722),
            Color(0xFF795548), Color(0xFF607D8B)
        )
        return accountColors[kotlin.math.abs(accountId.hashCode()) % accountColors.size]
    }

    val feeCategoryId = remember(categories) {
        categories.find { it.systemKey == SystemCategory.TransactionFee.name }?.id
            ?: SystemCategory.TransactionFee.name
    }
    val othersCategoryId = remember(categories) {
        categories.find { it.systemKey == SystemCategory.Others.name }?.id
            ?: SystemCategory.Others.name
    }

    val groupedExpenses = remember(expenses, groupingMode, feeCategoryId, othersCategoryId) {
        when (groupingMode) {
            GroupingMode.CATEGORY -> {
                val buckets = linkedMapOf<String, MutableList<ExpenseDisplayRow>>()
                expenses.forEach { tx ->
                    if (tx.transactionType == TransactionType.EXPENSE) {
                        val catId = tx.categoryId ?: othersCategoryId
                        buckets.getOrPut(catId) { mutableListOf() }.add(ExpenseDisplayRow.Regular(tx))
                    }
                    if (tx.feeAmount > 0.0) {
                        buckets.getOrPut(feeCategoryId) { mutableListOf() }.add(ExpenseDisplayRow.FeeEntry(tx))
                    }
                }
                buckets.map { (catId, rows) ->
                    val sorted = rows.sortedWith(
                        compareByDescending<ExpenseDisplayRow> { row ->
                            when (row) {
                                is ExpenseDisplayRow.Regular -> row.transaction.date
                                is ExpenseDisplayRow.FeeEntry -> row.parent.date
                                is ExpenseDisplayRow.AccountFeeSummary -> ""
                            }
                        }.thenByDescending { row ->
                            when (row) {
                                is ExpenseDisplayRow.Regular -> row.transaction.time ?: ""
                                is ExpenseDisplayRow.FeeEntry -> row.parent.time ?: ""
                                is ExpenseDisplayRow.AccountFeeSummary -> ""
                            }
                        }.thenByDescending { row ->
                            when (row) {
                                is ExpenseDisplayRow.Regular -> row.transaction.createdAt
                                is ExpenseDisplayRow.FeeEntry -> row.parent.createdAt
                                is ExpenseDisplayRow.AccountFeeSummary -> Long.MIN_VALUE
                            }
                        }
                    )
                    val total = MoneyUtils.sum(
                        sorted.map { row ->
                            when (row) {
                                is ExpenseDisplayRow.Regular -> row.transaction.amount
                                is ExpenseDisplayRow.FeeEntry -> row.parent.feeAmount
                                is ExpenseDisplayRow.AccountFeeSummary -> row.totalFees
                            }
                        }
                    )
                    catId to (total to sorted)
                }.sortedByDescending { it.second.first }
            }

            GroupingMode.ACCOUNT -> {
                expenses.groupBy { it.accountId }
                    .map { (accountId, list) ->
                        val totalExpense = MoneyUtils.sum(
                            list.filter { it.transactionType == TransactionType.EXPENSE }.map { it.amount }
                        )
                        val totalFees = MoneyUtils.sum(list.map { it.feeAmount })
                        val totalGroup = MoneyUtils.round(totalExpense + totalFees)

                        val rows = list
                            .filter { it.transactionType == TransactionType.EXPENSE }
                            .sortedWith(
                                compareByDescending<Transaction> { it.date }
                                    .thenByDescending { it.time ?: "" }
                                    .thenByDescending { it.createdAt }
                            )
                            .map<Transaction, ExpenseDisplayRow> { ExpenseDisplayRow.Regular(it) }
                            .toMutableList()

                        if (totalFees > 0.0) {
                            rows.add(ExpenseDisplayRow.AccountFeeSummary(accountId, totalFees))
                        }

                        (accountId ?: "unassigned_account") to (totalGroup to rows)
                    }
                    .sortedByDescending { it.second.first }
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        LazyColumn(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(
                bottom = 96.dp + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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

            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    headerContent()
                }
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Group by:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 8.dp)
                    )

                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                RoundedCornerShape(8.dp)
                            )
                    ) {
                        listOf(GroupingMode.CATEGORY, GroupingMode.ACCOUNT).forEach { mode ->
                            val isSelected = groupingMode == mode
                            val bgColor = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent
                            val textColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

                            Box(
                                modifier = Modifier
                                    .clickable { onGroupingChange(mode) }
                                    .background(bgColor)
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = mode.name.lowercase().capitalizeLabel(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = textColor,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            if (groupedExpenses.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No expenses recorded for this period.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(groupedExpenses, key = { it.first }) { (groupKey, data) ->
                    val (total, items) = data

                    val displayCategory = if (groupingMode == GroupingMode.CATEGORY) {
                        categories.find { it.id == groupKey }
                            ?: Category(
                                id = groupKey,
                                name = groupKey,
                                iconName = "Label",
                                color = 0xFF9ca3af,
                                isSystem = false
                            )
                    } else {
                        val account = accounts.find { it.id == groupKey }
                        if (account != null) {
                            Category(
                                id = account.id,
                                name = account.name,
                                iconName = "Bank",
                                color = getAccountColor(account.id).toArgb().toLong(),
                                isSystem = false
                            )
                        } else {
                            Category(
                                id = "unassigned_account",
                                name = "Unassigned Account",
                                iconName = "Money",
                                color = 0xFF9ca3af,
                                isSystem = false
                            )
                        }
                    }

                    // Budgets apply in Category mode and match both category and configured BudgetPeriod
                    val displayBudget = if (groupingMode == GroupingMode.CATEGORY) {
                        budgets.find { it.categoryId == displayCategory.id && it.matchesTimeRange(timeRange) }
                    } else null

                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ExpenseCategoryItem(
                            category = displayCategory,
                            total = total,
                            items = items,
                            accounts = accounts,
                            loans = loans,
                            currency = currency,
                            budget = displayBudget,
                            onDelete = onDelete,
                            onEdit = onEdit,
                            onTransactionClick = onTransactionClick,
                            isExpanded = expandedIds.contains(groupKey),
                            onToggleExpand = { onToggleExpand(groupKey) }
                        )
                    }
                }
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Swipe left/right to edit or delete",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpenseCategoryItem(
    category: Category,
    total: Double,
    items: List<ExpenseDisplayRow>,
    accounts: List<Account>,
    loans: List<Loan>,
    currency: String,
    budget: Budget? = null,
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    isExpanded: Boolean = false,
    onToggleExpand: () -> Unit = {}
) {
    val color = Color(category.color)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cardBackgroundColor())
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggleExpand() }
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconByName(category.iconName),
                            contentDescription = category.name,
                            tint = color,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.size(12.dp))
                    Column {
                        Text(
                            text = category.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${items.size} transactions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$currency${String.format("%.2f", total)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.size(12.dp))
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse" else "Expand",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (budget != null && budget.limitAmount > 0.0) {
                val progress = (total / budget.limitAmount).toFloat().coerceIn(0f, 1f)
                val isOverBudget = total > budget.limitAmount
                val uiColor = if (isOverBudget) MaterialTheme.colorScheme.error else color
                val periodLabel = budget.period.name.lowercase().capitalizeLabel()

                Spacer(modifier = Modifier.height(16.dp))

                Column {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = uiColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${(progress * 100).toInt()}% Used",
                            style = MaterialTheme.typography.bodySmall,
                            color = uiColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "$periodLabel Limit: $currency${String.format("%.0f", budget.limitAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(top = 2.dp)
            ) {
                items.forEachIndexed { index, row ->
                    val standardShape = getGroupedItemShape(index, items.size)
                    val shape = if (index == 0) {
                        standardShape.copy(
                            topStart = CornerSize(3.dp),
                            topEnd = CornerSize(3.dp)
                        )
                    } else {
                        standardShape
                    }

                    val standardBgShape = getGroupedItemBackgroundShape(index, items.size)
                    val backgroundShape = if (index == 0) {
                        standardBgShape.copy(
                            topStart = CornerSize(4.dp),
                            topEnd = CornerSize(4.dp)
                        )
                    } else {
                        standardBgShape
                    }

                    key(row.stableKey) {
                        Column(modifier = Modifier.padding(bottom = 2.dp)) {
                            ExpenseRowItem(
                                row = row,
                                currency = currency,
                                accounts = accounts,
                                loans = loans,
                                onDelete = onDelete,
                                onEdit = onEdit,
                                onTransactionClick = onTransactionClick,
                                shape = shape,
                                backgroundShape = backgroundShape
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpenseRowItem(
    row: ExpenseDisplayRow,
    currency: String,
    accounts: List<Account>,
    loans: List<Loan>,
    onDelete: (String) -> Unit,
    onEdit: (Transaction) -> Unit,
    onTransactionClick: (Transaction) -> Unit,
    shape: Shape = RoundedCornerShape(12.dp),
    backgroundShape: Shape = shape
) {
    val tx: Transaction? = when (row) {
        is ExpenseDisplayRow.Regular -> row.transaction
        is ExpenseDisplayRow.FeeEntry -> row.parent
        is ExpenseDisplayRow.AccountFeeSummary -> null
    }
    val isFee = row is ExpenseDisplayRow.FeeEntry
    val isTotalFee = row is ExpenseDisplayRow.AccountFeeSummary
    val isBalanceAdjustment = tx?.isBalanceAdjustment == true
    val isInitialLoanTransaction = tx?.isInitialLoanTransaction == true

    val isNonEditable = isTotalFee || isBalanceAdjustment || isInitialLoanTransaction
    val isNonDeletable = isTotalFee || isFee || isInitialLoanTransaction

    val displayTitle = when (row) {
        is ExpenseDisplayRow.Regular -> row.transaction.title.ifEmpty { "No title" }
        is ExpenseDisplayRow.FeeEntry -> {
            val base = row.parent.title.ifBlank {
                when (row.parent.transactionType) {
                    TransactionType.INCOME -> "Income"
                    TransactionType.TRANSFER -> "Transfer"
                    TransactionType.EXPENSE -> "Expense"
                }
            }
            "Fee for $base"
        }
        is ExpenseDisplayRow.AccountFeeSummary -> "Transaction Fee"
    }

    val displayAmount = when (row) {
        is ExpenseDisplayRow.Regular -> row.transaction.amount
        is ExpenseDisplayRow.FeeEntry -> row.parent.feeAmount
        is ExpenseDisplayRow.AccountFeeSummary -> row.totalFees
    }

    val formattedDate = when (row) {
        is ExpenseDisplayRow.AccountFeeSummary -> "Period Total"
        else -> try {
            LocalDate.parse(tx!!.date.take(10)).format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        } catch (_: Exception) {
            tx?.date ?: ""
        }
    }

    val accountName = tx?.accountId?.let { accId -> accounts.find { it.id == accId }?.name }
    val loanName = tx?.loanId?.let { lId -> loans.find { it.id == lId }?.name }

    val extraInfo = buildString {
        if (isFee && tx != null) {
            when (tx.transactionType) {
                TransactionType.INCOME -> append(" • Income")
                TransactionType.TRANSFER -> append(" • Transfer")
                else -> {}
            }
        }
        if (loanName != null) append(" • Loan: $loanName")
        if (accountName != null) append(" • $accountName")
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val actionWidth = 80.dp
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var isVisible by remember { mutableStateOf(true) }
    var deleteConfirmed by remember { mutableStateOf(false) }

    if (showDeleteDialog && tx != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Expense") },
            text = { Text("Are you sure you want to delete this expense?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteConfirmed = true
                        showDeleteDialog = false
                        isVisible = false
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    LaunchedEffect(isVisible) {
        if (!isVisible && deleteConfirmed && tx != null) {
            delay(300)
            onDelete(tx.id)
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        exit = shrinkVertically() + fadeOut(),
        enter = expandVertically() + fadeIn()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(shape)
        ) {
            val context = androidx.compose.ui.platform.LocalContext.current
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(backgroundShape)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(actionWidth + 24.dp)
                        .fillMaxHeight()
                        .background(if (isNonEditable) Color.Gray else MaterialTheme.colorScheme.primary)
                        .clickable {
                            if (isNonEditable || tx == null) {
                                val msg = when {
                                    isTotalFee -> "This is a calculated summary and cannot be edited"
                                    isInitialLoanTransaction -> "Initial loan transactions cannot be edited"
                                    else -> "Balance adjustments cannot be edited"
                                }
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                onEdit(tx)
                            }
                        },
                    contentAlignment = Alignment.CenterStart
                ) {
                    Box(modifier = Modifier.width(actionWidth), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = if (isNonEditable) Color.DarkGray else MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(actionWidth + 24.dp)
                        .fillMaxHeight()
                        .background(if (isNonDeletable) Color.Gray else MaterialTheme.colorScheme.error)
                        .clickable {
                            if (isNonDeletable) {
                                val msg = when {
                                    isTotalFee -> "This is a calculated summary and cannot be deleted"
                                    isFee -> "Transaction fees cannot be deleted directly"
                                    else -> "Initial loan transactions cannot be deleted"
                                }
                                android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                showDeleteDialog = true
                            }
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(modifier = Modifier.width(actionWidth), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = if (isNonDeletable) Color.DarkGray else MaterialTheme.colorScheme.onError
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                    .draggable(
                        orientation = Orientation.Horizontal,
                        state = rememberDraggableState { delta ->
                            scope.launch {
                                val newValue = (offsetX.value + delta).coerceIn(-actionWidthPx, actionWidthPx)
                                offsetX.snapTo(newValue)
                            }
                        },
                        onDragStopped = {
                            val targetOffset = when {
                                offsetX.value > actionWidthPx / 2 -> actionWidthPx
                                offsetX.value < -actionWidthPx / 2 -> -actionWidthPx
                                else -> 0f
                            }
                            scope.launch { offsetX.animateTo(targetOffset) }
                        }
                    )
                    .fillMaxWidth()
                    .background(cardBackgroundColor(), shape)
                    .clip(shape)
                    .combinedClickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            if (row is ExpenseDisplayRow.Regular) {
                                onTransactionClick(row.transaction)
                            } else if (row is ExpenseDisplayRow.FeeEntry) {
                                onTransactionClick(row.parent)
                            }
                        },
                        onLongClick = {
                            if (row is ExpenseDisplayRow.Regular) {
                                onTransactionClick(row.transaction)
                            }
                        }
                    )
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Column {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = formattedDate + extraInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Text(
                    text = "$currency${String.format("%.2f", displayAmount)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
