package com.h2.wellspend.data

import androidx.annotation.Keep
import androidx.room.TypeConverter

@Keep
class Converters {

    @TypeConverter
    fun fromTransactionType(value: TransactionType): String = value.name

    @TypeConverter
    fun toTransactionType(value: String): TransactionType = try {
        TransactionType.valueOf(value)
    } catch (e: Exception) {
        TransactionType.EXPENSE
    }

    @TypeConverter
    fun fromTransactionKind(value: TransactionKind): String = value.name

    @TypeConverter
    fun toTransactionKind(value: String): TransactionKind = try {
        TransactionKind.valueOf(value)
    } catch (e: Exception) {
        TransactionKind.STANDARD
    }

    @TypeConverter
    fun fromLoanType(value: LoanType): String = value.name

    @TypeConverter
    fun toLoanType(value: String): LoanType = try {
        LoanType.valueOf(value)
    } catch (e: Exception) {
        LoanType.LEND
    }

    @TypeConverter
    fun fromRecurringFrequency(value: RecurringFrequency): String = value.name

    @TypeConverter
    fun toRecurringFrequency(value: String): RecurringFrequency = try {
        RecurringFrequency.valueOf(value)
    } catch (e: Exception) {
        RecurringFrequency.MONTHLY
    }

    @TypeConverter
    fun fromBudgetPeriod(value: BudgetPeriod): String = value.name

    @TypeConverter
    fun toBudgetPeriod(value: String): BudgetPeriod = try {
        BudgetPeriod.valueOf(value)
    } catch (e: Exception) {
        BudgetPeriod.MONTHLY
    }
}
