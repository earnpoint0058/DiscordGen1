package com.example.proxystore

object PaymentParser {
    data class ParsedPayment(val platform: String, val trxId: String, val amount: Double)

    fun parse(text: String): ParsedPayment? {
        if (text.isBlank()) return null
        val low = text.lowercase()
        val platform = when {
            low.contains("nagad") -> "NAGAD"
            low.contains("bkash") -> "BKASH"
            low.contains("rocket") -> "ROCKET"
            else -> "SMS"
        }
        val trxRegex = Regex("(?:trx\\s*id|txnid|transaction\\s*id)[:\\s]*([A-Za-z0-9]{6,20})", RegexOption.IGNORE_CASE)
        val fallbackTrx = Regex("\\b([A-Z0-9]{8,14})\\b")
        val trxId = (trxRegex.find(text)?.groupValues?.get(1) ?: fallbackTrx.find(text)?.groupValues?.get(1))?.trim()?.uppercase().orEmpty()
        val amtRegex1 = Regex("(?:tk|bdt|amount)[:\\s]*([0-9]+(?:\\.[0-9]{1,2})?)", RegexOption.IGNORE_CASE)
        val amtRegex2 = Regex("([0-9]+(?:\\.[0-9]{1,2})?)\\s*(?:tk|bdt)", RegexOption.IGNORE_CASE)
        val amount = (amtRegex1.find(text)?.groupValues?.get(1) ?: amtRegex2.find(text)?.groupValues?.get(1))?.toDoubleOrNull() ?: 0.0
        if (trxId.isBlank() || amount <= 0.0) return null
        return ParsedPayment(platform, trxId, amount)
    }
}
