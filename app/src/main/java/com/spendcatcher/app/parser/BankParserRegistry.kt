package com.spendcatcher.app.parser

class BankParserRegistry(
    private val parsers: List<BankParser> = listOf(
        TpBankParser(),
        TechcombankParser(),
        MoMoParser()
    )
) {
    fun findParser(packageName: String): BankParser? {
        return parsers.firstOrNull { packageName in it.supportedPackages }
    }

    fun parse(input: RawNotificationInput): ParseResult? {
        val parser = findParser(input.packageName) ?: return null
        return parser.parse(input)
    }
}
