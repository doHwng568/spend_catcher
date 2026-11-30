package com.spendcatcher.app.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import com.spendcatcher.app.SpendCatcherApp
import com.spendcatcher.app.data.db.RawNotificationEntity
import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.notify.TxNotificationHelper
import com.spendcatcher.app.parser.CategorySuggester
import com.spendcatcher.app.parser.ParseResult
import com.spendcatcher.app.parser.ParserUtils
import com.spendcatcher.app.parser.RawNotificationInput
import com.spendcatcher.app.parser.TransactionType
import com.spendcatcher.app.sync.SyncScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lắng nghe thông báo hệ thống và lưu lại thông báo từ các app đã cấu hình.
 */
class SpendNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val notification = sbn.notification ?: return
        // Bỏ qua thông báo đang chạy liên tục (foreground service) hoặc header nhóm
        val flags = notification.flags
        if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return
        if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: Bundle.EMPTY
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString().orEmpty().trim()
        val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty().trim()

        // Bỏ qua thông báo hoàn toàn trống
        if (title.isEmpty() && text.isEmpty() && bigText.isEmpty()) return

        val app = applicationContext as SpendCatcherApp
        val postTime = sbn.postTime
        val extrasDump = buildExtrasDump(extras)
        val appLabel = resolveAppLabel(pkg)

        serviceScope.launch {
            if (!app.packageFilterStore.shouldCapture(pkg)) return@launch
            app.database.rawNotificationDao().insert(
                RawNotificationEntity(
                    packageName = pkg,
                    appLabel = appLabel,
                    title = title,
                    text = text,
                    bigText = bigText,
                    subText = subText,
                    extrasDump = extrasDump,
                    postTime = postTime
                )
            )

            val input = RawNotificationInput(
                packageName = pkg,
                title = title,
                text = text,
                bigText = bigText,
                postTime = postTime
            )
            when (val result = app.parserRegistry.parse(input)) {
                is ParseResult.Parsed -> {
                    val tx = result.transaction
                    val hash = ParserUtils.computeDedupHash(
                        source = tx.source,
                        type = tx.type,
                        amount = tx.amount,
                        transactionTimeMs = tx.transactionTime,
                        description = tx.description
                    )
                    val entity = TransactionEntity(
                        dedupHash = hash,
                        source = tx.source,
                        packageName = pkg,
                        type = tx.type,
                        amount = tx.amount,
                        balanceAfter = tx.balanceAfter,
                        description = tx.description,
                        rawContent = tx.rawContent,
                        status = TransactionStatus.PENDING_CATEGORY,
                        transactionTime = tx.transactionTime
                    )
                    val insertedRowId = app.database.transactionDao().insertIgnore(entity)
                    if (insertedRowId != -1L) {
                        val history = app.database.transactionDao().getRecentCategorized()
                        val suggestion = CategorySuggester.suggest(tx.description, history)
                        TxNotificationHelper.showNewTransactionAlert(
                            context = applicationContext,
                            tx = entity,
                            suggestedCategory = suggestion
                        )
                        SyncScheduler.enqueueSync(applicationContext)
                    }
                }
                is ParseResult.Unparsed -> {
                    val rawCombined = buildString {
                        if (title.isNotEmpty()) appendLine(title)
                        if (input.combinedBody.isNotEmpty()) append(input.combinedBody)
                    }.trim()
                    val masked = ParserUtils.maskAccountNumbers(rawCombined)
                    val hash = ParserUtils.computeDedupHash(
                        source = "UNPARSED_${result.source}",
                        type = TransactionType.EXPENSE,
                        amount = 0L,
                        transactionTimeMs = postTime,
                        description = masked
                    )
                    app.database.transactionDao().insertIgnore(
                        TransactionEntity(
                            dedupHash = hash,
                            source = result.source,
                            packageName = pkg,
                            type = TransactionType.EXPENSE,
                            amount = 0L,
                            balanceAfter = null,
                            description = "Chưa đọc được: ${result.reason}",
                            rawContent = masked,
                            status = TransactionStatus.UNPARSED,
                            transactionTime = postTime
                        )
                    )
                }
                ParseResult.Ignored, null -> Unit
            }
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolveAppLabel(pkg: String): String {
        return try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(pkg, 0)
            }
            packageManager.getApplicationLabel(info).toString()
        } catch (_: Throwable) {
            pkg
        }
    }

    private fun buildExtrasDump(extras: Bundle): String {
        val keys = listOf(
            Notification.EXTRA_TITLE,
            Notification.EXTRA_TEXT,
            Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_SUB_TEXT,
            Notification.EXTRA_INFO_TEXT,
            Notification.EXTRA_SUMMARY_TEXT
        )
        val lines = mutableListOf<String>()
        for (key in keys) {
            val value = extras.getCharSequence(key)?.toString()?.trim()
            if (!value.isNullOrEmpty()) {
                lines.add("${key.removePrefix("android.")}: $value")
            }
        }
        val textLines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
        if (!textLines.isNullOrEmpty()) {
            lines.add("textLines: ${textLines.joinToString(" | ")}")
        }
        return lines.joinToString("\n")
    }

    companion object {
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isPermissionGranted(context: Context): Boolean {
            return NotificationManagerCompat
                .getEnabledListenerPackages(context)
                .contains(context.packageName)
        }

        fun requestRebindIfPermitted(context: Context) {
            if (isPermissionGranted(context)) {
                requestRebind(
                    ComponentName(context, SpendNotificationListenerService::class.java)
                )
            }
        }
    }
}
