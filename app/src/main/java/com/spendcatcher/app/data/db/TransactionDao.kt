package com.spendcatcher.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY transactionTime DESC, createdAt DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE status = 'CATEGORIZED' AND category IS NOT NULL ORDER BY transactionTime DESC LIMIT 200")
    suspend fun getRecentCategorized(): List<TransactionEntity>

    @Query(
        """
        UPDATE transactions
        SET category = :category,
            note = :note,
            status = :status
        WHERE id = :id
        """
    )
    suspend fun updateCategoryAndNote(
        id: String,
        category: String,
        note: String,
        status: TransactionStatus = TransactionStatus.CATEGORIZED
    )

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(transaction: TransactionEntity): Long

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}
