package com.h2.wellspend.data

import androidx.annotation.Keep
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import java.util.UUID

@Keep
data class BackupData(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAt: Long = System.currentTimeMillis(),
    val categories: List<Category>,
    val accounts: List<Account>,
    val accountFeeConfigs: List<AccountFeeConfig>,
    val loans: List<Loan>,
    val recurringConfigs: List<RecurringConfig>,
    val transactions: List<Transaction>,
    val budgets: List<Budget>,
    val settings: List<Setting> = emptyList()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 15
    }
}

object BackupManager {

    private val gson: Gson = GsonBuilder().create()

    private val defaultSystemColors = mapOf(
        SystemCategory.TransactionFee.name to 0xFF9CA3AF.toInt().toLong(),
        SystemCategory.Loan.name to 0xFF7C3AED.toInt().toLong(),
        SystemCategory.BalanceAdjustment.name to 0xFF64748B.toInt().toLong(),
        SystemCategory.Others.name to 0xFF64748B.toInt().toLong()
    )

    fun toJson(backup: BackupData): String = gson.toJson(backup)

    fun parseAndSanitize(jsonString: String): BackupData? {
        val rootElement: JsonElement = JsonParser.parseString(jsonString)
        if (!rootElement.isJsonObject) return null
        val root = rootElement.asJsonObject

        val hasV14Structure = root.has("transactions") || (root.getIntOrNull("schemaVersion") ?: 0) >= 14
        val hasLegacyStructure = root.has("expenses")
        if (!hasV14Structure && !hasLegacyStructure) return null

        // 1. Categories
        val categoriesById = linkedMapOf<String, Category>()
        val idByLowerName = mutableMapOf<String, String>()
        val catRefMap = mutableMapOf<String, String>()

        fun canonicalSystemKey(id: String?, name: String?): String? {
            val tid = id?.trim()
            val tname = name?.trim()
            return SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(tid, ignoreCase = true) }
                ?: SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(tname, ignoreCase = true) }
        }

        root.getArrayOrNull("categories")?.forEachIndexed { idx, el ->
            if (!el.isJsonObject) return@forEachIndexed
            val obj = el.asJsonObject
            val rawId = obj.getStringOrNull("id")?.trim()
            val rawName = obj.getStringOrNull("name") ?: return@forEachIndexed
            val trimmedName = rawName.trim().ifEmpty { "Category" }
            val iconName = obj.getStringOrNull("iconName")?.ifBlank { "Label" } ?: "Label"
            val color = obj.getLongOrNull("color") ?: 0xFF64748B.toInt().toLong()
            val rawIsSystem = obj.getBooleanOrNull("isSystem") ?: false
            val rawSystemKey = obj.getStringOrNull("systemKey")
            val sysKey = canonicalSystemKey(rawSystemKey ?: rawId, trimmedName)
            val isSys = sysKey != null || rawIsSystem
            val finalId = sysKey ?: rawId?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
            val finalName = sysKey ?: trimmedName
            val sortOrder = obj.getIntOrNull("sortOrder") ?: idx

            val existingForName = idByLowerName[finalName.lowercase()]
            if (existingForName != null) {
                if (rawId != null) catRefMap[rawId] = existingForName
                catRefMap[rawName] = existingForName
                catRefMap[trimmedName] = existingForName
            } else if (categoriesById.containsKey(finalId)) {
                if (rawId != null) catRefMap[rawId] = finalId
                catRefMap[rawName] = finalId
                catRefMap[trimmedName] = finalId
            } else {
                categoriesById[finalId] = Category(
                    id = finalId,
                    name = finalName,
                    iconName = iconName,
                    color = color,
                    isSystem = isSys,
                    systemKey = sysKey,
                    sortOrder = sortOrder
                )
                idByLowerName[finalName.lowercase()] = finalId
                if (rawId != null) catRefMap[rawId] = finalId
                catRefMap[finalId] = finalId
                catRefMap[rawName] = finalId
                catRefMap[trimmedName] = finalId
            }
        }

        // Guarantee 4 internal system categories exist
        SystemCategory.INTERNAL_CATEGORIES.forEach { sysCat ->
            val key = sysCat.name
            if (!categoriesById.containsKey(key)) {
                val existingByName = idByLowerName[key.lowercase()]
                if (existingByName != null && existingByName != key) {
                    val existing = categoriesById.remove(existingByName)!!
                    categoriesById[key] = existing.copy(id = key, name = key, isSystem = true, systemKey = key)
                    idByLowerName[key.lowercase()] = key
                    catRefMap.entries.filter { it.value == existingByName }.forEach { it.setValue(key) }
                    catRefMap[existingByName] = key
                    catRefMap[key] = key
                } else {
                    categoriesById[key] = Category(
                        id = key,
                        name = key,
                        iconName = key,
                        color = defaultSystemColors[key] ?: 0xFF64748B.toInt().toLong(),
                        isSystem = true,
                        systemKey = key,
                        sortOrder = categoriesById.size
                    )
                    idByLowerName[key.lowercase()] = key
                    catRefMap[key] = key
                }
            }
        }

        fun resolveOrCreateCategory(rawRef: String?, nullableIfBlank: Boolean): String? {
            if (rawRef.isNullOrBlank()) return if (nullableIfBlank) null else SystemCategory.Others.name
            val trimmed = rawRef.trim()
            catRefMap[rawRef]?.let { return it }
            catRefMap[trimmed]?.let { return it }
            idByLowerName[trimmed.lowercase()]?.let { return it }
            SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(trimmed, ignoreCase = true) }?.let { return it }

            val isUuidRef = isUuid(trimmed)
            val newId = if (isUuidRef) trimmed else UUID.randomUUID().toString()
            val baseName = if (isUuidRef) "Category (${trimmed.take(8)})" else trimmed
            var finalName = baseName
            var suffix = 2
            while (idByLowerName.containsKey(finalName.lowercase())) {
                finalName = "$baseName ($suffix)"
                suffix++
            }
            categoriesById[newId] = Category(
                id = newId,
                name = finalName,
                iconName = "Label",
                color = 0xFF64748B.toInt().toLong(),
                isSystem = false,
                systemKey = null,
                sortOrder = categoriesById.size
            )
            idByLowerName[finalName.lowercase()] = newId
            catRefMap[rawRef] = newId
            catRefMap[trimmed] = newId
            catRefMap[newId] = newId
            return newId
        }

        // 2. Accounts & AccountFeeConfigs (supports both normalized accountFeeConfigs and legacy accounts[].feeConfigs)
        val accounts = mutableListOf<Account>()
        val validAccountIds = mutableSetOf<String>()
        val feeConfigs = mutableListOf<AccountFeeConfig>()
        val validFeeConfigIds = mutableSetOf<String>()
        val feeConfigByAccountAndName = mutableMapOf<Pair<String, String>, String>()

        fun addFeeConfigIfValid(
            id: String?,
            accountId: String,
            name: String?,
            value: Double?,
            isPercentage: Boolean,
            sortOrder: Int
        ) {
            if (!validAccountIds.contains(accountId)) return
            val trimmedName = name?.trim().orEmpty()
            if (trimmedName.isEmpty() || value == null || !value.isFinite()) return
            val key = accountId to trimmedName.lowercase()
            if (feeConfigByAccountAndName.containsKey(key)) return
            val finalId = id?.trim()?.takeIf { it.isNotEmpty() && !validFeeConfigIds.contains(it) }
                ?: UUID.randomUUID().toString()
            validFeeConfigIds.add(finalId)
            feeConfigByAccountAndName[key] = finalId
            feeConfigs.add(
                AccountFeeConfig(
                    id = finalId,
                    accountId = accountId,
                    name = trimmedName,
                    value = value,
                    isPercentage = isPercentage,
                    sortOrder = sortOrder
                )
            )
        }

        root.getArrayOrNull("accounts")?.forEachIndexed { idx, el ->
            if (!el.isJsonObject) return@forEachIndexed
            val obj = el.asJsonObject
            val id = obj.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
            if (!validAccountIds.add(id)) return@forEachIndexed
            val name = obj.getStringOrNull("name")?.trim()?.ifEmpty { "Account" } ?: "Account"
            val initialBalance = MoneyUtils.round(obj.getDoubleOrNull("initialBalance") ?: 0.0)
            val sortOrder = obj.getIntOrNull("sortOrder") ?: idx
            accounts.add(Account(id = id, name = name, initialBalance = initialBalance, sortOrder = sortOrder))

            // Legacy embedded feeConfigs inside Account JSON
            obj.getArrayOrNull("feeConfigs")?.forEachIndexed { fIdx, fEl ->
                if (fEl.isJsonObject) {
                    val fObj = fEl.asJsonObject
                    addFeeConfigIfValid(
                        id = fObj.getStringOrNull("id"),
                        accountId = id,
                        name = fObj.getStringOrNull("name"),
                        value = fObj.getDoubleOrNull("value"),
                        isPercentage = fObj.getBooleanOrNull("isPercentage") ?: false,
                        sortOrder = fObj.getIntOrNull("sortOrder") ?: fIdx
                    )
                }
            }
        }

        // Normalized v14 accountFeeConfigs table
        root.getArrayOrNull("accountFeeConfigs")?.forEachIndexed { idx, el ->
            if (!el.isJsonObject) return@forEachIndexed
            val obj = el.asJsonObject
            val accountId = obj.getStringOrNull("accountId")?.trim() ?: return@forEachIndexed
            addFeeConfigIfValid(
                id = obj.getStringOrNull("id"),
                accountId = accountId,
                name = obj.getStringOrNull("name"),
                value = obj.getDoubleOrNull("value"),
                isPercentage = obj.getBooleanOrNull("isPercentage") ?: false,
                sortOrder = obj.getIntOrNull("sortOrder") ?: idx
            )
        }

        // 3. Loans
        val loans = mutableListOf<Loan>()
        val loansById = mutableMapOf<String, Loan>()
        val legacyLoanAmounts = mutableMapOf<String, Double>()

        root.getArrayOrNull("loans")?.forEach { el ->
            if (!el.isJsonObject) return@forEach
            val obj = el.asJsonObject
            val id = obj.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
            if (loansById.containsKey(id)) return@forEach
            val name = obj.getStringOrNull("name")?.trim()?.ifEmpty { "Loan" } ?: "Loan"
            val type = parseEnum(obj.getStringOrNull("type"), LoanType.LEND)
            val description = obj.getStringOrNull("description")?.takeIf { it.isNotBlank() }
            val createdAt = obj.getLongOrNull("createdAt") ?: System.currentTimeMillis()
            val excludeFromSummary = obj.getBooleanOrNull("excludeFromSummary") ?: false
            val loan = Loan(
                id = id,
                name = name,
                type = type,
                description = description,
                createdAt = createdAt,
                excludeFromSummary = excludeFromSummary
            )
            loansById[id] = loan
            loans.add(loan)
            obj.getDoubleOrNull("amount")?.let { amt ->
                val rounded = MoneyUtils.round(amt)
                if (rounded > 0.0) legacyLoanAmounts[id] = rounded
            }
        }

        // 4. Recurring Configs
        val recurringConfigs = mutableListOf<RecurringConfig>()
        val validRecurringIds = mutableSetOf<String>()

        root.getArrayOrNull("recurringConfigs")?.forEach { el ->
            if (!el.isJsonObject) return@forEach
            val obj = el.asJsonObject
            val id = obj.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
            if (!validRecurringIds.add(id)) return@forEach
            val amount = MoneyUtils.round(obj.getDoubleOrNull("amount") ?: 0.0)
            val txType = parseEnum(obj.getStringOrNull("transactionType"), TransactionType.EXPENSE)
            val rawCategory = obj.getStringOrNull("categoryId") ?: obj.getStringOrNull("category")
            val categoryId = if (txType == TransactionType.EXPENSE) {
                resolveOrCreateCategory(rawCategory, nullableIfBlank = false)
            } else {
                null
            }
            val title = obj.getStringOrNull("title") ?: obj.getStringOrNull("description") ?: ""
            val note = obj.getStringOrNull("note")?.takeIf { it.isNotBlank() }
            val frequency = parseEnum(obj.getStringOrNull("frequency"), RecurringFrequency.MONTHLY)
            val nextDueDate = DateUtils.normalizeDate(obj.getStringOrNull("nextDueDate"))
            val accountId = obj.getStringOrNull("accountId")?.takeIf { validAccountIds.contains(it) }
            val targetAccountId = obj.getStringOrNull("transferTargetAccountId")?.takeIf { validAccountIds.contains(it) }
            val feeAmount = MoneyUtils.round(obj.getDoubleOrNull("feeAmount") ?: 0.0)
            val rawFeeName = obj.getStringOrNull("feeConfigName")?.trim()?.takeIf {
                it.isNotEmpty() && !it.equals("None", ignoreCase = true)
            }
            val rawFeeConfigId = obj.getStringOrNull("feeConfigId")?.takeIf { validFeeConfigIds.contains(it) }
            val feeConfigId = rawFeeConfigId ?: if (accountId != null && rawFeeName != null) {
                feeConfigByAccountAndName[accountId to rawFeeName.lowercase()]
            } else null
            val feeConfigName = if (feeAmount > 0.0 || feeConfigId != null) rawFeeName else null
            val rawIsActive = obj.getBooleanOrNull("isActive") ?: true
            val isActive = if (txType == TransactionType.TRANSFER && (accountId == null || targetAccountId == null)) {
                false
            } else {
                rawIsActive
            }

            recurringConfigs.add(
                RecurringConfig(
                    id = id,
                    amount = amount,
                    categoryId = categoryId,
                    title = title,
                    note = note,
                    frequency = frequency,
                    nextDueDate = nextDueDate,
                    transactionType = txType,
                    accountId = accountId,
                    transferTargetAccountId = targetAccountId,
                    feeAmount = feeAmount,
                    feeConfigId = feeConfigId,
                    feeConfigName = feeConfigName,
                    isActive = isActive
                )
            )
        }

        // 5. Transactions (v14 "transactions" OR legacy "expenses")
        val transactions = mutableListOf<Transaction>()
        val validTxIds = mutableSetOf<String>()
        val loansWithInitialTxn = mutableSetOf<String>()
        val txArray = root.getArrayOrNull("transactions") ?: root.getArrayOrNull("expenses")

        txArray?.forEach { el ->
            if (!el.isJsonObject) return@forEach
            val obj = el.asJsonObject
            val id = obj.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString()
            if (!validTxIds.add(id)) return@forEach

            val amount = MoneyUtils.round(obj.getDoubleOrNull("amount") ?: 0.0)
            val txType = parseEnum(obj.getStringOrNull("transactionType"), TransactionType.EXPENSE)
            val title = obj.getStringOrNull("title") ?: obj.getStringOrNull("description") ?: ""
            val note = obj.getStringOrNull("note")?.takeIf { it.isNotBlank() }

            val rawDate = obj.getStringOrNull("date")
            val explicitTime = obj.getStringOrNull("time")
            val (normDate, normTime) = if (explicitTime != null) {
                DateUtils.normalizeDate(rawDate) to DateUtils.normalizeTime(explicitTime)
            } else {
                DateUtils.splitLegacyDateTime(rawDate)
            }

            val createdAt = obj.getLongOrNull("createdAt")
                ?: obj.getLongOrNull("timestamp")
                ?: System.currentTimeMillis()
            val updatedAt = obj.getLongOrNull("updatedAt") ?: createdAt

            val accountId = obj.getStringOrNull("accountId")?.takeIf { validAccountIds.contains(it) }
            val targetAccountId = obj.getStringOrNull("transferTargetAccountId")?.takeIf { validAccountIds.contains(it) }
            val loanId = obj.getStringOrNull("loanId")?.takeIf { loansById.containsKey(it) }
            val loan = loanId?.let { loansById[it] }
            val recurringConfigId = obj.getStringOrNull("recurringConfigId")?.takeIf { validRecurringIds.contains(it) }

            val feeAmount = MoneyUtils.round(obj.getDoubleOrNull("feeAmount") ?: 0.0)
            val rawFeeName = obj.getStringOrNull("feeConfigName")?.trim()?.takeIf {
                it.isNotEmpty() && !it.equals("None", ignoreCase = true)
            }
            val rawFeeConfigId = obj.getStringOrNull("feeConfigId")?.takeIf { validFeeConfigIds.contains(it) }
            val feeConfigId = if (feeAmount > 0.0) {
                rawFeeConfigId ?: if (accountId != null && rawFeeName != null) {
                    feeConfigByAccountAndName[accountId to rawFeeName.lowercase()]
                } else null
            } else null
            val feeConfigName = if (feeAmount > 0.0) rawFeeName else null

            val rawCategory = obj.getStringOrNull("categoryId") ?: obj.getStringOrNull("category")
            val rawKind = obj.getStringOrNull("kind")
            val kind = if (rawKind != null) {
                parseEnum(rawKind, TransactionKind.STANDARD)
            } else {
                val isBalanceAdj = rawCategory.equals(SystemCategory.BalanceAdjustment.name, ignoreCase = true) ||
                    catRefMap[rawCategory] == SystemCategory.BalanceAdjustment.name
                val isLoanCat = rawCategory.equals(SystemCategory.Loan.name, ignoreCase = true) ||
                    catRefMap[rawCategory] == SystemCategory.Loan.name
                when {
                    loan != null -> {
                        if (title.trim().startsWith("New Loan:", ignoreCase = true) && !loansWithInitialTxn.contains(loan.id)) {
                            TransactionKind.LOAN_INITIAL
                        } else {
                            val isPrincipal = (loan.type == LoanType.LEND && txType == TransactionType.EXPENSE) ||
                                (loan.type == LoanType.BORROW && txType == TransactionType.INCOME)
                            if (isPrincipal) TransactionKind.LOAN_INCREASE else TransactionKind.LOAN_REPAYMENT
                        }
                    }
                    isBalanceAdj -> TransactionKind.BALANCE_ADJUSTMENT
                    isLoanCat -> {
                        when {
                            title.trim().startsWith("New Loan:", ignoreCase = true) -> TransactionKind.LOAN_INITIAL
                            title.trim().startsWith("Loan Payment:", ignoreCase = true) -> TransactionKind.LOAN_REPAYMENT
                            else -> TransactionKind.LOAN_INCREASE
                        }
                    }
                    recurringConfigId != null || title.endsWith(" (Recurring)") -> TransactionKind.RECURRING_GENERATED
                    else -> TransactionKind.STANDARD
                }
            }
            if (loan != null && kind == TransactionKind.LOAN_INITIAL) {
                loansWithInitialTxn.add(loan.id)
            }

            val categoryId = when (kind) {
                TransactionKind.BALANCE_ADJUSTMENT -> SystemCategory.BalanceAdjustment.name
                TransactionKind.LOAN_INITIAL,
                TransactionKind.LOAN_INCREASE,
                TransactionKind.LOAN_REPAYMENT -> SystemCategory.Loan.name
                else -> if (txType == TransactionType.EXPENSE) {
                    resolveOrCreateCategory(rawCategory, nullableIfBlank = false)
                } else {
                    null
                }
            }

            transactions.add(
                Transaction(
                    id = id,
                    amount = amount,
                    categoryId = categoryId,
                    title = title,
                    note = note,
                    date = normDate,
                    time = normTime,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    transactionType = txType,
                    kind = kind,
                    accountId = accountId,
                    transferTargetAccountId = targetAccountId,
                    feeAmount = feeAmount,
                    feeConfigId = feeConfigId,
                    feeConfigName = feeConfigName,
                    loanId = loanId,
                    recurringConfigId = recurringConfigId
                )
            )
        }

        // Synthesize missing LOAN_INITIAL transactions for legacy backups that only stored Loan.amount
        loans.forEach { loan ->
            val legacyAmt = legacyLoanAmounts[loan.id]
            if (!loansWithInitialTxn.contains(loan.id) && legacyAmt != null && legacyAmt > 0.0) {
                val expectedType = if (loan.type == LoanType.LEND) TransactionType.EXPENSE else TransactionType.INCOME
                val existingMatch = transactions.firstOrNull {
                    it.loanId == loan.id && it.transactionType == expectedType && kotlin.math.abs(it.amount - legacyAmt) < 0.01
                }
                if (existingMatch != null) {
                    val idx = transactions.indexOf(existingMatch)
                    if (idx >= 0) {
                        transactions[idx] = existingMatch.copy(kind = TransactionKind.LOAN_INITIAL)
                    }
                } else {
                    transactions.add(
                        Transaction(
                            id = UUID.randomUUID().toString(),
                            amount = legacyAmt,
                            categoryId = SystemCategory.Loan.name,
                            title = "New Loan: ${loan.name}",
                            note = null,
                            date = DateUtils.epochMillisToIsoDate(loan.createdAt),
                            time = null,
                            createdAt = loan.createdAt,
                            updatedAt = loan.createdAt,
                            transactionType = expectedType,
                            kind = TransactionKind.LOAN_INITIAL,
                            accountId = null,
                            loanId = loan.id
                        )
                    )
                }
            }
        }

        // 6. Budgets (supports multiple periods per category + legacy "category" key)
        val budgetsByKey = linkedMapOf<Pair<String, BudgetPeriod>, Budget>()
        val validBudgetIds = mutableSetOf<String>()
        root.getArrayOrNull("budgets")?.forEach { el ->
            if (!el.isJsonObject) return@forEach
            val obj = el.asJsonObject
            val rawCat = obj.getStringOrNull("categoryId") ?: obj.getStringOrNull("category") ?: return@forEach
            val limit = MoneyUtils.round(obj.getDoubleOrNull("limitAmount") ?: 0.0)
            if (limit <= 0.0) return@forEach
            val catId = resolveOrCreateCategory(rawCat, nullableIfBlank = true) ?: return@forEach
            val period = parseEnum(obj.getStringOrNull("period"), BudgetPeriod.MONTHLY)
            val key = catId to period
            val existingId = budgetsByKey[key]?.id
            val budgetId = existingId
                ?: obj.getStringOrNull("id")?.trim()?.takeIf { it.isNotEmpty() && validBudgetIds.add(it) }
                ?: UUID.randomUUID().toString().also { validBudgetIds.add(it) }
            budgetsByKey[key] = Budget(id = budgetId, categoryId = catId, limitAmount = limit, period = period)
        }

        // 7. Settings (v14+)
        val settings = mutableListOf<Setting>()
        root.getArrayOrNull("settings")?.forEach { el ->
            if (!el.isJsonObject) return@forEach
            val obj = el.asJsonObject
            val key = obj.getStringOrNull("key")?.takeIf { it.isNotBlank() } ?: return@forEach
            val value = obj.getStringOrNull("value") ?: return@forEach
            settings.add(Setting(key, value))
        }

        val sortedCategories = categoriesById.values
            .sortedWith(compareBy<Category> { it.sortOrder }.thenBy { it.name.lowercase() })
            .mapIndexed { idx, cat -> cat.copy(sortOrder = idx) }

        return BackupData(
            schemaVersion = BackupData.CURRENT_SCHEMA_VERSION,
            exportedAt = root.getLongOrNull("exportedAt") ?: System.currentTimeMillis(),
            categories = sortedCategories,
            accounts = accounts.sortedBy { it.sortOrder },
            accountFeeConfigs = feeConfigs,
            loans = loans,
            recurringConfigs = recurringConfigs,
            transactions = transactions,
            budgets = budgetsByKey.values.toList(),
            settings = settings
        )
    }

    private fun isUuid(value: String): Boolean = try {
        UUID.fromString(value)
        true
    } catch (_: Exception) {
        false
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return try {
            enumValueOf<T>(raw.trim())
        } catch (_: Exception) {
            default
        }
    }

    private fun JsonObject.getArrayOrNull(key: String) =
        get(key)?.takeIf { it.isJsonArray }?.asJsonArray

    private fun JsonObject.getStringOrNull(key: String): String? =
        get(key)?.takeIf { it.isJsonPrimitive }?.asString

    private fun JsonObject.getDoubleOrNull(key: String): Double? =
        try { get(key)?.takeIf { it.isJsonPrimitive }?.asDouble } catch (_: Exception) { null }

    private fun JsonObject.getLongOrNull(key: String): Long? =
        try { get(key)?.takeIf { it.isJsonPrimitive }?.asLong } catch (_: Exception) { null }

    private fun JsonObject.getIntOrNull(key: String): Int? =
        try { get(key)?.takeIf { it.isJsonPrimitive }?.asInt } catch (_: Exception) { null }

    private fun JsonObject.getBooleanOrNull(key: String): Boolean? =
        try { get(key)?.takeIf { it.isJsonPrimitive }?.asBoolean } catch (_: Exception) { null }
}
