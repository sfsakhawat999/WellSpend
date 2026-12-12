package com.h2.wellspend.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.activity.compose.BackHandler
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.h2.wellspend.data.AccountWithFeeConfigs
import com.h2.wellspend.data.Loan
import com.h2.wellspend.utils.MathParser
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.h2.wellspend.data.LoanType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddLoanTransactionScreen(
    loan: Loan,
    accounts: List<AccountWithFeeConfigs>,
    accountBalances: Map<String, Double>,
    currency: String,
    onSave: (Double, Boolean, String?, Double, String?, String?, LocalDate, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var isPayment by remember { mutableStateOf(true) }
    var selectedAccountId by remember { mutableStateOf<String?>(null) }

    var selectedFeeConfigId by remember { mutableStateOf<String?>(null) }
    var selectedFeeConfigName by remember { mutableStateOf<String?>(null) }
    var feeAmount by remember { mutableStateOf("") }
    var isCustomFee by remember { mutableStateOf(false) }

    var date by remember { mutableStateOf(LocalDate.now()) }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState()

    var showNoAccountConfirmation by remember { mutableStateOf(false) }

    val currentAccountWithFees = accounts.find { it.account.id == selectedAccountId }

// Fee calculation moved to FeeSelector interaction

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        date = Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate()
                    }
                    showDatePicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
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

        // Content
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // Transaction Type Selector (Pay/Repay vs Increase)
            Row(
                modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                .padding(4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val types = if (loan.type == LoanType.LEND) listOf(true to "Repayment Received", false to "Lend More") else listOf(true to "Make Payment", false to "Borrow More")
                types.forEach { (isPay, label) ->
                    val isSelected = isPayment == isPay
                    Box(
                        modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .clickable { isPayment = isPay }
                        .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            // Big Amount Input - Left aligned to match expense form
            Column(
                horizontalAlignment = Alignment.Start,
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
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
                            style = androidx.compose.ui.text.TextStyle(fontSize = 36.sp, color = MaterialTheme.colorScheme.onSurfaceVariant),
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        androidx.compose.foundation.text.BasicTextField(
                            value = amount,
                            onValueChange = { newValue ->
                                val filtered = newValue.filter {
                                    it.isDigit() || it == '.' || it == '+' || it == '-' || it == '*' || it == '/' || it == '(' || it == ')' || it == ' '
                                }
                                amount = filtered
                            },
                            textStyle = TextStyle(
                                fontSize = 56.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (MathParser.hasMathOperator(amount) && !MathParser.areParenthesesCorrect(amount)) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                textAlign = TextAlign.Start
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
                                                textAlign = TextAlign.Start
                                            )
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            singleLine = true,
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
            }
                
                // Date Field
                val dateFormatted = remember(date) { date.format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy")) }
                OutlinedTextField(
                    value = dateFormatted,
                    onValueChange = {},
                    label = { Text("Date") },
                    readOnly = true,
                    enabled = false,
                    trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = "Select Date") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true },
                     colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = MaterialTheme.colorScheme.onSurface,
                        disabledBorderColor = MaterialTheme.colorScheme.outline,
                        disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        disabledTrailingIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
                
                // REMOVED Checkbox for doNotTrack

                // Account Selection (Always Visible)
                val isMoneyOut = (loan.type == LoanType.LEND && !isPayment) || (loan.type == LoanType.BORROW && isPayment)
                val accountLabel = if (isMoneyOut) "Pay From Account" else "Deposit To Account"
                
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
                if (accounts.isEmpty()) {
                     Text("No accounts. Add one.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                 val showFee = ((loan.type == LoanType.LEND && !isPayment) || (loan.type == LoanType.BORROW && isPayment)) && selectedAccountId != null
                 if (showFee) {
                    val parsedAmount = (if (MathParser.hasMathOperator(amount)) MathParser.evaluate(amount) else amount.toDoubleOrNull()) ?: 0.0
                    FeeSelector(
                        feeConfigs = currentAccountWithFees?.sortedFeeConfigs ?: emptyList(),
                        transactionAmount = parsedAmount,
                        currency = currency,
                        selectedFeeConfigId = selectedFeeConfigId,
                        selectedConfigName = selectedFeeConfigName,
                        currentFeeAmount = feeAmount,
                        isCustomFee = isCustomFee,
                        onFeeChanged = { id, name, amt, isCustom ->
                            selectedFeeConfigId = id
                            selectedFeeConfigName = name
                            feeAmount = amt
                            isCustomFee = isCustom
                        }
                    )
                 }
                 
                 // Note
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Note") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            text = "${note.length}/300",
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.End
                        )
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        
        // Save Button (Floating at bottom because main column fills size)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(16.dp)
        ) {
            // Helper function to perform the save
            val performSave = {
                val amt = if (MathParser.hasMathOperator(amount)) MathParser.evaluate(amount) else amount.toDoubleOrNull()
                if (amt != null) {
                    val fee = if (selectedAccountId != null) feeAmount.toDoubleOrNull() ?: 0.0 else 0.0
                    val finalFeeConfigId = if (selectedAccountId != null && fee > 0.0) selectedFeeConfigId else null
                    val finalFeeConfigName = if (selectedAccountId != null && fee > 0.0) selectedFeeConfigName else null
                    onSave(amt, isPayment, selectedAccountId, fee, finalFeeConfigId, finalFeeConfigName, date, note)
                }
            }
            
            Button(
                onClick = {
                    if (selectedAccountId == null) {
                        showNoAccountConfirmation = true
                    } else {
                        performSave()
                    }
                },
                enabled = amount.isNotEmpty() && (if (MathParser.hasMathOperator(amount)) {
                    MathParser.areParenthesesCorrect(amount) && MathParser.evaluate(amount) != null && MathParser.evaluate(amount)!! >= 0.0
                } else {
                    val amtVal = amount.toDoubleOrNull()
                    amtVal != null && amtVal >= 0.0
                }),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                 Icon(Icons.Default.Check, contentDescription = null)
                 Spacer(modifier = Modifier.size(8.dp))
                 Text("Save Transaction", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            
            // Confirmation dialog for no account
            if (showNoAccountConfirmation) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showNoAccountConfirmation = false },
                    title = { Text("No Account Selected") },
                    text = { Text("This transaction will not be linked to any account and won't affect account balances. Continue?") },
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
