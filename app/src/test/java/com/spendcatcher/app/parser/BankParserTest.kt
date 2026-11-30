package com.spendcatcher.app.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BankParserTest {

    private val registry = BankParserRegistry()

    @Test
    fun tpbank_expense_sample_parses_correctly() {
        val input = RawNotificationInput(
            packageName = "com.tpb.mb.gprsandroid",
            title = "",
            text = """
                (TPBank): 30/11/26;16:19
                TK: xxxx4147534
                PS:-10.000VND
                SD: 28.110VND
                SD KHA DUNG: 28.110VND
                ND: DO THE HUNG chuyen tien
                SO GD: 066V009263343150
            """.trimIndent(),
            bigText = "",
            postTime = 1_796_030_372_000L
        )

        val result = registry.parse(input) as ParseResult.Parsed
        assertEquals("TPBank", result.transaction.source)
        assertEquals(TransactionType.EXPENSE, result.transaction.type)
        assertEquals(10_000L, result.transaction.amount)
        assertEquals(28_110L, result.transaction.balanceAfter)
        assertEquals("DO THE HUNG chuyen tien", result.transaction.description)
    }

    @Test
    fun tpbank_duplicate_confirmation_is_ignored() {
        val input = RawNotificationInput(
            packageName = "com.tpb.mb.gprsandroid",
            title = "Giao dịch thành công!",
            text = "Quý khách vừa thực hiện Chuyển tiền thành công! Vui lòng xem chi tiết giao dịch.",
            bigText = "",
            postTime = 1_796_030_373_000L
        )

        val result = registry.parse(input)
        assertTrue(result is ParseResult.Ignored)
    }

    @Test
    fun tpbank_income_sample_parses_correctly() {
        val input = RawNotificationInput(
            packageName = "com.tpb.mb.gprsandroid",
            title = "",
            text = """
                (TPBank): 30/11/26;16:20
                TK: xxxx4147534
                PS:+2.000VND
                SD: 30.110VND
                SD KHA DUNG: 30.110VND
                ND: DO THE HUNG
                SO GD: 066V403263340357
            """.trimIndent(),
            bigText = "",
            postTime = 1_796_030_432_000L
        )

        val result = registry.parse(input) as ParseResult.Parsed
        assertEquals(TransactionType.INCOME, result.transaction.type)
        assertEquals(2_000L, result.transaction.amount)
        assertEquals(30_110L, result.transaction.balanceAfter)
        assertEquals("DO THE HUNG", result.transaction.description)
    }

    @Test
    fun techcombank_income_sample_parses_and_masks_account() {
        val input = RawNotificationInput(
            packageName = "vn.com.techcombank.bb.app",
            title = "+ VND 10,000",
            text = """
                Account: 8626262686868
                Balance: VND 10,054
                DO THE HUNG chuyen tien
            """.trimIndent(),
            bigText = "",
            postTime = 1_796_030_377_000L
        )

        val result = registry.parse(input) as ParseResult.Parsed
        assertEquals("Techcombank", result.transaction.source)
        assertEquals(TransactionType.INCOME, result.transaction.type)
        assertEquals(10_000L, result.transaction.amount)
        assertEquals(10_054L, result.transaction.balanceAfter)
        assertEquals("DO THE HUNG chuyen tien", result.transaction.description)
        assertFalse(result.transaction.rawContent.contains("8626262686868"))
    }

    @Test
    fun momo_income_sample_parses_correctly() {
        val input = RawNotificationInput(
            packageName = "com.mservice.momotransfer",
            title = "Nhận tiền chuyển khoản vào Túi Thần Tài",
            text = "Bạn đã nhận 7.000đ vào Túi Thần Tài bằng phương thức chuyển khoản từ ngân hàng.",
            bigText = "",
            postTime = 1_796_032_062_000L
        )

        val result = registry.parse(input) as ParseResult.Parsed
        assertEquals("MoMo", result.transaction.source)
        assertEquals(TransactionType.INCOME, result.transaction.type)
        assertEquals(7_000L, result.transaction.amount)
    }

    @Test
    fun dedup_hash_is_consistent_within_same_minute() {
        val h1 = ParserUtils.computeDedupHash("TPBank", TransactionType.EXPENSE, 10_000L, 1_796_030_372_000L, "DO THE HUNG chuyen tien")
        val h2 = ParserUtils.computeDedupHash("TPBank", TransactionType.EXPENSE, 10_000L, 1_796_030_375_000L, "  do the hung   chuyen tien ")
        assertEquals(h1, h2)
    }
}
