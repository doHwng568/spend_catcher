package com.spendcatcher.app.ui

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.spendcatcher.app.BuildConfig
import com.spendcatcher.app.data.prefs.PackageFilterStore
import com.spendcatcher.app.data.prefs.PresetBankApp
import com.spendcatcher.app.data.prefs.SyncConfig
import com.spendcatcher.app.parser.BankRulesConfig
import com.spendcatcher.app.sync.BankRulesSyncClient
import com.spendcatcher.app.sync.RulesFetchResult
import com.spendcatcher.app.sync.SheetSyncClient
import com.spendcatcher.app.sync.SyncCallResult
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PackageSettingsScreen(
    trackedPackages: Set<String>,
    logAllApps: Boolean,
    categories: List<String>,
    syncConfig: SyncConfig,
    bankRules: BankRulesConfig,
    rulesLastUpdatedAt: Long,
    onRefreshBankRules: suspend () -> String,
    onOpenOnboarding: () -> Unit,
    onSaveSyncConfig: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onToggleLogAll: (Boolean) -> Unit,
    onTogglePackage: (String, Boolean) -> Unit,
    onAddCustomPackage: (String) -> Unit,
    onResetDefaults: () -> Unit,
    onAddCategory: (String) -> Unit,
    onRemoveCategory: (String) -> Unit,
    onResetCategories: () -> Unit,
    onClearAllTestData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmClearTestData by remember { mutableStateOf(false) }

    var urlInput by remember(syncConfig.webAppUrl) { mutableStateOf(syncConfig.webAppUrl) }
    var tokenInput by remember(syncConfig.secretToken) { mutableStateOf(syncConfig.secretToken) }
    var showToken by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var testResultText by remember { mutableStateOf<String?>(null) }
    var testResultOk by remember { mutableStateOf(false) }
    var isUpdatingRules by remember { mutableStateOf(false) }

    var customInput by remember { mutableStateOf("") }
    var categoryInput by remember { mutableStateOf("") }

    val dynamicPresetApps = remember(bankRules) {
        val fromRules = bankRules.banks.flatMap { rule ->
            rule.packages.map { pkg -> PresetBankApp(rule.appLabel, pkg) }
        }
        fromRules.ifEmpty { PackageFilterStore.PRESET_APPS }
    }
    val presetSet = remember(dynamicPresetApps) {
        dynamicPresetApps.map { it.packageName }.toSet()
    }
    val customPackages = remember(trackedPackages, presetSet) {
        trackedPackages.filter { it !in presetSet }.sorted()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            OutlinedButton(
                onClick = onOpenOnboarding,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Kiểm tra quyền & Hướng dẫn chạy nền")
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Đồng bộ Google Sheet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("Web App URL (Apps Script)") },
                        placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Secret Token") },
                        singleLine = true,
                        visualTransformation = if (showToken) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Hiện/ẩn token"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onSaveSyncConfig(urlInput, tokenInput)
                                Toast.makeText(context, "Đã lưu cấu hình đồng bộ", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Lưu cấu hình")
                        }
                        OutlinedButton(
                            enabled = !isTesting && urlInput.isNotBlank() && tokenInput.isNotBlank(),
                            onClick = {
                                isTesting = true
                                testResultText = null
                                scope.launch {
                                    onSaveSyncConfig(urlInput, tokenInput)
                                    val res = SheetSyncClient.sendTestRow(urlInput.trim(), tokenInput.trim())
                                    when (res) {
                                        is SyncCallResult.Success -> {
                                            testResultOk = true
                                            testResultText = "Gửi thử thành công! Kiểm tra tab GiaoDich trên Google Sheet."
                                        }
                                        is SyncCallResult.Failure -> {
                                            testResultOk = false
                                            testResultText = "Lỗi: ${res.error}"
                                        }
                                    }
                                    isTesting = false
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isTesting) "Đang gửi..." else "Gửi thử 1 dòng")
                        }
                    }
                    if (syncConfig.isConfigured) {
                        OutlinedButton(
                            onClick = {
                                onSyncNow()
                                Toast.makeText(context, "Đang đồng bộ nền lên Google Sheet...", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Đồng bộ ngay các giao dịch chờ")
                        }
                    }
                    testResultText?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (testResultOk) Color(0xFF047857) else Color(0xFFDC2626)
                        )
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ghi tất cả thông báo (Debug)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Bật tạm nếu bạn chưa chắc package name của app ngân hàng.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = logAllApps,
                        onCheckedChange = onToggleLogAll
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ngân hàng / ví được hỗ trợ (${bankRules.banks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    val updatedLabel = if (rulesLastUpdatedAt > 0L) {
                        val sdf = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                        "Rule v${bankRules.version} • Cập nhật ${sdf.format(Date(rulesLastUpdatedAt))}"
                    } else {
                        "Rule mặc định v${bankRules.version}"
                    }
                    Text(
                        text = updatedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    enabled = !isUpdatingRules,
                    onClick = {
                        isUpdatingRules = true
                        scope.launch {
                            val msg = onRefreshBankRules()
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            isUpdatingRules = false
                        }
                    }
                ) {
                    Text(if (isUpdatingRules) "Đang tải..." else "Cập nhật")
                }
            }
        }

        items(dynamicPresetApps, key = { it.packageName }) { preset ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = preset.packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preset.packageName in trackedPackages,
                        onCheckedChange = { checked ->
                            onTogglePackage(preset.packageName, checked)
                        }
                    )
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Text(
                text = "Thêm package name khác",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = customInput,
                    onValueChange = { customInput = it },
                    label = { Text("Ví dụ: com.vnpay.bidv") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = customInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomPackage(trimmed)
                            customInput = ""
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Thêm")
                }
            }
        }

        items(customPackages, key = { it }) { pkg ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pkg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { onTogglePackage(pkg, false) }) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = "Xóa package"
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(
                onClick = onResetDefaults,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Khôi phục danh sách nguồn mặc định")
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Danh mục thu / chi",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onResetCategories) {
                    Text("Mặc định")
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = categoryInput,
                    onValueChange = { categoryInput = it },
                    label = { Text("Thêm danh mục mới") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val trimmed = categoryInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCategory(trimmed)
                            categoryInput = ""
                        }
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Thêm danh mục")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    InputChip(
                        selected = false,
                        onClick = { if (categories.size > 1) onRemoveCategory(cat) },
                        label = { Text(cat) },
                        trailingIcon = {
                            if (categories.size > 1) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Xóa $cat",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    )
                }
            }
        }

        if (BuildConfig.DEBUG) {
            item {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Button(
                    onClick = { confirmClearTestData = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Dọn dữ liệu test (Xóa hết giao dịch & log)")
                }
            }
        }
    }

    if (confirmClearTestData) {
        AlertDialog(
            onDismissRequest = { confirmClearTestData = false },
            title = { Text("Dọn sạch dữ liệu test?") },
            text = {
                Text("Toàn bộ giao dịch và nhật ký thông báo thô trên app sẽ bị xóa. Cấu hình Google Sheet và danh mục vẫn được giữ lại.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onClearAllTestData()
                    confirmClearTestData = false
                    Toast.makeText(context, "Đã dọn sạch dữ liệu test", Toast.LENGTH_SHORT).show()
                }) {
                    Text("Xóa sạch")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearTestData = false }) {
                    Text("Hủy")
                }
            }
        )
    }
}
