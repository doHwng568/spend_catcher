package com.spendcatcher.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.spendcatcher.app.SpendCatcherApp
import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.data.prefs.CategoryStore
import com.spendcatcher.app.notify.TxNotificationHelper
import com.spendcatcher.app.parser.CategorySuggester
import com.spendcatcher.app.parser.TransactionType
import com.spendcatcher.app.sync.SyncScheduler
import com.spendcatcher.app.ui.theme.SpendCatcherTheme
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class QuickEntryActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val txId = intent.getStringExtra(EXTRA_TRANSACTION_ID)
        if (txId.isNullOrBlank()) {
            finish()
            return
        }

        setContent {
            SpendCatcherTheme {
                QuickEntryScreen(
                    txId = txId,
                    onDone = { finish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
    }

    companion object {
        const val EXTRA_TRANSACTION_ID = "extra_transaction_id"

        fun createIntent(context: Context, transactionId: String): Intent {
            return Intent(context, QuickEntryActivity::class.java).apply {
                putExtra(EXTRA_TRANSACTION_ID, transactionId)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun QuickEntryScreen(
    txId: String,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as SpendCatcherApp
    val scope = rememberCoroutineScope()

    val categories by app.categoryStore.categories
        .collectAsStateWithLifecycle(initialValue = CategoryStore.DEFAULT_CATEGORIES)

    var transaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var suggestedCategory by remember { mutableStateOf<String?>(null) }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(txId) {
        val tx = app.database.transactionDao().getById(txId)
        transaction = tx
        if (tx != null) {
            note = tx.note
            val history = app.database.transactionDao().getRecentCategorized()
            val suggestion = CategorySuggester.suggest(tx.description, history)
            suggestedCategory = suggestion
            selectedCategory = tx.category ?: suggestion
        }
        loaded = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nhập nhanh giao dịch") },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Đóng")
                    }
                }
            )
        }
    ) { innerPadding ->
        val tx = transaction
        if (!loaded) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Đang tải giao dịch...")
            }
        } else if (tx == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Không tìm thấy giao dịch.")
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onDone) { Text("Đóng") }
            }
        } else {
            val isIncome = tx.type == TransactionType.INCOME
            val amountColor = if (isIncome) Color(0xFF047857) else Color(0xFFDC2626)
            val sign = if (isIncome) "+" else "-"

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = "${tx.source} • ${tx.type.displayVi}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = formatQuickTime(tx.transactionTime),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$sign${formatQuickVnd(tx.amount)}",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = amountColor
                        )
                        Text(
                            text = tx.description,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        tx.balanceAfter?.let { bal ->
                            Text(
                                text = "Số dư sau GD: ${formatQuickVnd(bal)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chọn danh mục (1 chạm)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (!suggestedCategory.isNullOrBlank()) {
                            Text(
                                text = "Gợi ý: $suggestedCategory",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSuggested = cat == suggestedCategory
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = {
                                    Text(if (isSuggested) "$cat ★" else cat)
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Ghi chú (tùy chọn)") },
                    placeholder = { Text("Ví dụ: Ăn trưa với đồng nghiệp") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        val chosen = selectedCategory ?: return@Button
                        scope.launch {
                            app.database.transactionDao().updateCategoryAndNote(
                                id = tx.id,
                                category = chosen,
                                note = note.trim(),
                                status = TransactionStatus.CATEGORIZED
                            )
                            TxNotificationHelper.cancelTransactionAlert(context, tx.id)
                            SyncScheduler.enqueueSync(context, replaceExisting = true)
                            Toast.makeText(context, "Đã lưu: $chosen", Toast.LENGTH_SHORT).show()
                            onDone()
                        }
                    },
                    enabled = selectedCategory != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Lưu giao dịch")
                }
            }
        }
    }
}

private fun formatQuickVnd(amount: Long): String {
    val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
    return "${nf.format(amount)}đ"
}

private fun formatQuickTime(epochMs: Long): String {
    val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(epochMs))
}
