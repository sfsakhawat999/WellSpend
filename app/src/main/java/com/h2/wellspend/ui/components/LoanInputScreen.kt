package com.h2.wellspend.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.h2.wellspend.data.AccountWithFeeConfigs
import com.h2.wellspend.data.LoanType
import com.h2.wellspend.data.LoanWithTransactions
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import com.h2.wellspend.utils.MathParser
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun LoanInputScreen(
    initialLoanSummary: LoanWithTransactions? = null,
    accounts: List<AccountWithFeeConfigs>,
    accountBalances: Map<String, Double>,
    currency: String,
    selectedType: LoanType = LoanType.LEND,
    onSave: (String, Double, LoanType, String?, String?, Double, String?, String?, LocalDate, Boolean) -> Unit
) {
    val initialLoan = initialLoanSummary?.loan
    var name by remember { mutableStateOf(initialLoan?.name ?: "") }
    var amount by remember {
        mutableStateOf(
            initialLoanSummary?.initialAmount?.let {
                String.format(java.util.Locale.US, "%.2f", it).trimEnd('0').trimEnd('.')
            } ?: ""
        )
    }
    var description by remember { mutableStateOf(initialLoan?.description ?: "") }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }
    var excludeFromSummary by remember { mutableStateOf(initialLoan?.excludeFromSummary ?: false) }
    var selectedFeeConfigId by remember { mutableStateOf<String?>(null) }
    var selectedFeeConfigName by remember { mutableStateOf<String?>(null) }
    var feeAmount by remember { mutableStateOf("") }
    var isCustomFee by remember { mutableStateOf(false) }

    var showNoAccountConfirmation by remember { mutableStateOf(false) }

    var date by remember {
        mutableStateOf(
            if (initialLoan != null) Instant.ofEpochMilli(initialLoan.createdAt).atZone(ZoneOffset.UTC).toLocalDate()
            else LocalDate.now()
        )
    }

    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )

    val currentAccountWithFees = accounts.find { it.account.id == selectedAccountId }

// Fee calculation moved to FeeSelector interaction

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        var isAbcKeyboard by remember { mutableStateOf(false) }
        var isFocused by remember { mutableStateOf(false) }
        val focusRequester = remember { FocusRequester() }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
        // Header Removed - Handled by MainScreen
        
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Amount Input - Big & Left aligned to match expense form
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp)
            ) {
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
                            value = amount,
                            onValueChange = { newValue ->
                                if (initialLoan == null) {
                                    val filtered = newValue.filter {
                                        it.isDigit() || it == '.' || it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' || it == ' '
                                    }
                                    amount = filtered
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (MathParser.hasMathOperator(amount) && !MathParser.areParenthesesCorrect(amount)) {
                                    MaterialTheme.colorScheme.error
                                } else if (initialLoan == null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                },
                                textAlign = androidx.compose.ui.text.style.TextAlign.Start
                            ),
                            decorationBox = { innerTextField ->
                                Box(contentAlignment = Alignment.CenterStart) {
                                    if (amount.isEmpty()) {
                                        Text(
                                            "0",
                                            style = TextStyle(
                                                fontSize = 56.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Start
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            singleLine = true,
                            enabled = initialLoan == null,
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary),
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
                if (MathParser.hasMathOperator(amount)) {
                    val evalResult = MathParser.evaluate(amount)
                    if (evalResult != null) {
                        if (evalResult >= 0.0) {
                            Text(
                                text = "= $currency${String.format("%.2f", evalResult)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(top = 4.dp, start = 48.dp)
                            )
                        } else {
                            Text(
                                text = "= -$currency${String.format("%.2f", kotlin.math.abs(evalResult))} (Negative amount not allowed)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(top = 4.dp, start = 48.dp)
                            )
                        }
                    }
                }
                if (initialLoan != null) {
                    Text("Initial amount cannot be changed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Name
            OutlinedTextField(
                value = name, 
                onValueChange = { name = it }, 
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                label = { Text("Person / Entity") },
                placeholder = { Text("Who is this loan for?") },
                singleLine = true,
                maxLines = 1,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
            )

            // Type Selector removed (Hoisted to TopAppBar)
            if (initialLoan != null) {
                Text("Loan type cannot be changed after creation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 16.dp))
            }

            // Date
            OutlinedTextField(
                value = date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")),
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).then(if (initialLoan == null) Modifier.clickable { showDatePicker = true } else Modifier),
                shape = RoundedCornerShape(12.dp),
                label = { Text("Date") },
                trailingIcon = { Icon(Icons.Default.DateRange, "Select Date", tint = if (initialLoan == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface.copy(alpha=0.3f)) },
                enabled = false, 
                colors = OutlinedTextFieldDefaults.colors(
                    disabledTextColor = MaterialTheme.colorScheme.onSurface,
                    disabledBorderColor = MaterialTheme.colorScheme.outline,
                    disabledPlaceholderColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledLeadingIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            // Account Section
            if (initialLoan == null) {
                // Account Selector
                val accountLabel = if (selectedType == LoanType.LEND) "Pay From Account" else "Deposit To Account"
                AccountSelector(
                    accounts = accounts.map { it.account },
                    accountBalances = accountBalances,
                    selectedAccountId = selectedAccountId,
                    onAccountSelected = {
                        selectedAccountId = it
                        selectedFeeConfigId = null
                        selectedFeeConfigName = null
                        feeAmount = ""
                        isCustomFee = false
                    },
                    currency = currency,
                    title = accountLabel
                )

                // Fee (Only if Lending AND account is selected)
                if (selectedType == LoanType.LEND && selectedAccountId != null) {
                    Spacer(Modifier.height(16.dp))
                    val parsedAmount = (if (MathParser.hasMathOperator(amount)) MathParser.evaluate(amount) else amount.toDoubleOrNull()) ?: 0.0
                    FeeSelector(
                        feeConfigs = currentAccountWithFees?.sortedFeeConfigs ?: emptyList(),
                        transactionAmount = parsedAmount,
                        currency = currency,
                        selectedFeeConfigId = selectedFeeConfigId,
                        selectedConfigName = selectedFeeConfigName,
                        currentFeeAmount = feeAmount,
                        isCustomFee = isCustomFee,
                        onFeeChanged = { id, n, amt, isCustom ->
                            selectedFeeConfigId = id
                            selectedFeeConfigName = n
                            feeAmount = amt
                            isCustomFee = isCustom
                        }
                    )
                }
            }

            // Exclude from Summary Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { excludeFromSummary = !excludeFromSummary }
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Exclude from homepage summary",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "If enabled, this loan will not be counted in the 'Total Due' and 'Debt Amount' cards on the dashboard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = excludeFromSummary,
                    onCheckedChange = { excludeFromSummary = it }
                )
            }

            // Description (Moved to bottom)
            OutlinedTextField(
                value = description, 
                onValueChange = { description = it }, 
                modifier = Modifier.fillMaxWidth().padding(top=8.dp, bottom = 16.dp),
                shape = RoundedCornerShape(12.dp),
                label = { Text("Description") },
                placeholder = { Text("Optional description") },
                minLines = 3,
                maxLines = 5
            )
        }
        
        // Save Button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp)
        ) {
            // Helper function to perform the save
            val performSave = {
                val amt = if (MathParser.hasMathOperator(amount)) MathParser.evaluate(amount) else amount.toDoubleOrNull()
                val fee = if (selectedAccountId != null) feeAmount.toDoubleOrNull() ?: 0.0 else 0.0
                val finalFeeConfigId = if (selectedAccountId != null && fee > 0.0) selectedFeeConfigId else null
                val finalFeeConfigName = if (selectedAccountId != null && fee > 0.0) selectedFeeConfigName else null
                if (name.isNotBlank() && amt != null) {
                    onSave(name, amt, selectedType, description.ifBlank { null }, selectedAccountId, fee, finalFeeConfigId, finalFeeConfigName, date, excludeFromSummary)
                }
            }
            
            Button(
                onClick = {
                    if (selectedAccountId == null && initialLoan == null) {
                        showNoAccountConfirmation = true
                    } else {
                        performSave()
                    }
                },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = name.isNotBlank() && (if (MathParser.hasMathOperator(amount)) {
                    MathParser.areParenthesesCorrect(amount) && MathParser.evaluate(amount) != null && MathParser.evaluate(amount)!! >= 0.0
                } else {
                    val amtVal = amount.toDoubleOrNull()
                    amtVal != null && amtVal >= 0.0
                })
            ) {
                 Icon(Icons.Default.Check, contentDescription = null)
                 Spacer(Modifier.width(8.dp))
                 Text("Save Loan", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            
            // Confirmation dialog for no account
            if (showNoAccountConfirmation) {
                AlertDialog(
                    onDismissRequest = { showNoAccountConfirmation = false },
                    title = { Text("No Account Selected") },
                    text = { Text("This loan will not be linked to any account and won't affect account balances. Continue?") },
                    confirmButton = {
                        TextButton(onClick = {
                            showNoAccountConfirmation = false
                            performSave()
                        }) {
                            Text("Save Anyway")
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showNoAccountConfirmation = false }) {
                            Text("Cancel")
                        }
                    }
                )
            }
        }
    }

    val isKeyboardVisible = com.h2.wellspend.utils.KeyboardUtils.keyboardAsState().value
    if (isFocused && initialLoan == null && isKeyboardVisible) {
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
