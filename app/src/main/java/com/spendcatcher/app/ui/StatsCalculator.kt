package com.spendcatcher.app.ui

import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.parser.TransactionType
import java.util.Calendar

data class CategoryTotal(
    val category: String,
    val amount: Long,
    val ratio: Float
)

data class MonthlyStats(
    val totalIncome: Long,
    val totalExpense: Long,
    val internalTransferTotal: Long,
    val expenseByCategory: List<CategoryTotal>,
    val uncategorizedCount: Int
)

object StatsCalculator {
    const val INTERNAL_TRANSFER_CATEGORY = "Chuyển nội bộ"

    fun compute(
        transactions: List<TransactionEntity>,
        year: Int,
        monthZeroBased: Int
    ): MonthlyStats {
        val cal = Calendar.getInstance()
        val inMonth = transactions.filter { tx ->
            if (tx.status == TransactionStatus.UNPARSED) return@filter false
            cal.timeInMillis = tx.transactionTime
            cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == monthZeroBased
        }

        var income = 0L
        var expense = 0L
        var internalTransfer = 0L
        var uncategorized = 0
        val expenseBuckets = mutableMapOf<String, Long>()

        for (tx in inMonth) {
            if (tx.status == TransactionStatus.PENDING_CATEGORY) {
                uncategorized++
            }
            if (tx.category == INTERNAL_TRANSFER_CATEGORY) {
                internalTransfer += tx.amount
                continue
            }
            when (tx.type) {
                TransactionType.INCOME -> income += tx.amount
                TransactionType.EXPENSE -> {
                    expense += tx.amount
                    val cat = tx.category?.takeIf { it.isNotBlank() } ?: "Chưa phân loại"
                    expenseBuckets[cat] = (expenseBuckets[cat] ?: 0L) + tx.amount
                }
            }
        }

        val breakdown = expenseBuckets.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                val ratio = if (expense > 0L) amt.toFloat() / expense.toFloat() else 0f
                CategoryTotal(category = cat, amount = amt, ratio = ratio)
            }

        return MonthlyStats(
            totalIncome = income,
            totalExpense = expense,
            internalTransferTotal = internalTransfer,
            expenseByCategory = breakdown,
            uncategorizedCount = uncategorized
        )
    }
}
