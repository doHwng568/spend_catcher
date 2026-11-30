package com.spendcatcher.app.parser

/**
 * Parser cho Techcombank Mobile (vn.com.techcombank.bb.app) và F@st Mobile (com.techcombank.fastmobile).
 *
 * Mẫu thật:
 * Title: + VND 10,000
 * Text:
 * Account: 8626262686868
 * Balance: VND 10,054
 * DO THE HUNG chuyen tien
 */
class TechcombankParser : BankParser {
    override val sourceName: String = "Techcombank"
    override val supportedPackages: Set<String> = setOf(
        "vn.com.techcombank.bb.app",
        "com.techcombank.fastmobile"
    )

    private val titleAmountRegex = Regex("""([+-])\s*(?:VND\s*)?([\d.,]+)(?:\s*VND)?""", RegexOption.IGNORE_CASE)
    private val balanceRegex = Regex("""Balance:\s*(?:VND\s*)?([\d.,]+)""", RegexOption.IGNORE_CASE)

    override fun parse(input: RawNotificationInput): ParseResult {
        val body = input.combinedBody
        val titleMatch = titleAmountRegex.find(input.title)
            ?: titleAmountRegex.find(body)
            ?: return ParseResult.Unparsed(sourceName, "Không tìm thấy số tiền (+/- VND)")

        val sign = titleMatch.groupValues[1]
        val amount = ParserUtils.parseVndAmount(titleMatch.groupValues[2])
            ?: return ParseResult.Unparsed(sourceName, "Không đọc được số tiền: ${titleMatch.groupValues[2]}")

        val type = if (sign == "+") TransactionType.INCOME else TransactionType.EXPENSE

        val balanceAfter = balanceRegex.find(body)?.groupValues?.get(1)?.let {
            ParserUtils.parseVndAmount(it)
        }

        // Lấy phần nội dung chuyển khoản, bỏ dòng Account và Balance
        val descriptionLines = body.lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotEmpty() &&
                    !line.startsWith("Account:", ignoreCase = true) &&
                    !line.startsWith("Balance:", ignoreCase = true)
            }
        val description = descriptionLines.joinToString(" ").ifEmpty { "Giao dịch Techcombank" }

        val rawCombined = buildString {
            if (input.title.isNotBlank()) appendLine(input.title)
            if (body.isNotBlank()) append(body)
        }.trim()

        return ParseResult.Parsed(
            ParsedTransaction(
                source = sourceName,
                type = type,
                amount = amount,
                balanceAfter = balanceAfter,
                description = description,
                rawContent = ParserUtils.maskAccountNumbers(rawCombined),
                transactionTime = input.postTime
            )
        )
    }
}
