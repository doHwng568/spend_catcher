package com.spendcatcher.app.parser

class BankParserRegistry(
    private val fallbackParsers: List<BankParser> = listOf(
        TpBankParser(),
        TechcombankParser(),
        MoMoParser()
    )
) {
    @Volatile
    private var dynamicParsers: List<BankParser> = emptyList()

    fun updateRules(rules: List<BankRule>) {
        dynamicParsers = rules.map { DynamicRegexParser(it) }
    }

    fun findParser(packageName: String): BankParser? {
        return dynamicParsers.firstOrNull { packageName in it.supportedPackages }
            ?: fallbackParsers.firstOrNull { packageName in it.supportedPackages }
    }

    fun parse(input: RawNotificationInput): ParseResult? {
        val parser = findParser(input.packageName) ?: return null
        return parser.parse(input)
    }
}
