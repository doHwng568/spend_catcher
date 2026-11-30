package com.spendcatcher.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendcatcher.app.SpendCatcherApp
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.data.prefs.CategoryStore
import com.spendcatcher.app.data.prefs.PackageFilterStore
import com.spendcatcher.app.service.SpendNotificationListenerService
import com.spendcatcher.app.sync.SyncScheduler
import com.spendcatcher.app.ui.theme.SpendCatcherTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpendCatcherTheme {
                SpendCatcherRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpendCatcherRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as SpendCatcherApp
    val scope = rememberCoroutineScope()

    val transactions by app.database.transactionDao()
        .observeAll()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val logs by app.database.rawNotificationDao()
        .observeRecent()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val trackedPackages by app.packageFilterStore.trackedPackages
        .collectAsStateWithLifecycle(initialValue = PackageFilterStore.DEFAULT_PACKAGES)
    val logAllApps by app.packageFilterStore.logAllApps
        .collectAsStateWithLifecycle(initialValue = false)
    val categories by app.categoryStore.categories
        .collectAsStateWithLifecycle(initialValue = CategoryStore.DEFAULT_CATEGORIES)
    val syncConfig by app.syncConfigStore.configFlow
        .collectAsStateWithLifecycle()
    val serviceConnected by SpendNotificationListenerService.isConnected
        .collectAsStateWithLifecycle()

    val pendingCount = remember(transactions) {
        transactions.count { it.status == TransactionStatus.PENDING_CATEGORY }
    }

    var permissionGranted by remember {
        mutableStateOf(SpendNotificationListenerService.isPermissionGranted(context))
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = SpendNotificationListenerService.isPermissionGranted(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentTab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        when (currentTab) {
                            0 -> "SpendCatcher • Giao dịch"
                            1 -> "Nhật ký thông báo thô"
                            else -> "Cài đặt"
                        }
                    )
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (pendingCount > 0) {
                                    Badge { Text("$pendingCount") }
                                }
                            }
                        ) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null)
                        }
                    },
                    label = { Text("Giao dịch") }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.AutoMirrored.Outlined.ReceiptLong, contentDescription = null) },
                    label = { Text("Nhật ký thô") }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Outlined.Tune, contentDescription = null) },
                    label = { Text("Cài đặt") }
                )
            }
        }
    ) { innerPadding ->
        when (currentTab) {
            0 -> TransactionsScreen(
                transactions = transactions,
                permissionGranted = permissionGranted,
                onDeleteOne = { id ->
                    scope.launch { app.database.transactionDao().deleteById(id) }
                },
                modifier = Modifier.padding(innerPadding)
            )
            1 -> RawLogScreen(
                logs = logs,
                permissionGranted = permissionGranted,
                serviceConnected = serviceConnected,
                onDeleteOne = { id ->
                    scope.launch { app.database.rawNotificationDao().deleteById(id) }
                },
                onDeleteAll = {
                    scope.launch { app.database.rawNotificationDao().deleteAll() }
                },
                modifier = Modifier.padding(innerPadding)
            )
            2 -> PackageSettingsScreen(
                trackedPackages = trackedPackages,
                logAllApps = logAllApps,
                categories = categories,
                syncConfig = syncConfig,
                onSaveSyncConfig = { url, token ->
                    app.syncConfigStore.saveConfig(url, token)
                },
                onSyncNow = {
                    SyncScheduler.enqueueSync(context, replaceExisting = true)
                },
                onToggleLogAll = { enabled ->
                    scope.launch { app.packageFilterStore.setLogAllApps(enabled) }
                },
                onTogglePackage = { pkg, enabled ->
                    scope.launch { app.packageFilterStore.setPackageEnabled(pkg, enabled) }
                },
                onAddCustomPackage = { pkg ->
                    scope.launch { app.packageFilterStore.setPackageEnabled(pkg, true) }
                },
                onResetDefaults = {
                    scope.launch { app.packageFilterStore.resetDefaults() }
                },
                onAddCategory = { cat ->
                    scope.launch { app.categoryStore.addCategory(cat) }
                },
                onRemoveCategory = { cat ->
                    scope.launch { app.categoryStore.removeCategory(cat) }
                },
                onResetCategories = {
                    scope.launch { app.categoryStore.resetDefaults() }
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
