package com.spendcatcher.app.parser

import com.spendcatcher.app.data.db.TransactionEntity
import com.spendcatcher.app.data.db.TransactionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CategorySuggesterTest {

    private fun sampleTx(desc: String, category: String) = TransactionEntity(
        dedupHash = desc.hashCode().toString(),
        source = "TPBank",
        packageName = "com.tpb.mb.gprsandroid",
        type = TransactionType.EXPENSE,
        amount = 50_000L,
        balanceAfter = null,
        description = desc,
        rawContent = desc,
        category = category,
        status = TransactionStatus.CATEGORIZED,
        transactionTime = 1_700_000_000_000L
    )

    @Test
    fun suggests_exact_normalized_match() {
        val history = listOf(
            sampleTx("HIGHLANDS COFFEE QR", "Ăn uống"),
            sampleTx("GRAB BIKE", "Đi lại")
        )
        assertEquals("Ăn uống", CategorySuggester.suggest("  highlands   coffee qr ", history))
    }

    @Test
    fun suggests_by_shared_keywords() {
        val history = listOf(
            sampleTx("DO THE HUNG chuyen tien nha", "Hóa đơn")
        )
        assertEquals("Hóa đơn", CategorySuggester.suggest("DO THE HUNG chuyen tien", history))
    }

    @Test
    fun returns_null_when_no_match() {
        val history = listOf(sampleTx("GRAB BIKE", "Đi lại"))
        assertNull(CategorySuggester.suggest("SIÊU THỊ WINMART", history))
    }
}
