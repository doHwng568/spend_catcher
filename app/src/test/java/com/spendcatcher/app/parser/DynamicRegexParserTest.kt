package com.spendcatcher.app.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class DynamicRegexParserTest {

    private fun loadBundledRules(): BankRulesConfig {
        val candidates = listOf(
            File("src/main/assets/bank_rules.json"),
            File("app/src/main/assets/bank_rules.json")
        )
        val file = candidates.first { it.exists() }
        return BankRulesConfig.fromJson(file.readText())
    }

    @Test
    fun bundled_json_parses_all_three_real_samples() {
        val config = loadBundledRules()
        val registry = BankParserRegistry(fallbackParsers = emptyList()).apply {
            updateRules(config.banks)
        }

        val tpbExpense = registry.parse(
            RawNotificationInput(
                packageName = "com.tpb.mb.gprsandroid",
                title = "",
                text = "(TPBank): 30/11/26;16:19\nPS:-10.000VND\nSD: 28.110VND\nND: DO THE HUNG chuyen tien",
                bigText = "",
                postTime = 1_796_030_372_000L
            )
        ) as ParseResult.Parsed
        assertEquals("TPBank", tpbExpense.transaction.source)
        assertEquals(TransactionType.EXPENSE, tpbExpense.transaction.type)
        assertEquals(10_000L, tpbExpense.transaction.amount)
        assertEquals(28_110L, tpbExpense.transaction.balanceAfter)

        val tpbIgnored = registry.parse(
            RawNotificationInput(
                packageName = "com.tpb.mb.gprsandroid",
                title = "Giao dịch thành công!",
                text = "Quý khách vừa thực hiện Chuyển tiền thành công!",
                bigText = "",
                postTime = 1_796_030_373_000L
            )
        )
        assertTrue(tpbIgnored is ParseResult.Ignored)

        val tcbIncome = registry.parse(
            RawNotificationInput(
                packageName = "vn.com.techcombank.bb.app",
                title = "+ VND 10,000",
                text = "Account: 8626262686868\nBalance: VND 10,054\nDO THE HUNG chuyen tien",
                bigText = "",
                postTime = 1_796_030_377_000L
            )
        ) as ParseResult.Parsed
        assertEquals("Techcombank", tcbIncome.transaction.source)
        assertEquals(TransactionType.INCOME, tcbIncome.transaction.type)
        assertEquals(10_000L, tcbIncome.transaction.amount)
        assertEquals(10_054L, tcbIncome.transaction.balanceAfter)

        val momoIncome = registry.parse(
            RawNotificationInput(
                packageName = "com.mservice.momotransfer",
                title = "Nhận tiền chuyển khoản vào Túi Thần Tài",
                text = "Bạn đã nhận 7.000đ vào Túi Thần Tài bằng phương thức chuyển khoản từ ngân hàng.",
                bigText = "",
                postTime = 1_796_032_062_000L
            )
        ) as ParseResult.Parsed
        assertEquals("MoMo", momoIncome.transaction.source)
        assertEquals(TransactionType.INCOME, momoIncome.transaction.type)
        assertEquals(7_000L, momoIncome.transaction.amount)
    }

    @Test
    fun new_bank_added_via_json_works_without_code_change() {
        val remoteJson = """
            {
              "version": 2,
              "banks": [
                {
                  "id": "vcb",
                  "sourceName": "Vietcombank",
                  "appLabel": "VCB Digibank",
                  "packages": ["com.VCB"],
                  "signedAmountPattern": "([+-])([\\d.,]+)\\s*VND",
                  "balancePattern": "SD\\s*([\\d.,]+)\\s*VND",
                  "descPattern": "ND:\\s*(.+)"
                }
              ]
            }
        """.trimIndent()

        val config = BankRulesConfig.fromJson(remoteJson)
        val registry = BankParserRegistry(fallbackParsers = emptyList()).apply {
            updateRules(config.banks)
        }

        val parsed = registry.parse(
            RawNotificationInput(
                packageName = "com.VCB",
                title = "Biến động số dư",
                text = "TK 0011xxxx -50,000 VND luc 12:00. SD 1,200,000 VND. ND: Cafe sang",
                bigText = "",
                postTime = 1_796_032_100_000L
            )
        ) as ParseResult.Parsed

        assertEquals("Vietcombank", parsed.transaction.source)
        assertEquals(TransactionType.EXPENSE, parsed.transaction.type)
        assertEquals(50_000L, parsed.transaction.amount)
        assertEquals(1_200_000L, parsed.transaction.balanceAfter)
        assertEquals("Cafe sang", parsed.transaction.description)
    }
}
