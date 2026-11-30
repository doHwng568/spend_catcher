package com.spendcatcher.app.parser

/**
 * Parser tổng quát chạy theo rule JSON (tải từ xa hoặc từ assets),
 * cho phép thêm ngân hàng mới mà không cần sửa code hay cài lại app.
 */
class DynamicRegexParser(private val rule: BankRule) : BankParser {
    override val sourceName: String = rule.sourceName
    override val supportedPackages: Set<String> = rule.packages

    private val signedRegex = rule.signedAmountPattern.takeIf { it.isNotBlank() }
        ?.let { Regex(it, RegexOption.IGNORE_CASE) }
    private val unsignedRegex = rule.unsignedAmountPattern.takeIf { it.isNotBlank() }
        ?.let { Regex(it, RegexOption.IGNORE_CASE) }
    private val balanceRegex = rule.balancePattern.takeIf { it.isNotBlank() }
        ?.let { Regex(it, RegexOption.IGNORE_CASE) }
    private val descRegex = rule.descPattern.takeIf { it.isNotBlank() }
        ?.let { Regex(it, RegexOption.IGNORE_CASE) }
    private val timeRegex = rule.timePattern.takeIf { it.isNotBlank() }
        ?.let { Regex(it) }

    override fun parse(input: RawNotificationInput): ParseResult {
        val body = input.combinedBody
        val fullText = buildString {
            if (input.title.isNotBlank()) appendLine(input.title)
            if (body.isNotBlank()) append(body)
        }.trim()

        val signedMatch = signedRegex?.find(input.title) ?: signedRegex?.find(body)
        if (signedMatch == null &&
            rule.ignoreIfTitleContains.any { input.title.contains(it, ignoreCase = true) }
        ) {
            return ParseResult.Ignored
        }

        val type: TransactionType
        val amount: Long

        if (signedMatch != null && signedMatch.groupValues.size >= 3) {
            val sign = signedMatch.groupValues[1].trim()
            val rawDigits = signedMatch.groupValues[2]
            amount = ParserUtils.parseVndAmount(rawDigits)
                ?: return ParseResult.Unparsed(sourceName, "Không đọc được số tiền: $rawDigits")
            type = if (sign == "+") TransactionType.INCOME else TransactionType.EXPENSE
        } else if (unsignedRegex != null) {
            val match = unsignedRegex.find(fullText)
                ?: return ParseResult.Unparsed(sourceName, "Không tìm thấy số tiền trong thông báo")
            val rawToken = match.groupValues[1].trim()
            val hasPlus = rawToken.startsWith("+")
            val hasMinus = rawToken.startsWith("-")
            val lower = fullText.lowercase()
            val isIncome = rule.incomeKeywords.any { lower.contains(it.lowercase()) }
            val isExpense = rule.expenseKeywords.any { lower.contains(it.lowercase()) }

            type = when {
                hasPlus -> TransactionType.INCOME
                hasMinus -> TransactionType.EXPENSE
                isIncome && !isExpense -> TransactionType.INCOME
                isExpense && !isIncome -> TransactionType.EXPENSE
                input.title.lowercase().let { t -> rule.incomeKeywords.any { t.contains(it.lowercase()) } } -> TransactionType.INCOME
                input.title.lowercase().let { t -> rule.expenseKeywords.any { t.contains(it.lowercase()) } } -> TransactionType.EXPENSE
                else -> return ParseResult.Unparsed(sourceName, "Không xác định được giao dịch Thu hay Chi")
            }

            amount = ParserUtils.parseVndAmount(rawToken.removePrefix("+").removePrefix("-"))
                ?: return ParseResult.Unparsed(sourceName, "Không đọc được số tiền: $rawToken")
        } else {
            return ParseResult.Unparsed(sourceName, "Không khớp mẫu số tiền của $sourceName")
        }

        val balanceAfter = balanceRegex?.find(fullText)?.groupValues?.getOrNull(1)?.let {
            ParserUtils.parseVndAmount(it)
        }

        val description = when {
            descRegex != null -> descRegex.find(fullText)?.groupValues?.getOrNull(1)?.trim().orEmpty()
            rule.ignoreDescLinePrefixes.isNotEmpty() -> {
                body.lines()
                    .map { it.trim() }
                    .filter { line ->
                        line.isNotEmpty() && rule.ignoreDescLinePrefixes.none { prefix ->
                            line.startsWith(prefix, ignoreCase = true)
                        }
                    }
                    .joinToString(" ")
            }
            else -> body.ifBlank { input.title }
        }.ifEmpty { "Giao dịch $sourceName" }

        val txTime = if (timeRegex != null && rule.timeFormat.isNotBlank()) {
            timeRegex.find(fullText)?.groupValues?.getOrNull(1)?.let {
                ParserUtils.parseDateTimeOrFallback(it, rule.timeFormat, input.postTime)
            } ?: input.postTime
        } else {
            input.postTime
        }

        return ParseResult.Parsed(
            ParsedTransaction(
                source = sourceName,
                type = type,
                amount = amount,
                balanceAfter = balanceAfter,
                description = description,
                rawContent = ParserUtils.maskAccountNumbers(fullText),
                transactionTime = txTime
            )
        )
    }
}
