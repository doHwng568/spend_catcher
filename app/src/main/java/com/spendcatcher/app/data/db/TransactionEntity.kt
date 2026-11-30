package com.spendcatcher.app.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.spendcatcher.app.parser.TransactionType
import java.util.UUID

enum class TransactionStatus(val displayVi: String) {
    PENDING_CATEGORY("Chờ phân loại"),
    CATEGORIZED("Đã phân loại"),
    UNPARSED("Chưa parse được")
}

enum class SyncStatus {
    PENDING,
    SYNCED,
    FAILED
}

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["dedupHash"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val dedupHash: String,
    val source: String,
    val packageName: String,
    val type: TransactionType,
    val amount: Long,
    val balanceAfter: Long?,
    val description: String,
    val rawContent: String,
    val category: String? = null,
    val note: String = "",
    val status: TransactionStatus = TransactionStatus.PENDING_CATEGORY,
    val syncStatus: SyncStatus = SyncStatus.PENDING,
    val transactionTime: Long,
    val createdAt: Long = System.currentTimeMillis()
)
