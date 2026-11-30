package com.spendcatcher.app.parser

/**
 * Parser cho ví MoMo (com.mservice.momotransfer).
 *
 * Mẫu thật:
 * Title: Nhận tiền chuyển khoản vào Túi Thần Tài
 * Text: Bạn đã nhận 7.000đ vào Túi Thần Tài bằng phương thức chuyển khoản từ ngân hàng.
 */
class MoMoParser : BankParser {
    override val sourceName: String = "MoMo"
    override val supportedPackages: Set<String> = setOf("com.mservice.momotransfer")

    private val amountRegex = Regex("""([+-]?\s*[\d.,]+)\s*(?:đ|vnđ|vnd)(?![\p{L}\d])""", RegexOption.IGNORE_CASE)
    private val balanceRegex = Regex("""Số dư(?:\s*ví)?:\s*([\d.,]+)\s*(?:đ|vnđ|vnd)?(?![\p{L}\d])""", RegexOption.IGNORE_CASE)

    private val incomeKeywords = listOf(
        "nhận tiền", "bạn đã nhận", "nhận được", "nạp tiền", "hoàn tiền", "cộng tiền"
    )
    private val expenseKeywords = listOf(
        "thanh toán", "chuyển tiền", "bạn đã chuyển", "bạn đã thanh toán", "trừ tiền", "rút tiền", "đã trả"
    )

    override fun parse(input: RawNotificationInput): ParseResult {
        val fullText = "${input.title}\n${input.combinedBody}".trim()
        val lower = fullText.lowercase()

        val isIncome = incomeKeywords.any { lower.contains(it) }
        val isExpense = expenseKeywords.any { lower.contains(it) }

        val amountMatch = amountRegex.find(fullText)
            ?: return ParseResult.Unparsed(sourceName, "Không tìm thấy số tiền (đ/VND)")

        val rawAmountToken = amountMatch.groupValues[1].trim()
        val hasPlus = rawAmountToken.startsWith("+")
        val hasMinus = rawAmountToken.startsWith("-")

        val type = when {
            hasPlus -> TransactionType.INCOME
            hasMinus -> TransactionType.EXPENSE
            isIncome && !isExpense -> TransactionType.INCOME
            isExpense && !isIncome -> TransactionType.EXPENSE
            // Trường hợp cùng xuất hiện từ khóa (vd: "Nhận tiền chuyển khoản...") -> ưu tiên tiêu đề
            input.title.lowercase().let { t -> incomeKeywords.any { t.contains(it) } } -> TransactionType.INCOME
            input.title.lowercase().let { t -> expenseKeywords.any { t.contains(it) } } -> TransactionType.EXPENSE
            else -> return ParseResult.Unparsed(sourceName, "Không xác định được giao dịch Thu hay Chi")
        }

        val amount = ParserUtils.parseVndAmount(rawAmountToken.removePrefix("+").removePrefix("-"))
            ?: return ParseResult.Unparsed(sourceName, "Không đọc được số tiền: $rawAmountToken")

        val balanceAfter = balanceRegex.find(fullText)?.groupValues?.get(1)?.let {
            ParserUtils.parseVndAmount(it)
        }

        val description = input.combinedBody.ifBlank { input.title }

        return ParseResult.Parsed(
            ParsedTransaction(
                source = sourceName,
                type = type,
                amount = amount,
                balanceAfter = balanceAfter,
                description = description,
                rawContent = ParserUtils.maskAccountNumbers(fullText),
                transactionTime = input.postTime
            )
        )
    }
}
