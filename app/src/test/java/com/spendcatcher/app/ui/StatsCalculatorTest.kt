package com.spendcatcher.app.ui

import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import com.spendcatcher.app.parser.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class StatsCalculatorTest {

    private fun tx(
        type: TransactionType,
        amount: Long,
        category: String?,
        status: TransactionStatus = TransactionStatus.CATEGORIZED,
        monthZeroBased: Int = 10,
        year: Int = 2026
    ): TransactionEntity {
        val cal = Calendar.getInstance().apply {
            set(year, monthZeroBased, 15, 12, 0, 0)
        }
        return TransactionEntity(
            dedupHash = "$type-$amount-$category-${System.nanoTime()}",
            source = "TPBank",
            packageName = "com.tpb.mb.gprsandroid",
            type = type,
            amount = amount,
            balanceAfter = null,
            description = "Test",
            rawContent = "Test",
            category = category,
            status = status,
            transactionTime = cal.timeInMillis
        )
    }

    @Test
    fun excludes_internal_transfers_and_unparsed_from_totals() {
        val list = listOf(
            tx(TransactionType.INCOME, 10_000_000L, "Lương"),
            tx(TransactionType.EXPENSE, 150_000L, "Ăn uống"),
            tx(TransactionType.EXPENSE, 50_000L, "Chuyển nội bộ"),
            tx(TransactionType.INCOME, 50_000L, "Chuyển nội bộ"),
            tx(TransactionType.EXPENSE, 999_000L, null, TransactionStatus.UNPARSED)
        )

        val stats = StatsCalculator.compute(list, year = 2026, monthZeroBased = 10)
        assertEquals(10_000_000L, stats.totalIncome)
        assertEquals(150_000L, stats.totalExpense)
        assertEquals(100_000L, stats.internalTransferTotal)
        assertEquals(1, stats.expenseByCategory.size)
        assertEquals("Ăn uống", stats.expenseByCategory.first().category)
    }
}
