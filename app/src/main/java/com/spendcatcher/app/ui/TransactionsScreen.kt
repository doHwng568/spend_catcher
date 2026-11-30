package com.spendcatcher.app.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.spendcatcher.app.data.db.SyncStatus
import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.notify.TxNotificationHelper
import com.spendcatcher.app.parser.TransactionType
import com.spendcatcher.app.service.SpendNotificationListenerService
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class TxFilter(val label: String) {
    ALL("Tất cả"),
    PENDING("Chờ phân loại"),
    TPBANK("TPBank"),
    TECHCOMBANK("Techcombank"),
    MOMO("MoMo"),
    UNPARSED("Chưa parse")
}

@Composable
fun TransactionsScreen(
    transactions: List<TransactionEntity>,
    permissionGranted: Boolean,
    serviceConnected: Boolean,
    onDeleteOne: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(TxFilter.ALL) }
    var unparsedDetail by remember { mutableStateOf<TransactionEntity?>(null) }
    var postNotiGranted by remember {
        mutableStateOf(TxNotificationHelper.hasPostNotificationPermission(context))
    }

    val requestPostNotiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotiGranted = granted
    }

    val pendingList = remember(transactions) {
        transactions.filter { it.status == TransactionStatus.PENDING_CATEGORY }
    }

    val filtered = remember(transactions, selectedFilter) {
        transactions.filter { tx ->
            when (selectedFilter) {
                TxFilter.ALL -> true
                TxFilter.PENDING -> tx.status == TransactionStatus.PENDING_CATEGORY
                TxFilter.TPBANK -> tx.source == "TPBank"
                TxFilter.TECHCOMBANK -> tx.source == "Techcombank"
                TxFilter.MOMO -> tx.source == "MoMo"
                TxFilter.UNPARSED -> tx.status == TransactionStatus.UNPARSED
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (permissionGranted && serviceConnected) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF047857),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Đang lắng nghe biến động số dư",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFF047857)
                )
            }
        } else if (permissionGranted) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã cấp quyền, dịch vụ đang chờ kết nối",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        SpendNotificationListenerService.requestRebindIfPermitted(context)
                        Toast.makeText(context, "Đang kết nối lại...", Toast.LENGTH_SHORT).show()
                    }) {
                        Text("Kết nối lại")
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã mất quyền đọc thông báo",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                    }) {
                        Text("Bật ngay")
                    }
                }
            }
        }

        if (!postNotiGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cần quyền hiển thị thông báo để nhắc nhập nhanh",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(onClick = {
                        requestPostNotiLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }) {
                        Text("Cấp quyền")
                    }
                }
            }
        }

        if (pendingList.isNotEmpty() && selectedFilter != TxFilter.PENDING) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .clickable { selectedFilter = TxFilter.PENDING },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chờ phân loại",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    Badge {
                        Text("${pendingList.size}")
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TxFilter.entries.forEach { filter ->
                val label = if (filter == TxFilter.PENDING && pendingList.isNotEmpty()) {
                    "${filter.label} (${pendingList.size})"
                } else {
                    filter.label
                }
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = if (selectedFilter == TxFilter.PENDING) {
                        "Không có giao dịch chờ phân loại"
                    } else {
                        "Chưa có giao dịch nào"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Khi có biến động số dư từ TPBank, Techcombank hoặc MoMo, app sẽ bắn thông báo nhắc bạn phân loại 1 chạm.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { tx ->
                    TransactionCard(
                        tx = tx,
                        onClick = {
                            if (tx.status == TransactionStatus.UNPARSED) {
                                unparsedDetail = tx
                            } else {
                                context.startActivity(QuickEntryActivity.createIntent(context, tx.id))
                            }
                        }
                    )
                }
            }
        }
    }

    unparsedDetail?.let { tx ->
        AlertDialog(
            onDismissRequest = { unparsedDetail = null },
            title = { Text("${tx.source} • Chưa parse được") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Thời gian: ${formatTxTime(tx.transactionTime)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = tx.rawContent,
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("SpendCatcher Tx", tx.rawContent))
                    Toast.makeText(context, "Đã copy nội dung", Toast.LENGTH_SHORT).show()
                    unparsedDetail = null
                }) {
                    Text("Copy")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteOne(tx.id)
                    unparsedDetail = null
                }) {
                    Text("Xóa")
                }
            }
        )
    }
}

@Composable
private fun TransactionCard(
    tx: TransactionEntity,
    onClick: () -> Unit
) {
    val isUnparsed = tx.status == TransactionStatus.UNPARSED
    val isPending = tx.status == TransactionStatus.PENDING_CATEGORY
    val amountColor = when {
        isUnparsed -> Color(0xFFB45309)
        tx.type == TransactionType.INCOME -> Color(0xFF047857)
        else -> Color(0xFFDC2626)
    }
    val amountPrefix = if (tx.type == TransactionType.INCOME) "+" else "-"

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = tx.source,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                if (!tx.category.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = tx.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (isPending) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Chờ phân loại",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (isUnparsed) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = amountColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Chưa parse",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = amountColor
                    )
                } else {
                    Text(
                        text = "$amountPrefix${formatVnd(tx.amount)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = amountColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tx.description,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (tx.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Ghi chú: ${tx.note}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val syncLabel = when {
                    isUnparsed -> ""
                    tx.syncStatus == SyncStatus.SYNCED -> " • Đã lên Sheet"
                    tx.syncStatus == SyncStatus.FAILED -> " • Lỗi đồng bộ"
                    else -> " • Chờ đồng bộ"
                }
                Text(
                    text = "${formatTxTime(tx.transactionTime)}$syncLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (tx.syncStatus == SyncStatus.FAILED) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                tx.balanceAfter?.let { bal ->
                    Text(
                        text = "Số dư: ${formatVnd(bal)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatVnd(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
    return "${nf.format(amount)}đ"
}

private fun formatTxTime(epochMs: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(epochMs))
}
