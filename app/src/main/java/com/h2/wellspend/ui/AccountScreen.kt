package com.h2.wellspend.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.h2.wellspend.data.Account
import com.h2.wellspend.data.AccountFeeConfig
import com.h2.wellspend.data.AccountWithFeeConfigs
import com.h2.wellspend.data.TimeRange
import com.h2.wellspend.data.Transaction
import com.h2.wellspend.data.TransactionType
import com.h2.wellspend.ui.theme.cardBackgroundColor
import com.h2.wellspend.utils.MathParser
import com.h2.wellspend.utils.MoneyUtils
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun AccountScreen(
    accounts: List<AccountWithFeeConfigs>,
    balances: Map<String, Double>,
    filteredTransactions: List<Transaction>,
    currency: String,
    currentDate: LocalDate,
    onDateChange: (LocalDate) -> Unit,
    timeRange: TimeRange,
    onTimeRangeChange: (TimeRange) -> Unit,
    customDateRange: Pair<LocalDate, LocalDate>? = null,
    onCustomDateRangeChange: (Pair<LocalDate, LocalDate>) -> Unit = {},
    startOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    onDeleteAccount: (Account) -> Unit,
    onReorder: (List<Account>) -> Unit,
    onAddAccount: () -> Unit,
    onEditAccount: (AccountWithFeeConfigs) -> Unit
) {
    var accountToDelete by remember { mutableStateOf<Account?>(null) }
    var isReorderMode by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddAccount) {
                Icon(Icons.Default.Add, contentDescription = "Add Account")
            }
        },
        contentWindowInsets = WindowInsets.navigationBars
    ) { padding ->
        if (accounts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No accounts yet. Add one to track balances.", color = MaterialTheme.colorScheme.secondary)
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 150.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    item {
                        com.h2.wellspend.ui.components.DateSelector(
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            FilterChip(
                                selected = isReorderMode,
                                onClick = { isReorderMode = !isReorderMode },
                                label = { Text(if (isReorderMode) "Done" else "Reorder") },
                                leadingIcon = if (isReorderMode) {
                                    { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                                } else {
                                    { Icon(Icons.Default.SwapVert, null, modifier = Modifier.size(16.dp)) }
                                }
                            )
                        }
                    }
                    itemsIndexed(accounts, key = { _, item -> item.account.id }) { index, accountWithFees ->
                        val account = accountWithFees.account
                        val shape = getGroupedItemShape(index, accounts.size)
                        val backgroundShape = getGroupedItemBackgroundShape(index, accounts.size)

                        val accountTransactions = filteredTransactions.filter {
                            it.accountId == account.id || it.transferTargetAccountId == account.id
                        }

                        val inflow = MoneyUtils.sum(
                            accountTransactions.map {
                                when {
                                    it.transactionType == TransactionType.INCOME && it.accountId == account.id -> it.amount
                                    it.transactionType == TransactionType.TRANSFER && it.transferTargetAccountId == account.id -> it.amount
                                    else -> 0.0
                                }
                            }
                        )

                        val outflow = MoneyUtils.sum(
                            accountTransactions.map {
                                if (it.accountId == account.id) {
                                    when (it.transactionType) {
                                        TransactionType.EXPENSE -> it.amount + it.feeAmount
                                        TransactionType.TRANSFER -> it.amount + it.feeAmount
                                        TransactionType.INCOME -> it.feeAmount
                                    }
                                } else 0.0
                            }
                        )

                        Box(
                            modifier = Modifier
                                .animateItemPlacement()
                                .padding(vertical = 1.dp)
                                .padding(horizontal = 16.dp)
                        ) {
                            AccountItem(
                                account = account,
                                balance = balances[account.id] ?: account.initialBalance,
                                monthlyInflow = inflow,
                                monthlyOutflow = outflow,
                                currency = currency,
                                isReorderMode = isReorderMode,
                                canMoveUp = index > 0,
                                canMoveDown = index < accounts.size - 1,
                                onEdit = { onEditAccount(accountWithFees) },
                                onDelete = { accountToDelete = account },
                                shape = shape,
                                backgroundShape = backgroundShape,
                                onMoveUp = {
                                    if (index > 0) {
                                        val newList = accounts.map { it.account }.toMutableList()
                                        val item = newList.removeAt(index)
                                        newList.add(index - 1, item)
                                        onReorder(newList)
                                    }
                                },
                                onMoveDown = {
                                    if (index < accounts.size - 1) {
                                        val newList = accounts.map { it.account }.toMutableList()
                                        val item = newList.removeAt(index)
                                        newList.add(index + 1, item)
                                        onReorder(newList)
                                    }
                                }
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
                                text = if (isReorderMode) "Use arrows to reorder" else "Swipe to edit/delete • Tap Reorder to change order",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        if (accountToDelete != null) {
            AlertDialog(
                onDismissRequest = { accountToDelete = null },
                title = { Text("Delete Account") },
                text = {
                    Text(
                        "Are you sure you want to delete '${accountToDelete?.name}'?\n\n" +
                            "Existing transactions (including loans and income history) will be preserved and unlinked from this account. " +
                            "Recurring transfers using this account will be paused."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            accountToDelete?.let { onDeleteAccount(it) }
                            accountToDelete = null
                        }
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { accountToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountItem(
    account: Account,
    balance: Double,
    monthlyInflow: Double,
    monthlyOutflow: Double,
    currency: String,
    isReorderMode: Boolean = false,
    canMoveUp: Boolean = true,
    canMoveDown: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    shape: Shape = RoundedCornerShape(12.dp),
    backgroundShape: Shape = shape,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val actionWidth = 80.dp
    val actionWidthPx = with(density) { actionWidth.toPx() }
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isReorderMode) {
        if (isReorderMode) {
            offsetX.animateTo(0f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(shape)
    ) {
        if (!isReorderMode) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(cardBackgroundColor())
                    .clip(backgroundShape)
            ) {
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
                        Icon(Icons.Default.Edit, "Edit", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }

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
                        Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.onError)
                    }
                }
            }
        }

        val context = androidx.compose.ui.platform.LocalContext.current

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .then(
                    if (!isReorderMode) {
                        Modifier.draggable(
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
                        ).combinedClickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                scope.launch { performWiggle(offsetX, actionWidthPx, context) }
                            },
                            onLongClick = {
                                scope.launch { performWiggle(offsetX, actionWidthPx, context) }
                            }
                        )
                    } else Modifier
                )
                .fillMaxWidth()
                .background(cardBackgroundColor(), shape)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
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
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = account.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (monthlyInflow > 0 || monthlyOutflow > 0) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (monthlyInflow > 0) {
                                    Text(
                                        text = "+$currency${String.format("%.0f", monthlyInflow)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF4CAF50),
                                        fontSize = 11.sp
                                    )
                                    if (monthlyOutflow > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                }
                                if (monthlyOutflow > 0) {
                                    Text(
                                        text = "-$currency${String.format("%.0f", monthlyOutflow)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                if (isReorderMode) {
                    Row {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(enabled = canMoveUp, onClick = onMoveUp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                "Move Up",
                                tint = if (canMoveUp) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clickable(enabled = canMoveDown, onClick = onMoveDown),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                "Move Down",
                                tint = if (canMoveDown) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                            )
                        }
                    }
                } else {
                    Text(
                        text = "$currency${String.format("%.2f", balance)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 18.sp
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountInputScreen(
    accountWithFees: AccountWithFeeConfigs?,
    currentBalance: Double? = null,
    currency: String,
    onSave: (Account, List<AccountFeeConfig>, Double?) -> Unit
) {
    val account = accountWithFees?.account
    val draftAccountId = remember(account?.id) { account?.id ?: UUID.randomUUID().toString() }

    var name by remember(account?.id) { mutableStateOf(account?.name ?: "") }

    var displayBalance by remember(account?.id, currentBalance) {
        mutableStateOf(
            if (account != null) {
                val bal = currentBalance ?: account.initialBalance
                String.format(Locale.US, "%.2f", bal).trimEnd('0').trimEnd('.')
            } else ""
        )
    }

    var feeConfigs by remember(account?.id) {
        mutableStateOf(accountWithFees?.sortedFeeConfigs ?: emptyList())
    }
    var showFeeInput by remember { mutableStateOf(false) }
    var newFeeName by remember { mutableStateOf("") }
    var newFeeValue by remember { mutableStateOf("") }
    var newFeeIsPercent by remember { mutableStateOf(true) }

    val isDuplicateFeeName = newFeeName.trim().isNotEmpty() &&
        feeConfigs.any { it.name.equals(newFeeName.trim(), ignoreCase = true) }

    Box(modifier = Modifier.fillMaxSize()) {
        var isAbcKeyboard by remember { mutableStateOf(false) }
        var isFocused by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }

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
                    .padding(top = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                ) {
                    Text(
                        text = if (account == null) "Initial Balance" else "Current Balance",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = currency,
                                style = TextStyle(fontSize = 36.sp, color = MaterialTheme.colorScheme.onSurfaceVariant),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            androidx.compose.foundation.text.BasicTextField(
                                value = displayBalance,
                                onValueChange = { newValue ->
                                    displayBalance = newValue.filter {
                                        it.isDigit() || it == '.' || it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' || it == ' '
                                    }
                                },
                                textStyle = TextStyle(
                                    fontSize = 56.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Start,
                                    color = if (MathParser.hasMathOperator(displayBalance) && !MathParser.areParenthesesCorrect(displayBalance)) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                ),
                                decorationBox = { innerTextField ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (displayBalance.isEmpty()) {
                                            Text(
                                                "0",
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
                                    keyboardType = if (isAbcKeyboard) KeyboardType.Text else KeyboardType.Decimal
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .onFocusChanged { isFocused = it.isFocused }
                            )
                        }
                    }
                    if (MathParser.hasMathOperator(displayBalance)) {
                        val evalResult = MathParser.evaluate(displayBalance)
                        if (evalResult != null) {
                            val resultText = if (evalResult >= 0.0) {
                                "= $currency${String.format("%.2f", evalResult)}"
                            } else {
                                "= -$currency${String.format("%.2f", abs(evalResult))}"
                            }
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp, start = 48.dp)
                            )
                        }
                    }
                    if (account != null) {
                        Text(
                            text = "Editing this will create a balance adjustment transaction",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Account Name",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                HorizontalDivider()
                Text("Transaction Fees", style = MaterialTheme.typography.titleMedium)

                feeConfigs.forEachIndexed { index, config ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${config.name}: ${config.value}${if (config.isPercentage) "%" else ""}")
                        IconButton(onClick = {
                            feeConfigs = feeConfigs.toMutableList().also { it.removeAt(index) }
                        }) {
                            Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                if (showFeeInput) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                            .padding(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newFeeName,
                                onValueChange = { newFeeName = it },
                                label = { Text("Fee Name") },
                                isError = isDuplicateFeeName,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = newFeeValue,
                                onValueChange = { newFeeValue = it },
                                label = { Text("Value") },
                                modifier = Modifier.width(80.dp),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clickable { newFeeIsPercent = !newFeeIsPercent }
                                    .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(8.dp))
                                    .padding(8.dp)
                            ) {
                                Text(
                                    if (newFeeIsPercent) "%" else currency,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            IconButton(
                                enabled = newFeeName.trim().isNotEmpty() &&
                                    !isDuplicateFeeName &&
                                    (newFeeValue.toDoubleOrNull()?.let { it >= 0.0 } == true),
                                onClick = {
                                    val value = newFeeValue.toDoubleOrNull() ?: return@IconButton
                                    val newConfig = AccountFeeConfig(
                                        id = UUID.randomUUID().toString(),
                                        accountId = draftAccountId,
                                        name = newFeeName.trim(),
                                        value = value,
                                        isPercentage = newFeeIsPercent,
                                        sortOrder = feeConfigs.size
                                    )
                                    feeConfigs = feeConfigs + newConfig
                                    newFeeName = ""
                                    newFeeValue = ""
                                    showFeeInput = false
                                }
                            ) {
                                Icon(Icons.Default.Check, "Add")
                            }
                        }
                        if (isDuplicateFeeName) {
                            Text(
                                text = "A fee rule with this name already exists on this account",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                } else {
                    TextButton(onClick = { showFeeInput = true }) {
                        Icon(Icons.Default.Add, null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add Fee Rule")
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            val bal = (if (MathParser.hasMathOperator(displayBalance)) {
                                MathParser.evaluate(displayBalance)
                            } else {
                                displayBalance.toDoubleOrNull()
                            }) ?: 0.0
                            if (account == null) {
                                onSave(
                                    Account(
                                        id = draftAccountId,
                                        name = name.trim(),
                                        initialBalance = MoneyUtils.round(bal)
                                    ),
                                    feeConfigs,
                                    null
                                )
                            } else {
                                val current = currentBalance ?: account.initialBalance
                                val diff = MoneyUtils.subtract(bal, current)
                                val adjustment = if (abs(diff) > 0.009) diff else null
                                onSave(account.copy(name = name.trim()), feeConfigs, adjustment)
                            }
                        }
                    },
                    enabled = name.isNotBlank() && (displayBalance.isEmpty() || if (MathParser.hasMathOperator(displayBalance)) {
                        MathParser.areParenthesesCorrect(displayBalance) && MathParser.evaluate(displayBalance) != null
                    } else {
                        displayBalance.toDoubleOrNull() != null
                    }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Save Account", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        val isKeyboardVisible = com.h2.wellspend.utils.KeyboardUtils.keyboardAsState().value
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
