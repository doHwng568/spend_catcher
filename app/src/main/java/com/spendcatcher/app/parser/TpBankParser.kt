package com.spendcatcher.app.parser

/**
 * Parser cho TPBank Mobile (com.tpb.mb.gprsandroid).
 *
 * Mẫu thật:
 * (TPBank): 30/11/26;16:19
 * TK: xxxx4147534
 * PS:-10.000VND
 * SD: 28.110VND
 * SD KHA DUNG: 28.110VND
 * ND: DO THE HUNG chuyen tien
 * SO GD: 066V009263343150
 */
class TpBankParser : BankParser {
    override val sourceName: String = "TPBank"
    override val supportedPackages: Set<String> = setOf("com.tpb.mb.gprsandroid")

    private val amountRegex = Regex("""PS:\s*([+-])\s*([\d.,]+)\s*VND""", RegexOption.IGNORE_CASE)
    private val balanceRegex = Regex("""SD:\s*([\d.,]+)\s*VND""", RegexOption.IGNORE_CASE)
    private val descRegex = Regex("""ND:\s*(.+)""", RegexOption.IGNORE_CASE)
    private val timeRegex = Regex("""\(TPBank\):\s*(\d{2}/\d{2}/\d{2};\d{2}:\d{2})""")

    override fun parse(input: RawNotificationInput): ParseResult {
        val body = input.combinedBody

        // TPBank gửi thêm thông báo xác nhận chung không có biến động số dư -> bỏ qua
        if (input.title.contains("Giao dịch thành công", ignoreCase = true) &&
            !body.contains("PS:", ignoreCase = true)
        ) {
            return ParseResult.Ignored
        }

        val amountMatch = amountRegex.find(body)
            ?: return ParseResult.Unparsed(sourceName, "Không tìm thấy dòng PS:+/- số tiền")

        val sign = amountMatch.groupValues[1]
        val amount = ParserUtils.parseVndAmount(amountMatch.groupValues[2])
            ?: return ParseResult.Unparsed(sourceName, "Không đọc được số tiền: ${amountMatch.groupValues[2]}")

        val type = if (sign == "+") TransactionType.INCOME else TransactionType.EXPENSE

        val balanceAfter = balanceRegex.find(body)?.groupValues?.get(1)?.let {
            ParserUtils.parseVndAmount(it)
        }

        val description = descRegex.find(body)?.groupValues?.get(1)?.trim().orEmpty()
            .ifEmpty { "Giao dịch TPBank" }

        val txTime = timeRegex.find(body)?.groupValues?.get(1)?.let {
            ParserUtils.parseDateTimeOrFallback(it, "dd/MM/yy;HH:mm", input.postTime)
        } ?: input.postTime

        return ParseResult.Parsed(
            ParsedTransaction(
                source = sourceName,
                type = type,
                amount = amount,
                balanceAfter = balanceAfter,
                description = description,
                rawContent = ParserUtils.maskAccountNumbers(body),
                transactionTime = txTime
            )
        )
    }
}
