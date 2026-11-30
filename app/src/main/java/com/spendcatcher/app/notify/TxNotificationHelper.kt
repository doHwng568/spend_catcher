package com.spendcatcher.app.notify

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.spendcatcher.app.R
import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.parser.TransactionType
import com.spendcatcher.app.ui.MainActivity
import com.spendcatcher.app.ui.QuickEntryActivity
import java.text.NumberFormat
import java.util.Locale

object TxNotificationHelper {

    private const val CHANNEL_TX_ALERTS = "spend_catcher_tx_alerts"
    private const val CHANNEL_REMINDERS = "spend_catcher_reminders"
    private const val REMINDER_NOTIFICATION_ID = 990_001

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alertChannel = NotificationChannel(
            CHANNEL_TX_ALERTS,
            "Biến động số dư mới",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo nhắc nhập nhanh khi phát hiện giao dịch mới"
            enableVibration(true)
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Nhắc giao dịch chờ phân loại",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Nhắc nhẹ khi còn giao dịch chưa phân loại"
        }

        manager.createNotificationChannel(alertChannel)
        manager.createNotificationChannel(reminderChannel)
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showNewTransactionAlert(
        context: Context,
        tx: TransactionEntity,
        suggestedCategory: String?
    ) {
        if (!hasPostNotificationPermission(context)) return
        ensureChannels(context)

        val quickIntent = QuickEntryActivity.createIntent(context, tx.id)
        val requestCode = tx.id.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            quickIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val amountStr = formatVnd(tx.amount)
        val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
        val title = "${tx.type.displayVi} $sign$amountStr • ${tx.source}"
        val body = buildString {
            append(tx.description)
            if (!suggestedCategory.isNullOrBlank()) {
                append("\nGợi ý: $suggestedCategory")
            }
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_TX_ALERTS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(tx.description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .addAction(0, "Phân loại ngay", pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(requestCode, notification)
    }

    fun showPendingReminder(context: Context, pendingCount: Int) {
        if (pendingCount <= 0 || !hasPostNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            REMINDER_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Bạn còn $pendingCount giao dịch chờ phân loại")
            .setContentText("Chạm để ghi chú nhanh kẻo quên nhé.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(REMINDER_NOTIFICATION_ID, notification)
    }

    fun cancelTransactionAlert(context: Context, txId: String) {
        NotificationManagerCompat.from(context).cancel(txId.hashCode())
    }

    private fun formatVnd(amount: Long): String {
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
        return "${nf.format(amount)}đ"
    }
}
