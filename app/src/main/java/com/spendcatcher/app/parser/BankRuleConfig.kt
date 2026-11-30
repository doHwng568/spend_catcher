package com.spendcatcher.app.parser

import org.json.JSONArray
import org.json.JSONObject

data class BankRule(
    val id: String,
    val sourceName: String,
    val appLabel: String,
    val packages: Set<String>,
    val ignoreIfTitleContains: List<String> = emptyList(),
    val signedAmountPattern: String = "",
    val unsignedAmountPattern: String = "",
    val balancePattern: String = "",
    val descPattern: String = "",
    val ignoreDescLinePrefixes: List<String> = emptyList(),
    val timePattern: String = "",
    val timeFormat: String = "",
    val incomeKeywords: List<String> = emptyList(),
    val expenseKeywords: List<String> = emptyList()
)

data class BankRulesConfig(
    val version: Int,
    val banks: List<BankRule>
) {
    val allPackages: Set<String>
        get() = banks.flatMap { it.packages }.toSet()

    companion object {
        fun fromJson(jsonText: String): BankRulesConfig {
            val root = JSONObject(jsonText)
            val version = root.optInt("version", 1)
            val arr = root.optJSONArray("banks") ?: JSONArray()
            val banks = mutableListOf<BankRule>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                banks.add(
                    BankRule(
                        id = obj.getString("id"),
                        sourceName = obj.getString("sourceName"),
                        appLabel = obj.optString("appLabel", obj.getString("sourceName")),
                        packages = obj.optJSONArray("packages").toStringList().toSet(),
                        ignoreIfTitleContains = obj.optJSONArray("ignoreIfTitleContains").toStringList(),
                        signedAmountPattern = obj.optString("signedAmountPattern", ""),
                        unsignedAmountPattern = obj.optString("unsignedAmountPattern", ""),
                        balancePattern = obj.optString("balancePattern", ""),
                        descPattern = obj.optString("descPattern", ""),
                        ignoreDescLinePrefixes = obj.optJSONArray("ignoreDescLinePrefixes").toStringList(),
                        timePattern = obj.optString("timePattern", ""),
                        timeFormat = obj.optString("timeFormat", ""),
                        incomeKeywords = obj.optJSONArray("incomeKeywords").toStringList(),
                        expenseKeywords = obj.optJSONArray("expenseKeywords").toStringList()
                    )
                )
            }
            return BankRulesConfig(version = version, banks = banks)
        }

        private fun JSONArray?.toStringList(): List<String> {
            if (this == null) return emptyList()
            val list = mutableListOf<String>()
            for (i in 0 until length()) {
                val value = optString(i, "").trim()
                if (value.isNotEmpty()) list.add(value)
            }
            return list
        }
    }
}
