package com.spendcatcher.app.parser

enum class TransactionType(val displayVi: String) {
    INCOME("Thu"),
    EXPENSE("Chi")
}

data class RawNotificationInput(
    val packageName: String,
    val title: String,
    val text: String,
    val bigText: String,
    val postTime: Long
) {
    val combinedBody: String
        get() = bigText.ifBlank { text }.trim()
}

data class ParsedTransaction(
    val source: String,
    val type: TransactionType,
    val amount: Long,
    val balanceAfter: Long?,
    val description: String,
    val rawContent: String,
    val transactionTime: Long
)

sealed interface ParseResult {
    data class Parsed(val transaction: ParsedTransaction) : ParseResult
    data object Ignored : ParseResult
    data class Unparsed(val source: String, val reason: String) : ParseResult
}

interface BankParser {
    val sourceName: String
    val supportedPackages: Set<String>
    fun parse(input: RawNotificationInput): ParseResult
}
