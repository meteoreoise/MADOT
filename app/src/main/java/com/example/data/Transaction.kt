package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TransactionType {
    INCOME, LENT, BORROWED
}

@Entity(tableName = "transactions")
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: TransactionType,
    val name: String? = null,
    val amount: Double,
    val date: Long = System.currentTimeMillis(),
    val isSettled: Boolean = false
)
