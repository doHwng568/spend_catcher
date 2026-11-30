package com.spendcatcher.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RawNotificationDao {
    @Query("SELECT * FROM raw_notifications ORDER BY receivedAt DESC, id DESC LIMIT 200")
    fun observeRecent(): Flow<List<RawNotificationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RawNotificationEntity): Long

    @Query("DELETE FROM raw_notifications WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM raw_notifications")
    suspend fun deleteAll()
}
