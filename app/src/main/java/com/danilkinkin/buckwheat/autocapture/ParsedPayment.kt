package com.danilkinkin.buckwheat.autocapture

import java.math.BigDecimal

enum class PaymentDirection { DEBIT, CREDIT }

/** Result of parsing a payment notification. Pure data, no Android dependencies. */
data class ParsedPayment(
    val amount: BigDecimal,
    val direction: PaymentDirection,
    val merchant: String?,
    val refId: String?,
    val postTime: Long,
    /** Package of the app that reported it; used to spot the same payment across apps. */
    val source: String = "",
    /** False when debit and credit wording are mixed: ask the user instead of logging. */
    val confident: Boolean = true,
)
