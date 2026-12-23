package com.danilkinkin.buckwheat.autocapture

import java.math.BigDecimal

/**
 * Pure (no-Android) parser that turns a payment notification's text into a
 * [ParsedPayment], or null when it is not a confident outgoing debit.
 * Debits-only: credits, requests/promos, ambiguous and non-payment
 * notifications return null. All regex are compiled once.
 *
 * Confidence rules (deliberately conservative — a mis-parse silently corrupts
 * the budget):
 *  - amount is the currency figure that is NOT a balance/limit/due figure;
 *  - direction requires a whole-word debit confirmation and no credit word,
 *    with "credit card"/"debit card" treated as non-signals;
 *  - "sent" counts as a debit only as "sent ... to", never "sent you ...";
 *  - request/promo and failed/reversed payments are rejected outright;
 *  - a trailing cashback/reward note is ignored, it does not cancel the debit;
 *  - leftover mixed debit/credit wording is returned with confident = false.
 */
object PaymentNotificationParser {
    private const val MAX_SCAN = 512

    private val AMOUNT = Regex(
        "(?:₹|\\bRs\\.?\\b|\\bINR\\b)\\s*([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE,
    )
    // Some banks omit the currency: "A/C X1234 debited by 500.0".
    private val BARE_AMOUNT = Regex(
        "\\bdebited\\s+(?:by|for|with)\\s+([0-9][0-9,]*(?:\\.[0-9]{1,2})?)",
        RegexOption.IGNORE_CASE,
    )
    private val REF_ID = Regex(
        "\\b(?:UPI\\s*Ref(?:\\s*No)?|Ref(?:erence)?(?:\\s*(?:No|ID))?|RRN|UTR|Txn(?:\\s*ID)?|UPI)[.:\\s]*" +
                "([A-Za-z0-9]*[0-9][A-Za-z0-9]{3,})",
        RegexOption.IGNORE_CASE,
    )
    private val MERCHANT = Regex(
        "\\b(?:to|at|towards)\\s+([A-Za-z0-9][\\w .&'-]{1,40})", RegexOption.IGNORE_CASE,
    )
    private val MERCHANT_FROM = Regex(
        "\\bfrom\\s+([A-Za-z0-9][\\w .&'-]{1,40})", RegexOption.IGNORE_CASE,
    )
    private val MERCHANT_TAIL = Regex(
        "(?:\\.\\s|\\s+(?:on|dated|via|using|from|ref|refno|upi|through|avl|bal|is|was|has|successful|successfully)\\b).*$",
        RegexOption.IGNORE_CASE,
    )
    private val NOT_A_MERCHANT = Regex(
        "^(?:a|ac|acct|account|your|you|card|rs|inr|hdfc bank|kotak bank)\\b.*", RegexOption.IGNORE_CASE,
    )
    // "Acct XX1 debited for Rs 500; SWIGGY credited": the credit is the payee's.
    private val PAYEE_CREDITED = Regex(
        "\\bdebited\\b[^\\n]*?[;,&]\\s*(?:and\\s+)?([\\w .@'-]{2,40}?)\\s+(?:is\\s+|has\\s+been\\s+)?credited\\b",
        RegexOption.IGNORE_CASE,
    )
    // A reward mentioned after the payment: "... You won Rs.10 cashback!"
    private val REWARD_NOTE = Regex(
        "(?:\\n|[,;!]\\s*|\\.\\s|\\b(?:and|with|plus)\\b)" +
                "(?:(?!\\b(?:debited|debit|spent|paid|sent|withdrawn|deducted|purchased)\\b)[^\\n])*?" +
                "\\b(?:cashback|rewards?|scratch card)\\b(?:[^\\n.!;]|\\.(?=\\d))*",
        RegexOption.IGNORE_CASE,
    )
    private val FAILED = Regex(
        "\\b(failed|declined|unsuccessful|reversed|reversal|refund|refunded|cancelled|pending|processing)\\b|\\bcredited\\s+back\\b",
        RegexOption.IGNORE_CASE,
    )
    private val VPA = Regex("([\\w.-]+@[\\w.-]+)")

    private val DEBIT = Regex("\\b(debited|debit|spent|paid|withdrawn|deducted|purchased)\\b")
    private val CREDIT = Regex("\\b(credited|credit|received|refund|refunded|cashback|added)\\b")
    private val SENT = Regex("\\bsent\\b")
    private val SENT_YOU = Regex("\\bsent\\s+you\\b")
    private val TO = Regex("\\bto\\b")
    // Not-a-debit markers: collect requests, reminders, promos/offers.
    private val NON_DEBIT = Regex(
        "\\b(request|requested|requesting|reminder|offer|discount|will\\s+be\\s+debited)\\b" +
                "|%\\s*off|\\bnow\\s+at\\b|\\b(?:buy|shop|order)\\s+now\\b",
        RegexOption.IGNORE_CASE,
    )
    private val BALANCE_HINTS = listOf("bal", "avl", "avbl", "avlbl", "available", "limit", "due", "outstanding")

    fun parse(
        packageName: String,
        title: String?,
        text: String?,
        bigText: String?,
        postTime: Long,
    ): ParsedPayment? {
        var haystack = listOfNotNull(title, text, bigText)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
            .trim()
        if (haystack.length > MAX_SCAN) haystack = haystack.substring(0, MAX_SCAN)
        var lc = haystack.lowercase()

        // Reject requests, promos and payments that did not go through.
        if (NON_DEBIT.containsMatchIn(lc) || FAILED.containsMatchIn(lc)) return null

        haystack = REWARD_NOTE.replace(haystack, "")
        val payee = PAYEE_CREDITED.find(haystack)?.groupValues?.get(1)?.trim()
        lc = haystack.lowercase()
        if (payee != null) lc = lc.replace(Regex("\\bcredited\\b"), "")

        // Direction: ignore "credit card"/"debit card" as signals.
        val lcCards = lc.replace("credit card", "").replace("debit card", "")
        val hasCredit = CREDIT.containsMatchIn(lcCards)
        val sentDebit = SENT.containsMatchIn(lcCards) &&
                !SENT_YOU.containsMatchIn(lcCards) &&
                TO.containsMatchIn(lcCards)
        val hasDebit = DEBIT.containsMatchIn(lcCards) || sentDebit
        if (!hasDebit) return null

        // Amount: first currency figure that is not a balance/limit/due figure.
        val amountMatch = AMOUNT.findAll(haystack).firstOrNull { m ->
            val pre = haystack.substring(maxOf(0, m.range.first - 16), m.range.first).lowercase()
            BALANCE_HINTS.none { pre.contains(it) }
        } ?: BARE_AMOUNT.find(haystack) ?: return null
        val amount = try {
            BigDecimal(amountMatch.groupValues[1].replace(",", ""))
        } catch (e: NumberFormatException) {
            return null
        }
        if (amount.signum() <= 0) return null

        val refId = REF_ID.find(haystack)?.groupValues?.get(1)?.uppercase()
        val merchant = payee?.substringBefore('@')?.let(::cleanMerchant)
            ?: firstMerchant(MERCHANT, haystack)
            ?: firstMerchant(MERCHANT_FROM, haystack)
            ?: VPA.find(haystack)?.groupValues?.get(1)

        return ParsedPayment(
            amount, PaymentDirection.DEBIT, merchant, refId, postTime, packageName, confident = !hasCredit,
        )
    }

    private fun firstMerchant(pattern: Regex, text: String): String? =
        pattern.findAll(text).firstNotNullOfOrNull { cleanMerchant(it.groupValues[1]) }

    private fun cleanMerchant(raw: String): String? = raw
        .replace(MERCHANT_TAIL, "")
        .replace(Regex("\\s+"), " ")
        .trim(' ', '.', '-')
        .takeIf { it.isNotEmpty() && !NOT_A_MERCHANT.matches(it) }
}
