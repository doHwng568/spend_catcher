package com.spendcatcher.app.sync

import com.spendcatcher.app.data.db.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface SyncCallResult {
    data class Success(val message: String) : SyncCallResult
    data class Failure(val error: String, val isTransient: Boolean) : SyncCallResult
}

object SheetSyncClient {

    suspend fun syncTransaction(
        webAppUrl: String,
        secretToken: String,
        tx: TransactionEntity
    ): SyncCallResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("token", secretToken)
            put("id", tx.id)
            put("dateTime", formatSheetTime(tx.transactionTime))
            put("source", tx.source)
            put("type", tx.type.displayVi)
            put("amount", tx.amount)
            put("balanceAfter", tx.balanceAfter ?: "")
            put("category", tx.category ?: "Chờ phân loại")
            put("note", tx.note)
            put("rawContent", tx.rawContent)
        }
        postJson(webAppUrl, payload)
    }

    suspend fun sendTestRow(
        webAppUrl: String,
        secretToken: String
    ): SyncCallResult = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("token", secretToken)
            put("id", "TEST-${System.currentTimeMillis()}")
            put("dateTime", formatSheetTime(System.currentTimeMillis()))
            put("source", "SpendCatcher Test")
            put("type", "Chi")
            put("amount", 1000)
            put("balanceAfter", 99000)
            put("category", "Khác")
            put("note", "Dòng kiểm tra kết nối từ SpendCatcher")
            put("rawContent", "Test connection")
        }
        postJson(webAppUrl, payload)
    }

    private fun postJson(webAppUrl: String, payload: JSONObject): SyncCallResult {
        var conn: HttpURLConnection? = null
        return try {
            val url = URL(webAppUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 15_000
                readTimeout = 15_000
                instanceFollowRedirects = false
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }

            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload.toString())
                writer.flush()
            }

            val code = conn.responseCode
            val responseText = if (code in 300..399) {
                val location = conn.getHeaderField("Location")
                if (!location.isNullOrBlank()) {
                    followRedirectGet(location)
                } else {
                    ""
                }
            } else if (code in 200..299) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                val err = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                return SyncCallResult.Failure("HTTP $code: $err", isTransient = code >= 500)
            }

            if (responseText.isBlank()) {
                return SyncCallResult.Success("Đã gửi thành công")
            }

            val json = JSONObject(responseText)
            if (json.optBoolean("ok", false)) {
                val action = json.optString("action", "synced")
                SyncCallResult.Success("Thành công ($action)")
            } else {
                val errorMsg = json.optString("error", "Lỗi không xác định từ Apps Script")
                SyncCallResult.Failure(errorMsg, isTransient = false)
            }
        } catch (t: Throwable) {
            SyncCallResult.Failure(t.message ?: "Lỗi kết nối mạng", isTransient = true)
        } finally {
            conn?.disconnect()
        }
    }

    private fun followRedirectGet(location: String): String {
        var redirectConn: HttpURLConnection? = null
        return try {
            redirectConn = (URL(location).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
            }
            redirectConn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            redirectConn?.disconnect()
        }
    }

    private fun formatSheetTime(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(epochMs))
    }
}
