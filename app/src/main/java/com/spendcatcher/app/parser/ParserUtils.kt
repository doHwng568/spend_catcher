package com.spendcatcher.app.parser

import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Locale

internal object ParserUtils {
    fun parseVndAmount(raw: String): Long? {
        val digits = raw.replace(".", "").replace(",", "").trim()
        return digits.toLongOrNull()
    }

    fun maskAccountNumbers(text: String): String {
        // Che bớt số tài khoản dài (giữ 4 số cuối) để tuân thủ quyền riêng tư
        return text.replace(Regex("""\b(\d{4,})(\d{4})\b""")) { match ->
            "xxxx${match.groupValues[2]}"
        }
    }

    fun parseDateTimeOrFallback(dateStr: String, pattern: String, fallbackMs: Long): Long {
        return try {
            val sdf = SimpleDateFormat(pattern, Locale.getDefault())
            sdf.parse(dateStr)?.time ?: fallbackMs
        } catch (_: Throwable) {
            fallbackMs
        }
    }

    fun computeDedupHash(
        source: String,
        type: TransactionType,
        amount: Long,
        transactionTimeMs: Long,
        description: String
    ): String {
        val minuteBucket = transactionTimeMs / 60_000L
        val normalizedDesc = description.trim().lowercase(Locale.getDefault())
            .replace(Regex("""\s+"""), " ")
        val raw = "$source|${type.name}|$amount|$minuteBucket|$normalizedDesc"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
