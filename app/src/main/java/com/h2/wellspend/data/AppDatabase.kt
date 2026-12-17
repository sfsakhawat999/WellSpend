package com.h2.wellspend.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.h2.wellspend.utils.DateUtils
import com.h2.wellspend.utils.MoneyUtils
import java.util.UUID

@Database(
    entities = [
        Transaction::class,
        Budget::class,
        RecurringConfig::class,
        Setting::class,
        Account::class,
        AccountFeeConfig::class,
        Loan::class,
        Category::class
    ],
    version = 15,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
    abstract fun recurringDao(): RecurringDao
    abstract fun settingDao(): SettingDao
    abstract fun categoryDao(): CategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun accountFeeConfigDao(): AccountFeeConfigDao
    abstract fun loanDao(): LoanDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private data class LegacyFeeConfigJson(
            val name: String? = null,
            val value: Double? = null,
            val isPercentage: Boolean? = null
        )

        private data class MigratedCategory(
            val id: String,
            val name: String,
            val iconName: String,
            val color: Long,
            val isSystem: Boolean,
            val systemKey: String?,
            var sortOrder: Int
        )

        private data class MigratedAccount(
            val id: String,
            val name: String,
            val initialBalance: Double,
            val sortOrder: Int
        )

        private data class MigratedFeeConfig(
            val id: String,
            val accountId: String,
            val name: String,
            val value: Double,
            val isPercentage: Boolean,
            val sortOrder: Int
        )

        private data class MigratedLoan(
            val id: String,
            val name: String,
            val type: String,
            val legacyAmount: Double,
            val description: String?,
            val createdAt: Long,
            val excludeFromSummary: Int
        )

        private data class MigratedRecurring(
            val id: String,
            val amount: Double,
            val categoryId: String?,
            val title: String,
            val note: String?,
            val frequency: String,
            val nextDueDate: String,
            val transactionType: String,
            val accountId: String?,
            val transferTargetAccountId: String?,
            val feeAmount: Double,
            val feeConfigId: String?,
            val feeConfigName: String?,
            val isActive: Int
        )

        private data class MigratedTransaction(
            val id: String,
            val amount: Double,
            val categoryId: String?,
            val title: String,
            val note: String?,
            val date: String,
            val time: String?,
            val createdAt: Long,
            val updatedAt: Long,
            val transactionType: String,
            val kind: String,
            val accountId: String?,
            val transferTargetAccountId: String?,
            val feeAmount: Double,
            val feeConfigId: String?,
            val feeConfigName: String?,
            val loanId: String?,
            val recurringConfigId: String?
        )

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `loans` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `type` TEXT NOT NULL, `amount` REAL NOT NULL, `description` TEXT, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                database.execSQL("ALTER TABLE `expenses` ADD COLUMN `loanId` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories` (`name` TEXT NOT NULL, `iconName` TEXT NOT NULL, `color` INTEGER NOT NULL, `isSystem` INTEGER NOT NULL, PRIMARY KEY(`name`))"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `expenses` ADD COLUMN `note` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `expenses` RENAME COLUMN `description` TO `title`")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `recurring_configs` RENAME COLUMN `description` TO `title`")
                database.execSQL("ALTER TABLE `recurring_configs` ADD COLUMN `note` TEXT DEFAULT NULL")

                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `expenses_new` (
                        `id` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `category` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `timestamp` INTEGER NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `accountId` TEXT DEFAULT NULL,
                        `transferTargetAccountId` TEXT DEFAULT NULL,
                        `feeAmount` REAL NOT NULL,
                        `feeConfigName` TEXT DEFAULT NULL,
                        `loanId` TEXT DEFAULT NULL,
                        `note` TEXT DEFAULT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )

                database.execSQL(
                    """
                    INSERT INTO `expenses_new` (
                        id, amount, category, title, date, timestamp, transactionType,
                        accountId, transferTargetAccountId, feeAmount, feeConfigName, loanId, note
                    )
                    SELECT
                        id, amount, category, title, date, timestamp, transactionType,
                        accountId, transferTargetAccountId, feeAmount, feeConfigName, loanId, note
                    FROM `expenses`
                    """.trimIndent()
                )

                database.execSQL("DROP TABLE `expenses`")
                database.execSQL("ALTER TABLE `expenses_new` RENAME TO `expenses`")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `expenses` RENAME TO `transactions`")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `loans` ADD COLUMN `excludeFromSummary` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(database: SupportSQLiteDatabase) {
                val systemCategories = setOf("Loan", "TransactionFee", "BalanceAdjustment", "Others")
                val categoryMap = mutableMapOf<String, String>()

                database.query("SELECT name FROM categories").use { cursor ->
                    while (cursor.moveToNext()) {
                        val oldName = cursor.getString(0)
                        val trimmedName = oldName.trim()
                        val newId = if (systemCategories.contains(trimmedName)) {
                            trimmedName
                        } else {
                            UUID.randomUUID().toString()
                        }
                        categoryMap[oldName] = newId
                    }
                }

                val existingRefCategories = mutableSetOf<String>()
                fun addRefsFromTable(tableName: String) {
                    database.query("SELECT DISTINCT category FROM $tableName").use { refCursor ->
                        while (refCursor.moveToNext()) {
                            val cat = refCursor.getString(0)
                            if (cat != null) existingRefCategories.add(cat)
                        }
                    }
                }
                try { addRefsFromTable("transactions") } catch (_: Exception) {}
                try { addRefsFromTable("budgets") } catch (_: Exception) {}
                try { addRefsFromTable("recurring_configs") } catch (_: Exception) {}

                existingRefCategories.forEach { oldName ->
                    if (!categoryMap.containsKey(oldName)) {
                        val trimmedName = oldName.trim()
                        val newId = if (systemCategories.contains(trimmedName)) {
                            trimmedName
                        } else {
                            UUID.randomUUID().toString()
                        }
                        categoryMap[oldName] = newId
                    }
                }

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `categories_new` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `iconName` TEXT NOT NULL, `color` INTEGER NOT NULL, `isSystem` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                database.query("SELECT name, iconName, color, isSystem FROM categories").use { catCursor ->
                    while (catCursor.moveToNext()) {
                        val oldName = catCursor.getString(0)
                        val trimmedName = oldName.trim()
                        val iconName = catCursor.getString(1)
                        val color = catCursor.getLong(2)
                        val isSystem = catCursor.getInt(3)
                        val newId = categoryMap[oldName] ?: trimmedName
                        database.execSQL(
                            "INSERT OR IGNORE INTO `categories_new` (id, name, iconName, color, isSystem) VALUES (?, ?, ?, ?, ?)",
                            arrayOf(newId, trimmedName, iconName, color, isSystem)
                        )
                    }
                }

                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `category_sort_orders_new` (`categoryId` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL, PRIMARY KEY(`categoryId`))"
                )
                database.query("SELECT categoryName, sortOrder FROM category_sort_orders").use { sortCursor ->
                    while (sortCursor.moveToNext()) {
                        val categoryName = sortCursor.getString(0)
                        val sortOrder = sortCursor.getInt(1)
                        val newId = categoryMap[categoryName] ?: categoryName.trim()
                        database.execSQL(
                            "INSERT OR IGNORE INTO `category_sort_orders_new` (categoryId, sortOrder) VALUES (?, ?)",
                            arrayOf<Any?>(newId, sortOrder)
                        )
                    }
                }

                database.execSQL("DROP TABLE categories")
                database.execSQL("ALTER TABLE categories_new RENAME TO categories")
                database.execSQL("DROP TABLE category_sort_orders")
                database.execSQL("ALTER TABLE category_sort_orders_new RENAME TO category_sort_orders")

                categoryMap.forEach { (oldName, newId) ->
                    database.execSQL("UPDATE transactions SET category = ? WHERE category = ?", arrayOf(newId, oldName))
                    database.execSQL("UPDATE budgets SET category = ? WHERE category = ?", arrayOf(newId, oldName))
                    database.execSQL("UPDATE recurring_configs SET category = ? WHERE category = ?", arrayOf(newId, oldName))
                }
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            private val defaultSystemColors = mapOf(
                "TransactionFee" to 0xFF9CA3AF.toInt().toLong(),
                "Loan" to 0xFF7C3AED.toInt().toLong(),
                "BalanceAdjustment" to 0xFF64748B.toInt().toLong(),
                "Others" to 0xFF64748B.toInt().toLong()
            )

            private fun isUuid(str: String): Boolean = try {
                UUID.fromString(str)
                true
            } catch (_: Exception) {
                false
            }

            override fun migrate(database: SupportSQLiteDatabase) {
                val gson = Gson()
                val feeListType = object : TypeToken<List<LegacyFeeConfigJson>>() {}.type

                // 1. Read existing sort orders from category_sort_orders
                val oldSortOrders = mutableMapOf<String, Int>()
                try {
                    database.query("SELECT categoryId, sortOrder FROM category_sort_orders").use { c ->
                        while (c.moveToNext()) {
                            oldSortOrders[c.getString(0)] = c.getInt(1)
                        }
                    }
                } catch (_: Exception) {
                }

                // 2. Read and deduplicate categories (case-insensitive name uniqueness, stable system keys)
                val categoriesById = linkedMapOf<String, MigratedCategory>()
                val idByLowerName = mutableMapOf<String, String>()
                val refRemap = mutableMapOf<String, String>() // old id or old name -> canonical category id

                fun canonicalSystemKey(id: String, name: String): String? {
                    val trimmedId = id.trim()
                    val trimmedName = name.trim()
                    return SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(trimmedId, ignoreCase = true) }
                        ?: SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(trimmedName, ignoreCase = true) }
                }

                database.query("SELECT id, name, iconName, color, isSystem FROM categories").use { c ->
                    while (c.moveToNext()) {
                        val rawId = c.getString(0)
                        val rawName = c.getString(1)
                        val trimmedName = rawName.trim().ifEmpty { "Unnamed" }
                        val iconName = c.getString(2).ifBlank { "Label" }
                        val color = c.getLong(3)
                        val isSystemInt = c.getInt(4)
                        val sysKey = canonicalSystemKey(rawId, trimmedName)
                        val isSys = sysKey != null || isSystemInt != 0
                        val canonicalId = sysKey ?: rawId.trim().ifEmpty { UUID.randomUUID().toString() }
                        val canonicalName = sysKey ?: trimmedName
                        val lowerName = canonicalName.lowercase()
                        val sortOrder = oldSortOrders[rawId] ?: oldSortOrders[canonicalId] ?: Int.MAX_VALUE

                        val existingIdForName = idByLowerName[lowerName]
                        if (existingIdForName != null) {
                            refRemap[rawId] = existingIdForName
                            refRemap[rawName] = existingIdForName
                            refRemap[trimmedName] = existingIdForName
                        } else if (categoriesById.containsKey(canonicalId)) {
                            refRemap[rawId] = canonicalId
                            refRemap[rawName] = canonicalId
                            refRemap[trimmedName] = canonicalId
                        } else {
                            categoriesById[canonicalId] = MigratedCategory(
                                id = canonicalId,
                                name = canonicalName,
                                iconName = iconName,
                                color = color,
                                isSystem = isSys,
                                systemKey = sysKey,
                                sortOrder = sortOrder
                            )
                            idByLowerName[lowerName] = canonicalId
                            refRemap[rawId] = canonicalId
                            refRemap[canonicalId] = canonicalId
                            refRemap[rawName] = canonicalId
                            refRemap[trimmedName] = canonicalId
                        }
                    }
                }

                // Guarantee all 4 internal system categories exist
                SystemCategory.INTERNAL_CATEGORIES.forEach { sysCat ->
                    val key = sysCat.name
                    if (!categoriesById.containsKey(key)) {
                        val existingByName = idByLowerName[key.lowercase()]
                        if (existingByName != null && existingByName != key) {
                            // Promote existing category row to canonical system id
                            val existing = categoriesById.remove(existingByName)!!
                            categoriesById[key] = existing.copy(id = key, name = key, isSystem = true, systemKey = key)
                            idByLowerName[key.lowercase()] = key
                            refRemap.entries.filter { it.value == existingByName }.forEach { it.setValue(key) }
                            refRemap[existingByName] = key
                            refRemap[key] = key
                        } else {
                            categoriesById[key] = MigratedCategory(
                                id = key,
                                name = key,
                                iconName = key,
                                color = defaultSystemColors[key] ?: 0xFF64748B.toInt().toLong(),
                                isSystem = true,
                                systemKey = key,
                                sortOrder = oldSortOrders[key] ?: Int.MAX_VALUE
                            )
                            idByLowerName[key.lowercase()] = key
                            refRemap[key] = key
                        }
                    }
                }

                fun resolveOrCreateCategory(rawRef: String?, nullableIfBlank: Boolean): String? {
                    if (rawRef.isNullOrBlank()) return if (nullableIfBlank) null else SystemCategory.Others.name
                    val trimmed = rawRef.trim()
                    refRemap[rawRef]?.let { return it }
                    refRemap[trimmed]?.let { return it }
                    idByLowerName[trimmed.lowercase()]?.let { return it }
                    SystemCategory.INTERNAL_KEYS.firstOrNull { it.equals(trimmed, ignoreCase = true) }?.let { return it }

                    // Missing category referenced by historical transaction/budget/recurring config -> recover safely
                    val newId = if (isUuid(trimmed)) trimmed else UUID.randomUUID().toString()
                    var recoveredName = if (isUuid(trimmed)) "Category (${trimmed.take(8)})" else trimmed
                    var suffix = 2
                    while (idByLowerName.containsKey(recoveredName.lowercase())) {
                        recoveredName = "${if (isUuid(trimmed)) "Category (${trimmed.take(8)})" else trimmed} ($suffix)"
                        suffix++
                    }
                    categoriesById[newId] = MigratedCategory(
                        id = newId,
                        name = recoveredName,
                        iconName = "Label",
                        color = 0xFF64748B.toInt().toLong(),
                        isSystem = false,
                        systemKey = null,
                        sortOrder = oldSortOrders[rawRef] ?: Int.MAX_VALUE
                    )
                    idByLowerName[recoveredName.lowercase()] = newId
                    refRemap[rawRef] = newId
                    refRemap[trimmed] = newId
                    refRemap[newId] = newId
                    return newId
                }

                // 3. Read accounts and extract JSON feeConfigs into normalized account_fee_configs
                val accounts = mutableListOf<MigratedAccount>()
                val validAccountIds = mutableSetOf<String>()
                val feeConfigs = mutableListOf<MigratedFeeConfig>()
                val feeConfigLookup = mutableMapOf<Pair<String, String>, String>() // (accountId, lowerName) -> feeConfigId

                database.query("SELECT id, name, initialBalance, feeConfigs, sortOrder FROM accounts ORDER BY sortOrder ASC").use { c ->
                    while (c.moveToNext()) {
                        val accId = c.getString(0)
                        val name = c.getString(1).trim().ifEmpty { "Account" }
                        val initialBal = MoneyUtils.round(c.getDouble(2))
                        val feeJson = c.getString(3)
                        val sortOrder = c.getInt(4)
                        if (validAccountIds.add(accId)) {
                            accounts.add(MigratedAccount(accId, name, initialBal, sortOrder))
                            val parsedFees: List<LegacyFeeConfigJson> = try {
                                if (!feeJson.isNullOrBlank()) gson.fromJson(feeJson, feeListType) ?: emptyList() else emptyList()
                            } catch (_: Exception) {
                                emptyList()
                            }
                            parsedFees.forEachIndexed { idx, fc ->
                                val fcName = fc.name?.trim().orEmpty()
                                val fcValue = fc.value
                                if (fcName.isNotEmpty() && fcValue != null && fcValue.isFinite()) {
                                    val key = accId to fcName.lowercase()
                                    if (!feeConfigLookup.containsKey(key)) {
                                        val fcId = UUID.randomUUID().toString()
                                        feeConfigLookup[key] = fcId
                                        feeConfigs.add(
                                            MigratedFeeConfig(
                                                id = fcId,
                                                accountId = accId,
                                                name = fcName,
                                                value = fcValue,
                                                isPercentage = fc.isPercentage ?: false,
                                                sortOrder = idx
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Read loans
                val loans = mutableListOf<MigratedLoan>()
                val loansById = mutableMapOf<String, MigratedLoan>()
                database.query("SELECT id, name, type, amount, description, createdAt, excludeFromSummary FROM loans").use { c ->
                    while (c.moveToNext()) {
                        val loan = MigratedLoan(
                            id = c.getString(0),
                            name = c.getString(1).trim().ifEmpty { "Loan" },
                            type = c.getString(2),
                            legacyAmount = MoneyUtils.round(c.getDouble(3)),
                            description = c.getString(4),
                            createdAt = c.getLong(5),
                            excludeFromSummary = c.getInt(6)
                        )
                        if (!loansById.containsKey(loan.id)) {
                            loansById[loan.id] = loan
                            loans.add(loan)
                        }
                    }
                }

                // 5. Read recurring configs
                val recurringConfigs = mutableListOf<MigratedRecurring>()
                database.query(
                    """
                    SELECT id, amount, category, title, note, frequency, nextDueDate,
                           transactionType, accountId, transferTargetAccountId, feeAmount, feeConfigName
                    FROM recurring_configs
                    """.trimIndent()
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0)
                        val amount = MoneyUtils.round(c.getDouble(1))
                        val rawCategory = c.getString(2)
                        val title = c.getString(3) ?: ""
                        val note = c.getString(4)?.takeIf { it.isNotBlank() }
                        val frequency = c.getString(5) ?: RecurringFrequency.MONTHLY.name
                        val nextDueDate = DateUtils.normalizeDate(c.getString(6))
                        val txType = c.getString(7) ?: TransactionType.EXPENSE.name
                        val accountId = c.getString(8)?.takeIf { validAccountIds.contains(it) }
                        val targetAccountId = c.getString(9)?.takeIf { validAccountIds.contains(it) }
                        val feeAmount = MoneyUtils.round(c.getDouble(10))
                        val rawFeeName = c.getString(11)?.trim()?.takeIf { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }
                        val feeConfigName = if (feeAmount > 0.0 || rawFeeName != null) rawFeeName else null
                        val feeConfigId = if (accountId != null && feeConfigName != null) {
                            feeConfigLookup[accountId to feeConfigName.lowercase()]
                        } else null

                        val categoryId = if (txType == TransactionType.EXPENSE.name) {
                            resolveOrCreateCategory(rawCategory, nullableIfBlank = false)
                        } else {
                            null
                        }

                        val isActive = if (txType == TransactionType.TRANSFER.name && (accountId == null || targetAccountId == null)) 0 else 1

                        recurringConfigs.add(
                            MigratedRecurring(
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
                }

                // 6. Read transactions & infer TransactionKind, split date/time, sanitize FKs
                val transactions = mutableListOf<MigratedTransaction>()
                val loansWithInitialTxn = mutableSetOf<String>()

                database.query(
                    """
                    SELECT id, amount, category, title, date, timestamp, transactionType,
                           accountId, transferTargetAccountId, feeAmount, feeConfigName, loanId, note
                    FROM transactions
                    """.trimIndent()
                ).use { c ->
                    while (c.moveToNext()) {
                        val id = c.getString(0)
                        val amount = MoneyUtils.round(c.getDouble(1))
                        val rawCategory = c.getString(2)
                        val title = c.getString(3) ?: ""
                        val (normDate, normTime) = DateUtils.splitLegacyDateTime(c.getString(4))
                        val timestamp = c.getLong(5)
                        val txType = c.getString(6) ?: TransactionType.EXPENSE.name
                        val accountId = c.getString(7)?.takeIf { validAccountIds.contains(it) }
                        val targetAccountId = c.getString(8)?.takeIf { validAccountIds.contains(it) }
                        val feeAmount = MoneyUtils.round(c.getDouble(9))
                        val rawFeeName = c.getString(10)?.trim()?.takeIf { it.isNotEmpty() && !it.equals("None", ignoreCase = true) }
                        val feeConfigName = if (feeAmount > 0.0) rawFeeName else null
                        val feeConfigId = if (accountId != null && feeConfigName != null) {
                            feeConfigLookup[accountId to feeConfigName.lowercase()]
                        } else null
                        val rawLoanId = c.getString(11)
                        val validLoan = rawLoanId?.let { loansById[it] }
                        val loanId = validLoan?.id
                        val note = c.getString(12)?.takeIf { it.isNotBlank() }

                        val isBalanceAdj = rawCategory.equals(SystemCategory.BalanceAdjustment.name, ignoreCase = true) ||
                            refRemap[rawCategory] == SystemCategory.BalanceAdjustment.name
                        val isLoanCat = rawCategory.equals(SystemCategory.Loan.name, ignoreCase = true) ||
                            refRemap[rawCategory] == SystemCategory.Loan.name

                        val kind = when {
                            validLoan != null -> {
                                if (title.trim().startsWith("New Loan:", ignoreCase = true) && !loansWithInitialTxn.contains(validLoan.id)) {
                                    loansWithInitialTxn.add(validLoan.id)
                                    TransactionKind.LOAN_INITIAL.name
                                } else {
                                    val isPrincipal = (validLoan.type == LoanType.LEND.name && txType == TransactionType.EXPENSE.name) ||
                                        (validLoan.type == LoanType.BORROW.name && txType == TransactionType.INCOME.name)
                                    if (isPrincipal) TransactionKind.LOAN_INCREASE.name else TransactionKind.LOAN_REPAYMENT.name
                                }
                            }
                            isBalanceAdj -> TransactionKind.BALANCE_ADJUSTMENT.name
                            isLoanCat -> {
                                // Orphaned loan transaction from a previously deleted loan
                                if (title.trim().startsWith("New Loan:", ignoreCase = true)) {
                                    TransactionKind.LOAN_INITIAL.name
                                } else if (title.trim().startsWith("Loan Payment:", ignoreCase = true)) {
                                    TransactionKind.LOAN_REPAYMENT.name
                                } else {
                                    TransactionKind.LOAN_INCREASE.name
                                }
                            }
                            title.endsWith(" (Recurring)") -> TransactionKind.RECURRING_GENERATED.name
                            else -> TransactionKind.STANDARD.name
                        }

                        val categoryId = when {
                            kind == TransactionKind.BALANCE_ADJUSTMENT.name -> SystemCategory.BalanceAdjustment.name
                            kind == TransactionKind.LOAN_INITIAL.name ||
                                kind == TransactionKind.LOAN_INCREASE.name ||
                                kind == TransactionKind.LOAN_REPAYMENT.name -> SystemCategory.Loan.name
                            txType == TransactionType.EXPENSE.name -> resolveOrCreateCategory(rawCategory, nullableIfBlank = false)
                            else -> null
                        }

                        transactions.add(
                            MigratedTransaction(
                                id = id,
                                amount = amount,
                                categoryId = categoryId,
                                title = title,
                                note = note,
                                date = normDate,
                                time = normTime,
                                createdAt = timestamp,
                                updatedAt = timestamp,
                                transactionType = txType,
                                kind = kind,
                                accountId = accountId,
                                transferTargetAccountId = targetAccountId,
                                feeAmount = feeAmount,
                                feeConfigId = feeConfigId,
                                feeConfigName = feeConfigName,
                                loanId = loanId,
                                recurringConfigId = null
                            )
                        )
                    }
                }

                // Ensure every existing loan has a LOAN_INITIAL transaction so Loan.amount removal loses zero data
                loans.forEach { loan ->
                    if (!loansWithInitialTxn.contains(loan.id) && loan.legacyAmount > 0.0) {
                        val loanTxns = transactions.filter { it.loanId == loan.id }
                        val initialTxType = if (loan.type == LoanType.LEND.name) {
                            TransactionType.EXPENSE.name
                        } else {
                            TransactionType.INCOME.name
                        }
                        // Check if an existing disbursement already accounts for the initial loan amount
                        val existingPrincipalMatch = loanTxns.firstOrNull {
                            it.transactionType == initialTxType && kotlin.math.abs(it.amount - loan.legacyAmount) < 0.01
                        }
                        if (existingPrincipalMatch != null) {
                            val idx = transactions.indexOf(existingPrincipalMatch)
                            if (idx >= 0) {
                                transactions[idx] = existingPrincipalMatch.copy(kind = TransactionKind.LOAN_INITIAL.name)
                                loansWithInitialTxn.add(loan.id)
                            }
                        } else {
                            transactions.add(
                                MigratedTransaction(
                                    id = UUID.randomUUID().toString(),
                                    amount = loan.legacyAmount,
                                    categoryId = SystemCategory.Loan.name,
                                    title = "New Loan: ${loan.name}",
                                    note = null,
                                    date = DateUtils.epochMillisToIsoDate(loan.createdAt),
                                    time = null,
                                    createdAt = loan.createdAt,
                                    updatedAt = loan.createdAt,
                                    transactionType = initialTxType,
                                    kind = TransactionKind.LOAN_INITIAL.name,
                                    accountId = null,
                                    transferTargetAccountId = null,
                                    feeAmount = 0.0,
                                    feeConfigId = null,
                                    feeConfigName = null,
                                    loanId = loan.id,
                                    recurringConfigId = null
                                )
                            )
                            loansWithInitialTxn.add(loan.id)
                        }
                    }
                }

                // 7. Read budgets
                val budgets = linkedMapOf<String, Double>()
                database.query("SELECT category, limitAmount FROM budgets").use { c ->
                    while (c.moveToNext()) {
                        val rawCat = c.getString(0)
                        val limit = MoneyUtils.round(c.getDouble(1))
                        if (limit > 0.0) {
                            val catId = resolveOrCreateCategory(rawCat, nullableIfBlank = true)
                            if (catId != null) {
                                budgets[catId] = limit
                            }
                        }
                    }
                }

                // Normalize sequential sortOrder across categories
                val sortedCategories = categoriesById.values.sortedWith(
                    compareBy<MigratedCategory> { it.sortOrder }.thenBy { it.name.lowercase() }
                )
                sortedCategories.forEachIndexed { index, cat -> cat.sortOrder = index }

                // 8. Drop old tables and rebuild schema v14 with Foreign Keys & Indices
                database.execSQL("PRAGMA foreign_keys = OFF")
                database.execSQL("DROP TABLE IF EXISTS `category_sort_orders`")
                database.execSQL("DROP TABLE IF EXISTS `budgets`")
                database.execSQL("DROP TABLE IF EXISTS `transactions`")
                database.execSQL("DROP TABLE IF EXISTS `recurring_configs`")
                database.execSQL("DROP TABLE IF EXISTS `loans`")
                database.execSQL("DROP TABLE IF EXISTS `account_fee_configs`")
                database.execSQL("DROP TABLE IF EXISTS `accounts`")
                database.execSQL("DROP TABLE IF EXISTS `categories`")

                // categories
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `categories` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL COLLATE NOCASE,
                        `iconName` TEXT NOT NULL,
                        `color` INTEGER NOT NULL,
                        `isSystem` INTEGER NOT NULL,
                        `systemKey` TEXT,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_name` ON `categories` (`name`)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_categories_systemKey` ON `categories` (`systemKey`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_categories_sortOrder` ON `categories` (`sortOrder`)")

                // accounts
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `initialBalance` REAL NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_accounts_sortOrder` ON `accounts` (`sortOrder`)")

                // account_fee_configs
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `account_fee_configs` (
                        `id` TEXT NOT NULL,
                        `accountId` TEXT NOT NULL,
                        `name` TEXT NOT NULL COLLATE NOCASE,
                        `value` REAL NOT NULL,
                        `isPercentage` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_account_fee_configs_accountId` ON `account_fee_configs` (`accountId`)")
                database.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_account_fee_configs_accountId_name` ON `account_fee_configs` (`accountId`, `name`)")

                // loans
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `loans` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `description` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `excludeFromSummary` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_loans_type` ON `loans` (`type`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_loans_createdAt` ON `loans` (`createdAt`)")

                // recurring_configs
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_configs` (
                        `id` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `categoryId` TEXT,
                        `title` TEXT NOT NULL,
                        `note` TEXT,
                        `frequency` TEXT NOT NULL,
                        `nextDueDate` TEXT NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `accountId` TEXT,
                        `transferTargetAccountId` TEXT,
                        `feeAmount` REAL NOT NULL,
                        `feeConfigId` TEXT,
                        `feeConfigName` TEXT,
                        `isActive` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`transferTargetAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`feeConfigId`) REFERENCES `account_fee_configs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_configs_categoryId` ON `recurring_configs` (`categoryId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_configs_accountId` ON `recurring_configs` (`accountId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_configs_transferTargetAccountId` ON `recurring_configs` (`transferTargetAccountId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_configs_feeConfigId` ON `recurring_configs` (`feeConfigId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_configs_isActive_nextDueDate` ON `recurring_configs` (`isActive`, `nextDueDate`)")

                // transactions
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` TEXT NOT NULL,
                        `amount` REAL NOT NULL,
                        `categoryId` TEXT,
                        `title` TEXT NOT NULL,
                        `note` TEXT,
                        `date` TEXT NOT NULL,
                        `time` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `transactionType` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `accountId` TEXT,
                        `transferTargetAccountId` TEXT,
                        `feeAmount` REAL NOT NULL,
                        `feeConfigId` TEXT,
                        `feeConfigName` TEXT,
                        `loanId` TEXT,
                        `recurringConfigId` TEXT,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`accountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`transferTargetAccountId`) REFERENCES `accounts`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`loanId`) REFERENCES `loans`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`recurringConfigId`) REFERENCES `recurring_configs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`feeConfigId`) REFERENCES `account_fee_configs`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date_createdAt` ON `transactions` (`date`, `createdAt`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transactionType` ON `transactions` (`transactionType`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_kind` ON `transactions` (`kind`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_categoryId` ON `transactions` (`categoryId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_transferTargetAccountId` ON `transactions` (`transferTargetAccountId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_loanId` ON `transactions` (`loanId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_recurringConfigId` ON `transactions` (`recurringConfigId`)")
                database.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_feeConfigId` ON `transactions` (`feeConfigId`)")

                // budgets (v14 schema; upgraded to multi-budget-per-category in MIGRATION_14_15)
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `categoryId` TEXT NOT NULL,
                        `limitAmount` REAL NOT NULL,
                        `period` TEXT NOT NULL,
                        PRIMARY KEY(`categoryId`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                // 9. Insert sanitized rows in FK dependency order
                sortedCategories.forEach { cat ->
                    database.execSQL(
                        "INSERT INTO `categories` (id, name, iconName, color, isSystem, systemKey, sortOrder) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        arrayOf<Any?>(cat.id, cat.name, cat.iconName, cat.color, if (cat.isSystem) 1 else 0, cat.systemKey, cat.sortOrder)
                    )
                }

                accounts.forEach { acc ->
                    database.execSQL(
                        "INSERT INTO `accounts` (id, name, initialBalance, sortOrder) VALUES (?, ?, ?, ?)",
                        arrayOf<Any?>(acc.id, acc.name, acc.initialBalance, acc.sortOrder)
                    )
                }

                feeConfigs.forEach { fc ->
                    database.execSQL(
                        "INSERT INTO `account_fee_configs` (id, accountId, name, value, isPercentage, sortOrder) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any?>(fc.id, fc.accountId, fc.name, fc.value, if (fc.isPercentage) 1 else 0, fc.sortOrder)
                    )
                }

                loans.forEach { loan ->
                    database.execSQL(
                        "INSERT INTO `loans` (id, name, type, description, createdAt, excludeFromSummary) VALUES (?, ?, ?, ?, ?, ?)",
                        arrayOf<Any?>(loan.id, loan.name, loan.type, loan.description, loan.createdAt, loan.excludeFromSummary)
                    )
                }

                recurringConfigs.forEach { rc ->
                    database.execSQL(
                        """
                        INSERT INTO `recurring_configs` (
                            id, amount, categoryId, title, note, frequency, nextDueDate,
                            transactionType, accountId, transferTargetAccountId,
                            feeAmount, feeConfigId, feeConfigName, isActive
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any?>(
                            rc.id, rc.amount, rc.categoryId, rc.title, rc.note, rc.frequency, rc.nextDueDate,
                            rc.transactionType, rc.accountId, rc.transferTargetAccountId,
                            rc.feeAmount, rc.feeConfigId, rc.feeConfigName, rc.isActive
                        )
                    )
                }

                transactions.forEach { tx ->
                    database.execSQL(
                        """
                        INSERT INTO `transactions` (
                            id, amount, categoryId, title, note, date, time, createdAt, updatedAt,
                            transactionType, kind, accountId, transferTargetAccountId,
                            feeAmount, feeConfigId, feeConfigName, loanId, recurringConfigId
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """.trimIndent(),
                        arrayOf<Any?>(
                            tx.id, tx.amount, tx.categoryId, tx.title, tx.note, tx.date, tx.time, tx.createdAt, tx.updatedAt,
                            tx.transactionType, tx.kind, tx.accountId, tx.transferTargetAccountId,
                            tx.feeAmount, tx.feeConfigId, tx.feeConfigName, tx.loanId, tx.recurringConfigId
                        )
                    )
                }

                budgets.forEach { (catId, limit) ->
                    database.execSQL(
                        "INSERT INTO `budgets` (categoryId, limitAmount, period) VALUES (?, ?, ?)",
                        arrayOf<Any?>(catId, limit, BudgetPeriod.MONTHLY.name)
                    )
                }

                // 10. Re-enable foreign keys and verify zero violations
                database.execSQL("PRAGMA foreign_keys = ON")
                database.query("PRAGMA foreign_key_check").use { checkCursor ->
                    if (checkCursor.moveToFirst()) {
                        val table = checkCursor.getString(0)
                        val rowId = checkCursor.getLong(1)
                        val parent = checkCursor.getString(2)
                        throw IllegalStateException("Foreign key violation after MIGRATION_13_14: table=$table rowId=$rowId parent=$parent")
                    }
                }
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("PRAGMA foreign_keys = OFF")

                // Detect whether budgets table already has `id` column (handles both original v14 and updated v14)
                var hasIdCol = false
                db.query("PRAGMA table_info(`budgets`)").use { c ->
                    val nameIdx = c.getColumnIndex("name")
                    while (c.moveToNext()) {
                        if (nameIdx >= 0 && c.getString(nameIdx) == "id") {
                            hasIdCol = true
                        }
                    }
                }

                data class MigratedBudget(
                    val id: String,
                    val categoryId: String,
                    val limitAmount: Double,
                    val period: String
                )

                val existingCategories = hashSetOf<String>()
                db.query("SELECT id FROM `categories`").use { c ->
                    while (c.moveToNext()) {
                        existingCategories.add(c.getString(0))
                    }
                }

                val rowsByKey = linkedMapOf<Pair<String, String>, MigratedBudget>()
                val selectSql = if (hasIdCol) {
                    "SELECT id, categoryId, limitAmount, period FROM `budgets`"
                } else {
                    "SELECT categoryId, limitAmount, period FROM `budgets`"
                }
                db.query(selectSql).use { c ->
                    while (c.moveToNext()) {
                        val id = if (hasIdCol) {
                            c.getString(0)?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
                        } else {
                            UUID.randomUUID().toString()
                        }
                        val offset = if (hasIdCol) 1 else 0
                        val catId = c.getString(offset) ?: continue
                        val limit = MoneyUtils.round(c.getDouble(offset + 1))
                        val rawPeriod = c.getString(offset + 2) ?: BudgetPeriod.MONTHLY.name
                        val period = try {
                            BudgetPeriod.valueOf(rawPeriod).name
                        } catch (_: Exception) {
                            BudgetPeriod.MONTHLY.name
                        }
                        if (limit > 0.0 && existingCategories.contains(catId)) {
                            rowsByKey[catId to period] = MigratedBudget(id, catId, limit, period)
                        }
                    }
                }

                db.execSQL("DROP TABLE IF EXISTS `budgets`")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `budgets` (
                        `id` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `limitAmount` REAL NOT NULL,
                        `period` TEXT NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_budgets_categoryId` ON `budgets` (`categoryId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_categoryId_period` ON `budgets` (`categoryId`, `period`)")

                rowsByKey.values.forEach { b ->
                    db.execSQL(
                        "INSERT INTO `budgets` (id, categoryId, limitAmount, period) VALUES (?, ?, ?, ?)",
                        arrayOf<Any?>(b.id, b.categoryId, b.limitAmount, b.period)
                    )
                }

                db.execSQL("PRAGMA foreign_keys = ON")
                db.query("PRAGMA foreign_key_check").use { checkCursor ->
                    if (checkCursor.moveToFirst()) {
                        val table = checkCursor.getString(0)
                        val rowId = checkCursor.getLong(1)
                        val parent = checkCursor.getString(2)
                        throw IllegalStateException("Foreign key violation after MIGRATION_14_15: table=$table rowId=$rowId parent=$parent")
                    }
                }
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wellspend_database"
                )
                    .addMigrations(
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
