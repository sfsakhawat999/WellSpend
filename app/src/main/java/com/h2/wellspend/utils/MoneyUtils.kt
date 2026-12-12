package com.h2.wellspend.utils

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyUtils {

    fun round(value: Double): Double {
        if (!value.isFinite()) return 0.0
        return BigDecimal.valueOf(value)
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()
    }

    fun sum(values: Iterable<Double>): Double {
        var total = BigDecimal.ZERO
        for (value in values) {
            if (value.isFinite()) {
                total = total.add(BigDecimal.valueOf(value))
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun subtract(a: Double, b: Double): Double {
        val bdA = if (a.isFinite()) BigDecimal.valueOf(a) else BigDecimal.ZERO
        val bdB = if (b.isFinite()) BigDecimal.valueOf(b) else BigDecimal.ZERO
        return bdA.subtract(bdB).setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    fun calculateFee(amount: Double, feeValue: Double, isPercentage: Boolean): Double {
        if (!amount.isFinite() || !feeValue.isFinite() || feeValue <= 0.0) return 0.0
        val bdAmount = BigDecimal.valueOf(amount)
        val bdFee = BigDecimal.valueOf(feeValue)
        val result = if (isPercentage) {
            bdAmount.multiply(bdFee).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        } else {
            bdFee.setScale(2, RoundingMode.HALF_UP)
        }
        return result.toDouble()
    }
}
