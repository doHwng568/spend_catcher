package com.spendcatcher.app.parser

import com.spendcatcher.app.data.db.TransactionEntity
import java.util.Locale

/**
 * Gợi ý danh mục tự động dựa trên lịch sử giao dịch đã phân loại.
 */
object CategorySuggester {
    fun suggest(description: String, history: List<TransactionEntity>): String? {
        val target = normalize(description)
        if (target.isEmpty()) return null

        // 1. Ưu tiên khớp chính xác nội dung đã chuẩn hóa
        history.firstOrNull { normalize(it.description) == target }?.category?.let { return it }

        // 2. Khớp chứa nhau hoặc trùng từ khóa >= 2 từ có nghĩa
        val targetTokens = tokens(target)
        var bestCategory: String? = null
        var bestScore = 0

        for (item in history) {
            val cat = item.category ?: continue
            val histNorm = normalize(item.description)
            if (histNorm.isEmpty()) continue
            if (target.contains(histNorm) || histNorm.contains(target)) {
                return cat
            }
            val common = targetTokens.intersect(tokens(histNorm)).size
            if (common >= 2 && common > bestScore) {
                bestScore = common
                bestCategory = cat
            }
        }
        return bestCategory
    }

    private fun normalize(text: String): String {
        return text.lowercase(Locale.getDefault())
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun tokens(normalized: String): Set<String> {
        return normalized.split(" ")
            .filter { it.length >= 2 }
            .toSet()
    }
}
