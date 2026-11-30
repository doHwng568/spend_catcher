package com.spendcatcher.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.spendcatcher.app.data.db.RawNotificationEntity
import com.spendcatcher.app.service.SpendNotificationListenerService
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LogFilter(val label: String) {
    ALL("Tất cả"),
    TPBANK("TPBank"),
    TECHCOMBANK("Techcombank"),
    MOMO("MoMo"),
    OTHER("Khác")
}

@Composable
fun RawLogScreen(
    logs: List<RawNotificationEntity>,
    permissionGranted: Boolean,
    serviceConnected: Boolean,
    onDeleteOne: (Long) -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(LogFilter.ALL) }
    var detailItem by remember { mutableStateOf<RawNotificationEntity?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filteredLogs = remember(logs, selectedFilter) {
        logs.filter { item ->
            when (selectedFilter) {
                LogFilter.ALL -> true
                LogFilter.TPBANK -> item.packageName.contains("tpb", ignoreCase = true)
                LogFilter.TECHCOMBANK -> item.packageName.contains("techcombank", ignoreCase = true)
                LogFilter.MOMO -> item.packageName.contains("momo", ignoreCase = true)
                LogFilter.OTHER -> !item.packageName.contains("tpb", ignoreCase = true) &&
                    !item.packageName.contains("techcombank", ignoreCase = true) &&
                    !item.packageName.contains("momo", ignoreCase = true)
            }
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        ListenerStatusBanner(
            permissionGranted = permissionGranted,
            serviceConnected = serviceConnected,
            onOpenListenerSettings = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            onOpenAppInfo = {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
                context.startActivity(intent)
            },
            onRebind = {
                SpendNotificationListenerService.requestRebindIfPermitted(context)
                Toast.makeText(context, "Đang yêu cầu kết nối lại dịch vụ...", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LogFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }
            if (logs.isNotEmpty()) {
                IconButton(onClick = { confirmClearAll = true }) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = "Xóa tất cả"
                    )
                }
            }
        }

        if (filteredLogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsActive,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Chưa có thông báo nào được ghi",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Hãy bật quyền đọc thông báo ở trên. Khi TPBank, Techcombank hoặc MoMo gửi biến động số dư, mẫu thô sẽ hiện tại đây để bạn copy gửi lại làm parser.",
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
                items(filteredLogs, key = { it.id }) { item ->
                    RawNotificationCard(
                        item = item,
                        onClick = { detailItem = item },
                        onCopy = { copyRawSample(context, item) }
                    )
                }
            }
        }
    }

    detailItem?.let { item ->
        AlertDialog(
            onDismissRequest = { detailItem = null },
            title = { Text("${item.appLabel} (${item.packageName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Thời gian: ${formatTime(item.postTime)}",
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        text = item.extrasDump.ifEmpty { "${item.title}\n${item.bigText.ifEmpty { item.text }}" },
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    copyRawSample(context, item)
                    detailItem = null
                }) {
                    Text("Copy mẫu")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    onDeleteOne(item.id)
                    detailItem = null
                }) {
                    Text("Xóa")
                }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("Xóa toàn bộ nhật ký thô?") },
            text = { Text("Thao tác này sẽ xóa tất cả thông báo đã lưu trên máy.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteAll()
                    confirmClearAll = false
                }) {
                    Text("Xóa hết")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun ListenerStatusBanner(
    permissionGranted: Boolean,
    serviceConnected: Boolean,
    onOpenListenerSettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRebind: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAndroid13Guide by remember { mutableStateOf(false) }

    val containerColor = when {
        permissionGranted && serviceConnected -> Color(0xFFD1FAE5)
        permissionGranted -> Color(0xFFFEF3C7)
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when {
        permissionGranted && serviceConnected -> Color(0xFF065F46)
        permissionGranted -> Color(0xFF92400E)
        else -> MaterialTheme.colorScheme.onErrorContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (permissionGranted && serviceConnected) {
                        Icons.Outlined.CheckCircle
                    } else {
                        Icons.Outlined.ErrorOutline
                    },
                    contentDescription = null,
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            permissionGranted && serviceConnected -> "Đang lắng nghe thông báo"
                            permissionGranted -> "Đã cấp quyền, dịch vụ đang chờ kết nối"
                            else -> "Chưa bật quyền đọc thông báo"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor
                    )
                    Text(
                        text = when {
                            permissionGranted && serviceConnected -> "Sẵn sàng ghi lại thông báo từ các app đã chọn."
                            permissionGranted -> "Bấm Kết nối lại nếu thông báo mới không vào."
                            else -> "Cần cấp quyền Notification Access để đọc biến động số dư."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor
                    )
                }
            }

            if (!permissionGranted) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onOpenListenerSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bật quyền ngay")
                    }
                    OutlinedButton(onClick = { showAndroid13Guide = !showAndroid13Guide }) {
                        Text(if (showAndroid13Guide) "Ẩn hướng dẫn" else "Bị mờ nút?")
                    }
                }
            } else if (!serviceConnected) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(onClick = onRebind) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kết nối lại")
                }
            }

            if (showAndroid13Guide && !permissionGranted) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Android 13+ chặn quyền đọc thông báo với app cài từ APK. Nếu thấy công tắc bị mờ:\n1. Bấm \"Mở Thông tin ứng dụng\" bên dưới.\n2. Bấm biểu tượng 3 chấm (⋮) ở góc trên phải -> chọn \"Cho phép cài đặt bị hạn chế\".\n3. Quay lại bật quyền đọc thông báo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = contentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(onClick = onOpenAppInfo) {
                    Text("Mở Thông tin ứng dụng")
                }
            }
        }
    }
}

@Composable
private fun RawNotificationCard(
    item: RawNotificationEntity,
    onClick: () -> Unit,
    onCopy: () -> Unit
) {
    val body = item.bigText.ifEmpty { item.text }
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${item.packageName} • ${formatTime(item.postTime)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Copy mẫu"
                    )
                }
            }
            if (item.title.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
            }
            if (body.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatTime(epochMs: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(epochMs))
}

private fun copyRawSample(context: Context, item: RawNotificationEntity) {
    val payload = buildString {
        appendLine("App: ${item.appLabel} (${item.packageName})")
        appendLine("Time: ${formatTime(item.postTime)}")
        if (item.title.isNotEmpty()) appendLine("Title: ${item.title}")
        if (item.text.isNotEmpty()) appendLine("Text: ${item.text}")
        if (item.bigText.isNotEmpty() && item.bigText != item.text) appendLine("BigText: ${item.bigText}")
        if (item.subText.isNotEmpty()) appendLine("SubText: ${item.subText}")
    }.trim()
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("SpendCatcher Sample", payload))
    Toast.makeText(context, "Đã copy mẫu thông báo", Toast.LENGTH_SHORT).show()
}
