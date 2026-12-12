package com.h2.wellspend.data

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Keep
@Entity(
    tableName = "accounts",
    indices = [
        Index(value = ["sortOrder"])
    ]
)
data class Account(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val initialBalance: Double,
    val sortOrder: Int = 0
)

@Keep
@Entity(
    tableName = "account_fee_configs",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["accountId", "name"], unique = true)
    ]
)
data class AccountFeeConfig(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val accountId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val value: Double,
    val isPercentage: Boolean,
    val sortOrder: Int = 0
)
