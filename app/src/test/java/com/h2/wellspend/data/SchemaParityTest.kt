package com.h2.wellspend.data

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SchemaParityTest {

    @Test
    fun exportedSchemaV15_hasExpectedTablesForeignKeysAndIndices() {
        val candidates = listOf(
            File("schemas/com.h2.wellspend.data.AppDatabase/15.json"),
            File("app/schemas/com.h2.wellspend.data.AppDatabase/15.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
            ?: throw AssertionError("Schema file 15.json not found in ${candidates.map { it.absolutePath }}")

        val root = JsonParser.parseString(schemaFile.readText()).asJsonObject
        val db = root.getAsJsonObject("database")
        assertEquals(15, db.get("version").asInt)

        val entities = db.getAsJsonArray("entities").map { it.asJsonObject }
        val tableNames = entities.map { it.get("tableName").asString }.toSet()

        assertEquals(
            setOf(
                "transactions",
                "budgets",
                "recurring_configs",
                "settings",
                "accounts",
                "account_fee_configs",
                "loans",
                "categories"
            ),
            tableNames
        )
        assertFalse("Legacy category_sort_orders must be removed", tableNames.contains("category_sort_orders"))

        val entityByName = entities.associateBy { it.get("tableName").asString }

        // Verify FK counts per table
        assertEquals(6, entityByName["transactions"]!!.getAsJsonArray("foreignKeys").size())
        assertEquals(4, entityByName["recurring_configs"]!!.getAsJsonArray("foreignKeys").size())
        assertEquals(1, entityByName["account_fee_configs"]!!.getAsJsonArray("foreignKeys").size())
        assertEquals(1, entityByName["budgets"]!!.getAsJsonArray("foreignKeys").size())

        // Verify CASCADE on budgets and account_fee_configs
        assertEquals(
            "CASCADE",
            entityByName["budgets"]!!.getAsJsonArray("foreignKeys")[0].asJsonObject.get("onDelete").asString
        )
        assertEquals(
            "CASCADE",
            entityByName["account_fee_configs"]!!.getAsJsonArray("foreignKeys")[0].asJsonObject.get("onDelete").asString
        )

        // Verify unique indices exist on categories.name, categories.systemKey, account_fee_configs(accountId, name)
        val categoryIndices = entityByName["categories"]!!.getAsJsonArray("indices").map { it.asJsonObject }
        assertTrue(categoryIndices.any { it.get("name").asString == "index_categories_name" && it.get("unique").asBoolean })
        assertTrue(categoryIndices.any { it.get("name").asString == "index_categories_systemKey" && it.get("unique").asBoolean })

        val feeIndices = entityByName["account_fee_configs"]!!.getAsJsonArray("indices").map { it.asJsonObject }
        assertTrue(feeIndices.any { it.get("name").asString == "index_account_fee_configs_accountId_name" && it.get("unique").asBoolean })

        // Verify budgets supports multiple periods per category with PK id + unique (categoryId, period)
        val budgetEntity = entityByName["budgets"]!!
        val budgetPkCols = budgetEntity.getAsJsonObject("primaryKey").getAsJsonArray("columnNames").map { it.asString }
        assertEquals(listOf("id"), budgetPkCols)
        val budgetIndices = budgetEntity.getAsJsonArray("indices").map { it.asJsonObject }
        assertTrue(budgetIndices.any { it.get("name").asString == "index_budgets_categoryId" && !it.get("unique").asBoolean })
        assertTrue(budgetIndices.any { it.get("name").asString == "index_budgets_categoryId_period" && it.get("unique").asBoolean })

        // Verify MIGRATION_13_14 + MIGRATION_14_15 declare every index in 15.json
        val appDbCandidates = listOf(
            File("src/main/java/com/h2/wellspend/data/AppDatabase.kt"),
            File("app/src/main/java/com/h2/wellspend/data/AppDatabase.kt")
        )
        val appDbText = appDbCandidates.first { it.exists() }.readText()
        entities.forEach { entity ->
            entity.getAsJsonArray("indices").forEach { idxEl ->
                val idxName = idxEl.asJsonObject.get("name").asString
                assertTrue(
                    "Migrations missing index $idxName",
                    appDbText.contains(idxName)
                )
            }
        }
    }
}
