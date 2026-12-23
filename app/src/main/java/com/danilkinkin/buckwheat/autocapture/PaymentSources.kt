package com.danilkinkin.buckwheat.autocapture

/** SMS apps: every message shares one package, so [isBankSender] filters by sender. */
val SMS_PACKAGES: Set<String> = setOf(
    "com.google.android.apps.messaging",
    "com.samsung.android.messaging",
)

/**
 * Payment/bank apps offered by default, with display names. Any other installed
 * app can be added from settings.
 */
val KNOWN_PAYMENT_APPS: Map<String, String> = linkedMapOf(
    "com.google.android.apps.messaging" to "Bank SMS (Google Messages)",
    "com.samsung.android.messaging" to "Bank SMS (Samsung Messages)",
    "com.kotak811mobilebankingapp.instantsavingsupiscanandpayrecharge" to "Kotak811",
    "com.msf.kbank.mobile" to "Kotak Mobile Banking",
    "com.hdfcbank.android.now" to "HDFC Bank",
    "com.csam.icici.bank.imobile" to "ICICI iMobile",
    "com.google.android.apps.nbu.paisa.user" to "Google Pay",
    "com.phonepe.app" to "PhonePe",
    "net.one97.paytm" to "Paytm",
    "in.org.npci.upiapp" to "BHIM",
    "com.dreamplug.androidapp" to "CRED",
    "money.super.payments" to "super.money",
)

val DEFAULT_PAYMENT_PACKAGES: Set<String> = KNOWN_PAYMENT_APPS.keys

// Indian bulk-SMS header such as "VM-HDFCBK" or "AX-ICICIT-S". "-P" marks promotions.
private val SMS_HEADER = Regex("^[A-Z]{2}-[A-Z0-9]{3,9}(-[STG])?$", RegexOption.IGNORE_CASE)
private val ACCOUNT_HINT = Regex("\\b(a/?c|acct|account|card|upi)\\b", RegexOption.IGNORE_CASE)

/** True for a bank alert SMS; false for personal chats and marketing. */
fun isBankSender(sender: String?, body: String): Boolean {
    val s = sender?.trim() ?: return false
    val fromBank = SMS_HEADER.matches(s) || s.endsWith(" bank", ignoreCase = true)
    return fromBank && ACCOUNT_HINT.containsMatchIn(body)
}
