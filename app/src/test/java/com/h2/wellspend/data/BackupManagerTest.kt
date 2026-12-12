package com.h2.wellspend.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManagerTest {

    @Test
    fun parseLegacyV1Backup_migratesAllRelationsAndSanitizesForeignKeys() {
        val legacyJson = """
            {
              "categories": [
                { "id": "cat-food-1", "name": " Food ", "iconName": "Fastfood", "color": -1092784, "isSystem": false },
                { "id": "cat-food-dup", "name": "food", "iconName": "Fastfood", "color": -1092784, "isSystem": false },
                { "id": "Others", "name": "Others", "iconName": "Others", "color": -10197916, "isSystem": true }
              ],
              "accounts": [
                {
                  "id": "acc-bank",
                  "name": "Bank",
                  "initialBalance": 1000.0,
                  "sortOrder": 0,
                  "feeConfigs": [
                    { "name": "Cashout", "value": 1.85, "isPercentage": true },
                    { "name": "cashout", "value": 2.0, "isPercentage": true }
                  ]
                }
              ],
              "loans": [
                { "id": "loan-1", "name": "Alice", "type": "LEND", "amount": 500.0, "createdAt": 1700000000000, "excludeFromSummary": false },
                { "id": "loan-missing-init", "name": "Bob", "type": "BORROW", "amount": 250.0, "createdAt": 1700000000000, "excludeFromSummary": true }
              ],
              "recurringConfigs": [
                {
                  "id": "rec-1",
                  "amount": 50.0,
                  "category": "Food",
                  "description": "Weekly Groceries",
                  "frequency": "WEEKLY",
                  "nextDueDate": "2026-05-01T00:00",
                  "transactionType": "EXPENSE",
                  "accountId": "acc-bank",
                  "feeAmount": 0.93,
                  "feeConfigName": "Cashout"
                },
                {
                  "id": "rec-broken-transfer",
                  "amount": 100.0,
                  "category": "Others",
                  "title": "Broken Transfer",
                  "frequency": "MONTHLY",
                  "nextDueDate": "2026-05-01",
                  "transactionType": "TRANSFER",
                  "accountId": "acc-bank",
                  "transferTargetAccountId": "acc-deleted"
                }
              ],
              "expenses": [
                {
                  "id": "tx-1",
                  "amount": 25.5,
                  "category": "cat-food-dup",
                  "description": "Legacy Lunch",
                  "date": "2026-04-10T13:45:00",
                  "timestamp": 1712756700000,
                  "transactionType": "EXPENSE",
                  "accountId": "acc-bank",
                  "feeAmount": 0.47,
                  "feeConfigName": "Cashout"
                },
                {
                  "id": "tx-loan-init",
                  "amount": 500.0,
                  "category": "Loan",
                  "title": "New Loan: Alice",
                  "date": "2026-04-01T00:00",
                  "timestamp": 1711929600000,
                  "transactionType": "EXPENSE",
                  "accountId": "acc-bank",
                  "loanId": "loan-1",
                  "feeAmount": 0.0,
                  "feeConfigName": "None"
                },
                {
                  "id": "tx-loan-repay",
                  "amount": 200.0,
                  "category": "Loan",
                  "title": "Loan Payment: Alice",
                  "date": "2026-04-05T00:00",
                  "timestamp": 1712275200000,
                  "transactionType": "INCOME",
                  "accountId": "acc-deleted",
                  "loanId": "loan-1",
                  "feeAmount": 0.0
                },
                {
                  "id": "tx-adj",
                  "amount": 10.0,
                  "category": "BalanceAdjustment",
                  "title": "Balance Adjustment: Bank",
                  "date": "2026-04-06T00:00",
                  "timestamp": 1712361600000,
                  "transactionType": "INCOME",
                  "accountId": "acc-bank",
                  "feeAmount": 0.0
                }
              ],
              "budgets": [
                { "category": "cat-food-dup", "limitAmount": 300.0 }
              ]
            }
        """.trimIndent()

        val backup = BackupManager.parseAndSanitize(legacyJson)
        assertNotNull(backup)
        backup!!

        // Categories deduplicated case-insensitively & all 4 internal system categories guaranteed
        val foodCats = backup.categories.filter { it.name.equals("Food", ignoreCase = true) }
        assertEquals(1, foodCats.size)
        assertEquals("cat-food-1", foodCats.first().id)
        SystemCategory.INTERNAL_KEYS.forEach { sysKey ->
            val sysCat = backup.categories.find { it.systemKey == sysKey }
            assertNotNull("Missing system category $sysKey", sysCat)
            assertEquals(sysKey, sysCat!!.id)
            assertTrue(sysCat.isSystem)
        }

        // Fee configs extracted and deduplicated per account
        assertEquals(1, backup.accountFeeConfigs.size)
        val cashoutFee = backup.accountFeeConfigs.first()
        assertEquals("acc-bank", cashoutFee.accountId)
        assertEquals("Cashout", cashoutFee.name)
        assertEquals(1.85, cashoutFee.value, 0.001)
        assertTrue(cashoutFee.isPercentage)

        // Transaction 1: legacy description -> title, duplicate category remapped, time split, fee linked
        val tx1 = backup.transactions.first { it.id == "tx-1" }
        assertEquals("Legacy Lunch", tx1.title)
        assertEquals("cat-food-1", tx1.categoryId)
        assertEquals("2026-04-10", tx1.date)
        assertEquals("13:45", tx1.time)
        assertEquals(TransactionKind.STANDARD, tx1.kind)
        assertEquals(cashoutFee.id, tx1.feeConfigId)
        assertEquals("Cashout", tx1.feeConfigName)

        // Loan 1: initial + repayment properly typed, legacy "None" fee cleaned, dangling accountId nulled
        val loanInit = backup.transactions.first { it.id == "tx-loan-init" }
        assertEquals(TransactionKind.LOAN_INITIAL, loanInit.kind)
        assertEquals("2026-04-01", loanInit.date)
        assertNull(loanInit.time)
        assertNull(loanInit.feeConfigName)

        val loanRepay = backup.transactions.first { it.id == "tx-loan-repay" }
        assertEquals(TransactionKind.LOAN_REPAYMENT, loanRepay.kind)
        assertNull(loanRepay.accountId) // dangling acc-deleted safely nulled

        // Loan 2 (missing initial transaction): synthesized LOAN_INITIAL transaction
        val bobInitial = backup.transactions.filter { it.loanId == "loan-missing-init" }
        assertEquals(1, bobInitial.size)
        assertEquals(TransactionKind.LOAN_INITIAL, bobInitial.first().kind)
        assertEquals(TransactionType.INCOME, bobInitial.first().transactionType)
        assertEquals(250.0, bobInitial.first().amount, 0.001)

        // Balance adjustment kind inferred
        val adj = backup.transactions.first { it.id == "tx-adj" }
        assertEquals(TransactionKind.BALANCE_ADJUSTMENT, adj.kind)
        assertEquals(SystemCategory.BalanceAdjustment.name, adj.categoryId)

        // Recurring configs: category name resolved to id, feeConfigId linked, broken transfer paused
        val rec1 = backup.recurringConfigs.first { it.id == "rec-1" }
        assertEquals("cat-food-1", rec1.categoryId)
        assertEquals("Weekly Groceries", rec1.title)
        assertEquals("2026-05-01", rec1.nextDueDate)
        assertEquals(cashoutFee.id, rec1.feeConfigId)
        assertTrue(rec1.isActive)

        val brokenRec = backup.recurringConfigs.first { it.id == "rec-broken-transfer" }
        assertNull(brokenRec.transferTargetAccountId)
        assertFalse(brokenRec.isActive)

        // Budgets: duplicate category remapped & defaults to MONTHLY
        assertEquals(1, backup.budgets.size)
        assertEquals("cat-food-1", backup.budgets.first().categoryId)
        assertEquals(300.0, backup.budgets.first().limitAmount, 0.001)
        assertEquals(BudgetPeriod.MONTHLY, backup.budgets.first().period)
    }

    @Test
    fun v14BackupRoundTrip_preservesAllEntitiesAndRelations() {
        val food = Category(id = "cat-food", name = "Food", iconName = "Fastfood", color = 0xFFEF4444, sortOrder = 0)
        val others = Category(id = "Others", name = "Others", iconName = "Others", color = 0xFF64748B, isSystem = true, systemKey = "Others", sortOrder = 1)
        val loanCat = Category(id = "Loan", name = "Loan", iconName = "Loan", color = 0xFF7C3AED, isSystem = true, systemKey = "Loan", sortOrder = 2)
        val feeCat = Category(id = "TransactionFee", name = "TransactionFee", iconName = "TransactionFee", color = 0xFF9CA3AF, isSystem = true, systemKey = "TransactionFee", sortOrder = 3)
        val adjCat = Category(id = "BalanceAdjustment", name = "BalanceAdjustment", iconName = "BalanceAdjustment", color = 0xFF64748B, isSystem = true, systemKey = "BalanceAdjustment", sortOrder = 4)

        val account = Account(id = "acc-1", name = "Wallet", initialBalance = 500.0, sortOrder = 0)
        val feeCfg = AccountFeeConfig(id = "fee-1", accountId = "acc-1", name = "Transfer Fee", value = 5.0, isPercentage = false, sortOrder = 0)
        val loan = Loan(id = "loan-1", name = "Sam", type = LoanType.LEND, description = "Trip", createdAt = 1710000000000L, excludeFromSummary = true)
        val rec = RecurringConfig(
            id = "rec-1",
            amount = 99.99,
            categoryId = "cat-food",
            title = "Meal Plan",
            frequency = RecurringFrequency.MONTHLY,
            nextDueDate = "2026-06-01",
            transactionType = TransactionType.EXPENSE,
            accountId = "acc-1",
            feeAmount = 5.0,
            feeConfigId = "fee-1",
            feeConfigName = "Transfer Fee",
            isActive = false
        )
        val txn = Transaction(
            id = "tx-1",
            amount = 99.99,
            categoryId = "cat-food",
            title = "Meal Plan",
            note = "Auto",
            date = "2026-05-01",
            time = "09:30",
            createdAt = 1714555800000L,
            updatedAt = 1714559400000L,
            transactionType = TransactionType.EXPENSE,
            kind = TransactionKind.RECURRING_GENERATED,
            accountId = "acc-1",
            feeAmount = 5.0,
            feeConfigId = "fee-1",
            feeConfigName = "Transfer Fee",
            recurringConfigId = "rec-1"
        )
        val dailyBudget = Budget(id = "budget-food-daily", categoryId = "cat-food", limitAmount = 25.0, period = BudgetPeriod.DAILY)
        val weeklyBudget = Budget(id = "budget-food-weekly", categoryId = "cat-food", limitAmount = 150.0, period = BudgetPeriod.WEEKLY)
        val monthlyBudget = Budget(id = "budget-food-monthly", categoryId = "cat-food", limitAmount = 500.0, period = BudgetPeriod.MONTHLY)
        val settings = listOf(Setting("currency", "৳"), Setting("start_of_week", "SUNDAY"))

        val original = BackupData(
            categories = listOf(food, others, loanCat, feeCat, adjCat),
            accounts = listOf(account),
            accountFeeConfigs = listOf(feeCfg),
            loans = listOf(loan),
            recurringConfigs = listOf(rec),
            transactions = listOf(txn),
            budgets = listOf(dailyBudget, weeklyBudget, monthlyBudget),
            settings = settings
        )

        val json = BackupManager.toJson(original)
        val restored = BackupManager.parseAndSanitize(json)
        assertNotNull(restored)
        restored!!

        assertEquals(BackupData.CURRENT_SCHEMA_VERSION, restored.schemaVersion)
        assertEquals(original.categories.map { it.id }, restored.categories.map { it.id })
        assertEquals(original.accounts, restored.accounts)
        assertEquals(original.accountFeeConfigs, restored.accountFeeConfigs)
        assertEquals(original.loans, restored.loans)
        assertEquals(original.recurringConfigs, restored.recurringConfigs)
        assertEquals(original.transactions, restored.transactions)
        assertEquals(original.budgets, restored.budgets)
        assertEquals(original.settings, restored.settings)
    }
}
