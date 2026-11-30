package com.spendcatcher.app.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Lưu bản ghi thông báo thô nhận được từ NotificationListenerService
 * để phục vụ kiểm tra mẫu thật và debug parser.
 */
@Entity(tableName = "raw_notifications")
data class RawNotificationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val bigText: String,
    val subText: String,
    val extrasDump: String,
    val postTime: Long,
    val receivedAt: Long = System.currentTimeMillis()
)
