package com.spendcatcher.app.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.spendcatcher.app.notify.TxNotificationHelper
import com.spendcatcher.app.service.SpendNotificationListenerService

@SuppressLint("BatteryLife")
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    var listenerGranted by remember {
        mutableStateOf(SpendNotificationListenerService.isPermissionGranted(context))
    }
    var postNotiGranted by remember {
        mutableStateOf(TxNotificationHelper.hasPostNotificationPermission(context))
    }
    var batteryIgnored by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }

    val postNotiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        postNotiGranted = granted
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                listenerGranted = SpendNotificationListenerService.isPermissionGranted(context)
                postNotiGranted = TxNotificationHelper.hasPostNotificationPermission(context)
                batteryIgnored = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Chào mừng đến với SpendCatcher",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Để app tự động bắt biến động số dư ổn định dưới nền (không bị hệ điều hành tắt), bạn hãy cấp đủ các quyền bên dưới:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OnboardingStepCard(
                icon = Icons.Outlined.NotificationsActive,
                title = "1. Quyền đọc thông báo",
                description = "Cho phép app đọc thông báo biến động từ TPBank, Techcombank, MoMo.\n• Nếu nút gạt bị mờ trên Android 13+, bấm 'Thông tin app' -> góc trên phải (⋮) -> 'Cho phép cài đặt bị hạn chế'.",
                isDone = listenerGranted,
                primaryActionLabel = if (listenerGranted) "Đã cấp quyền" else "Mở Cài đặt quyền",
                onPrimaryAction = {
                    context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                },
                secondaryActionLabel = "Thông tin app",
                onSecondaryAction = { openAppInfo(context) }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                OnboardingStepCard(
                    icon = Icons.Outlined.NotificationsNone,
                    title = "2. Quyền hiển thị thông báo",
                    description = "Dùng để hiện thông báo nhắc nhập nhanh 1 chạm ngay khi có tiền ra/vào.",
                    isDone = postNotiGranted,
                    primaryActionLabel = if (postNotiGranted) "Đã cấp quyền" else "Cấp quyền thông báo",
                    onPrimaryAction = {
                        postNotiLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                )
            }

            OnboardingStepCard(
                icon = Icons.Outlined.BatterySaver,
                title = "3. Tắt tối ưu pin cho SpendCatcher",
                description = "Ngăn Android đưa app vào chế độ ngủ sâu làm mất kết nối đọc thông báo.",
                isDone = batteryIgnored,
                primaryActionLabel = if (batteryIgnored) "Đã tắt tối ưu pin" else "Tắt tối ưu pin",
                onPrimaryAction = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                }
            )

            OnboardingStepCard(
                icon = Icons.Outlined.RocketLaunch,
                title = "4. Cho phép tự khởi động (Xiaomi / OPPO / Samsung)",
                description = "Nếu bạn dùng Xiaomi, OPPO, Vivo hoặc Samsung, hãy mở 'Thông tin app' -> Pin / Tự khởi động -> chọn 'Không hạn chế' và bật 'Tự khởi động' để app chạy bền bỉ.",
                isDone = false,
                primaryActionLabel = "Mở Thông tin app",
                onPrimaryAction = { openAppInfo(context) }
            )

            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onFinish,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(if (listenerGranted) "Bắt đầu sử dụng" else "Bỏ qua tạm, vào màn hình chính")
            }
        }
    }
}

@Composable
private fun OnboardingStepCard(
    icon: ImageVector,
    title: String,
    description: String,
    isDone: Boolean,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    val containerColor = if (isDone) {
        Color(0xFFD1FAE5)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isDone) Icons.Outlined.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (isDone) Color(0xFF065F46) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDone) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = if (isDone) Color(0xFF065F46) else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isDone) {
                    OutlinedButton(onClick = onPrimaryAction) {
                        Text(primaryActionLabel)
                    }
                } else {
                    Button(onClick = onPrimaryAction) {
                        Text(primaryActionLabel)
                    }
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    OutlinedButton(onClick = onSecondaryAction) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}

private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return pm.isIgnoringBatteryOptimizations(context.packageName)
}

private fun openAppInfo(context: Context) {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
    }
    context.startActivity(intent)
}
