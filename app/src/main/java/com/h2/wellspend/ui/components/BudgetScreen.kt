package com.h2.wellspend.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.h2.wellspend.data.Budget
import com.h2.wellspend.data.BudgetPeriod
import com.h2.wellspend.data.BudgetWithCategory
import com.h2.wellspend.data.Category
import com.h2.wellspend.data.SystemCategory
import com.h2.wellspend.data.TimeRange
import com.h2.wellspend.data.Transaction
import com.h2.wellspend.data.TransactionType
import com.h2.wellspend.ui.getGroupedItemBackgroundShape
import com.h2.wellspend.ui.getGroupedItemShape
import com.h2.wellspend.ui.getIconByName
import com.h2.wellspend.ui.performWiggle
import com.h2.wellspend.ui.theme.cardBackgroundColor
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.KeyboardUtils
import com.h2.wellspend.utils.MathParser
import com.h2.wellspend.utils.MoneyUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

private fun BudgetPeriod.toTimeRange(): TimeRange = when (this) {
    BudgetPeriod.DAILY -> TimeRange.DAILY
    BudgetPeriod.WEEKLY -> TimeRange.WEEKLY
    BudgetPeriod.MONTHLY -> TimeRange.MONTHLY
    BudgetPeriod.YEARLY -> TimeRange.YEARLY
}

private fun BudgetPeriod.displayLabel(): String =
    name.lowercase(Locale.US).replaceFirstChar { it.uppercase(Locale.US) }

private fun formatBudgetMoney(amount: Double): String {
    val rounded = MoneyUtils.round(amount)
    return if (abs(rounded - rounded.toLong().toDouble()) < 0.005) {
        String.format(Locale.US, "%.0f", rounded)
    } else {
        String.format(Locale.US, "%.2f", rounded)
    }
}

@Composable
fun BudgetScreen(
    budgetsWithCategory: List<BudgetWithCategory>,
    transactions: List<Transaction>,
    categories: List<Category>,
    currency: String,
    excludeLoanTransactions: Boolean,
    startOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    onAddBudget: () -> Unit,
    onEditBudget: (Budget) -> Unit,
    onDeleteBudget: (String) -> Unit
) {
    var budgetToDelete by remember { mutableStateOf<BudgetWithCategory?>(null) }

    val today = remember { LocalDate.now() }
    val othersCategoryId = remember(categories) {
        categories.find { it.systemKey == SystemCategory.Others.name }?.id ?: SystemCategory.Others.name
    }

    val spentByPeriodAndCategory = remember(transactions, excludeLoanTransactions, startOfWeek, othersCategoryId, today) {
        val validExpenses = transactions.filter { tx ->
            tx.transactionType == TransactionType.EXPENSE &&
                (!excludeLoanTransactions || !tx.isLoanTransaction)
        }
        BudgetPeriod.entries.associateWith { period ->
            DateUtils.filterByTimeRange(validExpenses, today, period.toTimeRange(), startOfWeek)
                .groupBy { it.categoryId ?: othersCategoryId }
                .mapValues { (_, list) -> MoneyUtils.sum(list.map { it.amount }) }
        }
    }

    val groupedBudgets = remember(budgetsWithCategory) {
        BudgetPeriod.entries.mapNotNull { period ->
            val items = budgetsWithCategory
                .filter { it.budget.period == period }
                .sortedWith(
                    compareBy<BudgetWithCategory> { it.category?.sortOrder ?: Int.MAX_VALUE }
                        .thenBy { it.category?.name?.lowercase(Locale.US) ?: "" }
                )
            if (items.isNotEmpty()) period to items else null
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddBudget,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Budget")
            }
        },
        contentWindowInsets = WindowInsets.navigationBars
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(top = paddingValues.calculateTopPadding())
        ) {
            if (groupedBudgets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "No budgets set",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap + to add daily, weekly, monthly, or yearly limits for your categories",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 80.dp
                LazyColumn(
                    contentPadding = PaddingValues(
                        top = 12.dp,
                        bottom = 16.dp + bottomPadding
                    )
                ) {
                    groupedBudgets.forEachIndexed { sectionIndex, (period, periodItems) ->
                        item(key = "header_${period.name}") {
                            if (sectionIndex > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(period.name)
                                Text(
                                    text = DateUtils.formatDateForRange(today, period.toTimeRange(), startOfWeek),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }

                        itemsIndexed(
                            items = periodItems,
                            key = { _, item -> item.budget.id }
                        ) { index, item ->
                            val spent = spentByPeriodAndCategory[period]?.get(item.budget.categoryId) ?: 0.0
                            BudgetCardItem(
                                item = item,
                                spent = spent,
                                currency = currency,
                                onEdit = { onEditBudget(item.budget) },
                                onDelete = { budgetToDelete = item },
                                shape = getGroupedItemShape(index, periodItems.size),
                                backgroundShape = getGroupedItemBackgroundShape(index, periodItems.size),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 1.dp)
                            )
                        }
                    }

                    item(key = "footer_hint") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp, bottom = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Swipe left/right to edit or delete.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (budgetToDelete != null) {
        val target = budgetToDelete!!
        val catName = target.category?.name ?: "this category"
        val periodName = target.budget.period.displayLabel().lowercase(Locale.US)
        AlertDialog(
            onDismissRequest = { budgetToDelete = null },
            title = { Text("Delete Budget") },
            text = {
                Text("Are you sure you want to delete the $periodName budget for '$catName'?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBudget(target.budget.id)
                        budgetToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { budgetToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BudgetCardItem(
    item: BudgetWithCategory,
    spent: Double,
    currency: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    shape: Shape,
    backgroundShape: Shape,
    modifier: Modifier = Modifier
) {
    val budget = item.budget
    val category = item.category
    val categoryName = category?.name ?: "Unknown Category"
    val categoryColor = category?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary

    val limit = budget.limitAmount.coerceAtLeast(0.01)
    val rawRatio = (spent / limit).toFloat()
    val progress = rawRatio.coerceIn(0f, 1f)
    val percentUsed = (rawRatio * 100f).roundToInt()
    val isOverBudget = spent > budget.limitAmount
    val diff = MoneyUtils.subtract(budget.limitAmount, spent)
    val barColor = if (isOverBudget) MaterialTheme.colorScheme.error else categoryColor

    val density = LocalDensity.current
    val context = LocalContext.current
    val actionWidth = 70.dp
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
    ) {
        // Background Swipe Actions
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(cardBackgroundColor())
                .clip(backgroundShape)
        ) {
            // Left Action (Edit)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(actionWidth + 24.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable {
                        scope.launch { offsetX.animateTo(0f) }
                        onEdit()
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(modifier = Modifier.width(actionWidth), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            // Right Action (Delete)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(actionWidth + 24.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.error)
                    .clickable {
                        scope.launch { offsetX.animateTo(0f) }
                        onDelete()
                    },
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(modifier = Modifier.width(actionWidth), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.onError
                    )
                }
            }
        }

        // Foreground Card Content
        Column(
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
                .combinedClickable(
                    onClick = {
                        scope.launch { performWiggle(offsetX, actionWidthPx, context) }
                    },
                    onLongClick = {
                        scope.launch { performWiggle(offsetX, actionWidthPx, context) }
                    }
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(categoryColor.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getIconByName(category?.iconName ?: "Label"),
                            contentDescription = categoryName,
                            tint = categoryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(categoryColor.copy(alpha = 0.12f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = budget.period.displayLabel(),
                                style = MaterialTheme.typography.labelSmall,
                                color = categoryColor,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "$currency${formatBudgetMoney(spent)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "of $currency${formatBudgetMoney(budget.limitAmount)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$percentUsed% used",
                    style = MaterialTheme.typography.bodySmall,
                    color = barColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = if (isOverBudget) {
                        "Over by $currency${formatBudgetMoney(abs(diff))}"
                    } else {
                        "$currency${formatBudgetMoney(diff)} left"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isOverBudget) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp,
                    fontWeight = if (isOverBudget) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetInputScreen(
    initialBudget: Budget?,
    existingBudgets: List<Budget>,
    categories: List<Category>,
    currency: String,
    startOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    onSave: (Budget) -> Unit
) {
    val isEditMode = initialBudget != null
    val today = remember { LocalDate.now() }

    val budgetableCategories = remember(categories) {
        categories.filter { cat ->
            cat.systemKey != SystemCategory.Loan.name &&
                cat.systemKey != SystemCategory.TransactionFee.name &&
                cat.systemKey != SystemCategory.BalanceAdjustment.name
        }
    }

    var limitFieldValue by remember(initialBudget?.id) {
        val initialText = initialBudget?.limitAmount?.let {
            String.format(Locale.US, "%.2f", it).trimEnd('0').trimEnd('.')
        } ?: ""
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    val limitText = limitFieldValue.text
    var selectedPeriod by remember(initialBudget?.id) {
        mutableStateOf(initialBudget?.period ?: BudgetPeriod.MONTHLY)
    }
    var selectedCategoryId by remember(initialBudget?.id) {
        mutableStateOf(initialBudget?.categoryId)
    }

    // Track conflicts against all other budgets (excluding the one currently being edited)
    val otherBudgets = remember(existingBudgets, initialBudget?.id) {
        existingBudgets.filter { it.id != initialBudget?.id }
    }

    val usedCategoryIdsForSelectedPeriod = remember(otherBudgets, selectedPeriod) {
        otherBudgets.filter { it.period == selectedPeriod }.map { it.categoryId }.toSet()
    }

    val existingBudgetsForSelectedCategory = remember(otherBudgets, selectedCategoryId) {
        if (selectedCategoryId == null) emptyList()
        else otherBudgets.filter { it.categoryId == selectedCategoryId }
            .sortedBy { it.period.ordinal }
    }

    val usedPeriodsForSelectedCategory = remember(existingBudgetsForSelectedCategory) {
        existingBudgetsForSelectedCategory.map { it.period }.toSet()
    }

    val hasDuplicateConflict = !isEditMode && selectedCategoryId != null &&
        usedCategoryIdsForSelectedPeriod.contains(selectedCategoryId)

    val selectedCategory = remember(categories, selectedCategoryId) {
        categories.find { it.id == selectedCategoryId }
    }

    val parsedAmount: Double? = remember(limitText) {
        if (limitText.isBlank()) null
        else if (MathParser.hasMathOperator(limitText)) {
            if (MathParser.areParenthesesCorrect(limitText)) MathParser.evaluate(limitText) else null
        } else {
            limitText.toDoubleOrNull()
        }
    }

    val isAmountValid = parsedAmount != null && parsedAmount > 0.0
    val canSave = selectedCategoryId != null && !hasDuplicateConflict && isAmountValid

    val submitSave = {
        val amt = parsedAmount
        val catId = selectedCategoryId
        if (amt != null && amt > 0.0 && catId != null && !hasDuplicateConflict) {
            val updatedBudget = if (initialBudget != null) {
                initialBudget.copy(limitAmount = MoneyUtils.round(amt))
            } else {
                Budget(
                    id = UUID.randomUUID().toString(),
                    categoryId = catId,
                    limitAmount = MoneyUtils.round(amt),
                    period = selectedPeriod
                )
            }
            onSave(updatedBudget)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        var isAbcKeyboard by remember { mutableStateOf(false) }
        var isFocused by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }
        val keyboardController = LocalSoftwareKeyboardController.current

        LaunchedEffect(initialBudget?.id) {
            if (isEditMode) {
                delay(150)
                focusRequester.requestFocus()
                keyboardController?.show()
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Big Limit Amount Input (consistent with AccountInputScreen / LoanInputScreen / TransactionForm)
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp)
                ) {
                    Text(
                        text = "Spending Limit",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = currency,
                            style = TextStyle(
                                fontSize = 36.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        BasicTextField(
                            value = limitFieldValue,
                            onValueChange = { newValue ->
                                val filtered = newValue.text.filter {
                                    it.isDigit() || it == '.' || it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' || it == ' '
                                }
                                limitFieldValue = if (filtered == newValue.text) {
                                    newValue
                                } else {
                                    newValue.copy(
                                        text = filtered,
                                        selection = TextRange(newValue.selection.start.coerceAtMost(filtered.length))
                                    )
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Start,
                                color = if (MathParser.hasMathOperator(limitText) && !MathParser.areParenthesesCorrect(limitText)) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            ),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (limitText.isEmpty()) {
                                        Text(
                                            text = "0",
                                            style = TextStyle(
                                                fontSize = 56.sp,
                                                fontWeight = FontWeight.Bold,
                                                textAlign = TextAlign.Start,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            singleLine = true,
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (isAbcKeyboard) KeyboardType.Text else KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (canSave) {
                                        keyboardController?.hide()
                                        submitSave()
                                    }
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .onFocusChanged { isFocused = it.isFocused }
                        )
                    }

                    if (MathParser.hasMathOperator(limitText)) {
                        val evalResult = MathParser.evaluate(limitText)
                        if (evalResult != null) {
                            if (evalResult > 0.0) {
                                Text(
                                    text = "= $currency${String.format(Locale.US, "%.2f", evalResult)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(top = 4.dp, start = 44.dp)
                                )
                            } else {
                                Text(
                                    text = "= $currency${String.format(Locale.US, "%.2f", evalResult)} (Must be greater than 0)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 4.dp, start = 44.dp)
                                )
                            }
                        }
                    }
                }

                if (isEditMode) {
                    // Read-only Budget Details (Category & Date Window locked while editing)
                    val categoryColor = selectedCategory?.let { Color(it.color) } ?: MaterialTheme.colorScheme.primary
                    val categoryName = selectedCategory?.name ?: "Unknown Category"
                    val lockedPeriod = initialBudget!!.period
                    val activeWindowText = remember(lockedPeriod, today, startOfWeek) {
                        DateUtils.formatDateForRange(today, lockedPeriod.toTimeRange(), startOfWeek)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader("BUDGET DETAILS")

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            // Category Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(getGroupedItemShape(0, 2))
                                    .background(cardBackgroundColor())
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(categoryColor.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = getIconByName(selectedCategory?.iconName ?: "Label"),
                                        contentDescription = categoryName,
                                        tint = categoryColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Category",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = categoryName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Date Window / Period Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(getGroupedItemShape(1, 2))
                                    .background(cardBackgroundColor())
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DateRange,
                                        contentDescription = "Date Window",
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Date Window",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lockedPeriod.displayLabel(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = activeWindowText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Show other existing limits on this category for reference
                        val otherLimits = existingBudgetsForSelectedCategory.filter { it.period != lockedPeriod }
                        if (otherLimits.isNotEmpty()) {
                            val summary = otherLimits.joinToString(" • ") {
                                "${it.period.displayLabel()}: $currency${formatBudgetMoney(it.limitAmount)}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Other $categoryName limits: $summary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = "Category and date window cannot be changed when editing a budget.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                } else {
                    // Period Selector
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Budget Period",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BudgetPeriod.entries.forEach { period ->
                                val isSelected = selectedPeriod == period
                                val isTakenForSelectedCat = usedPeriodsForSelectedCategory.contains(period)
                                val bgColor = when {
                                    isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.errorContainer
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    else -> cardBackgroundColor()
                                }
                                val borderColor = when {
                                    isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.error
                                    isSelected -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                                val contentColor = when {
                                    isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.onErrorContainer
                                    isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                    isTakenForSelectedCat -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { selectedPeriod = period },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isTakenForSelectedCat) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 4.dp, end = 4.dp)
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isSelected && hasDuplicateConflict) MaterialTheme.colorScheme.error
                                                    else MaterialTheme.colorScheme.outlineVariant
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Already set",
                                                tint = if (isSelected && hasDuplicateConflict) MaterialTheme.colorScheme.onError
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(9.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = period.displayLabel(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = contentColor,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }

                        // Show other existing period budgets for the selected category (helpful context when layering Daily/Weekly/Monthly)
                        val nonConflictingExisting = existingBudgetsForSelectedCategory.filter { it.period != selectedPeriod }
                        if (selectedCategory != null && nonConflictingExisting.isNotEmpty() && !hasDuplicateConflict) {
                            val summary = nonConflictingExisting.joinToString(" • ") {
                                "${it.period.displayLabel()}: $currency${formatBudgetMoney(it.limitAmount)}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Other ${selectedCategory.name} limits: $summary",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Inline Duplicate Conflict Error
                        if (hasDuplicateConflict && selectedCategory != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
                                    .border(
                                        1.dp,
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${selectedCategory.name} already has a ${selectedPeriod.displayLabel().lowercase(Locale.US)} budget. Choose another period or category.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }

                    // Category Selector Grid (4 columns matching TransactionForm aesthetic)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedCategory != null) {
                                Text(
                                    text = selectedCategory.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        val rows = remember(budgetableCategories) {
                            budgetableCategories.chunked(4)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            rows.forEach { rowCategories ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowCategories.forEach { cat ->
                                        val isSelected = selectedCategoryId == cat.id
                                        val isAlreadySetForPeriod = usedCategoryIdsForSelectedPeriod.contains(cat.id)
                                        val catColor = Color(cat.color)

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(74.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(
                                                    when {
                                                        isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.errorContainer
                                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                        else -> cardBackgroundColor()
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = when {
                                                        isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.error
                                                        isSelected -> MaterialTheme.colorScheme.primary
                                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                                    },
                                                    shape = RoundedCornerShape(16.dp)
                                                )
                                                .clickable { selectedCategoryId = cat.id }
                                                .alpha(if (isAlreadySetForPeriod && !isSelected) 0.55f else 1f)
                                                .padding(horizontal = 4.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isAlreadySetForPeriod) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isSelected) MaterialTheme.colorScheme.error
                                                            else MaterialTheme.colorScheme.outlineVariant
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Already set",
                                                        tint = if (isSelected) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(
                                                    imageVector = getIconByName(cat.iconName),
                                                    contentDescription = cat.name,
                                                    tint = when {
                                                        isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.onErrorContainer
                                                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                        else -> catColor
                                                    },
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                Text(
                                                    text = cat.name,
                                                    style = TextStyle(fontSize = 10.sp),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = when {
                                                        isSelected && hasDuplicateConflict -> MaterialTheme.colorScheme.onErrorContainer
                                                        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }

                                    // Fill empty slots in last row so tiles stay uniform width
                                    repeat(4 - rowCategories.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Save Button (consistent with LoanInputScreen & AccountInputScreen)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp)
            ) {
                Button(
                    onClick = { submitSave() },
                    enabled = canSave,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (initialBudget != null) "Update Budget" else "Save Budget",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Floating Abc/123 Keyboard Toggle for MathParser expressions
        val isKeyboardVisible = KeyboardUtils.keyboardAsState().value
        if (isFocused && isKeyboardVisible) {
            Surface(
                onClick = {
                    isAbcKeyboard = !isAbcKeyboard
                    focusRequester.requestFocus()
                },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .imePadding()
                    .padding(16.dp),
                shadowElevation = 6.dp
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isAbcKeyboard) "123" else "Abc",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
