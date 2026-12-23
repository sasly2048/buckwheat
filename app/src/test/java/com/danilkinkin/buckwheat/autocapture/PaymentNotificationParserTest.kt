package com.danilkinkin.buckwheat.autocapture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

class PaymentNotificationParserTest {
    private fun p(title: String?, text: String?, big: String? = null) =
        PaymentNotificationParser.parse("com.phonepe.app", title, text, big, 1000L)

    // --- original behavior ---
    @Test fun parsesSimpleDebit() {
        val r = p("PhonePe", "You paid Rs.250 to Swiggy")!!
        assertEquals(BigDecimal("250"), r.amount)
        assertEquals(PaymentDirection.DEBIT, r.direction)
        assertEquals("Swiggy", r.merchant)
    }

    @Test fun stripsIndianGrouping() {
        assertEquals(BigDecimal("123456.00"), p("Bank", "Rs.1,23,456.00 debited")!!.amount)
    }

    @Test fun creditIsDropped() {
        assertNull(p("Bank", "Rs.500 credited to your account"))
    }

    @Test fun cashbackNoteDoesNotHideTheDebit() {
        for (text in listOf(
            "Rs.200 debited; Rs.5 cashback credited",
            "Paid ₹200 to Swiggy. You won ₹5.50 cashback!",
            "You paid ₹200 to Swiggy and earned ₹5 cashback",
        )) {
            val r = p("PhonePe", text)!!
            assertEquals(text, BigDecimal("200"), r.amount)
            assertTrue(text, r.confident)
        }
        assertNull(p("Cashback received", "You received ₹20 cashback for paying Swiggy"))
        assertNull(p("Paytm", "₹20 cashback added to your wallet"))
    }

    @Test fun mixedWordingAsksInsteadOfLogging() {
        assertFalse(p("Bank", "Rs.200 debited, amount received by merchant")!!.confident)
    }

    @Test fun failedOrReversedPaymentsAreDropped() {
        assertNull(p("GPay", "Payment of ₹500 to Swiggy failed. If debited, it will be returned"))
        assertNull(p("Bank", "Rs.500 debited on 12-12 has been reversed"))
        assertNull(p("Bank", "Refund: Rs.500 debited earlier credited back"))
    }

    // --- real-world bank SMS shapes ---
    private fun check(text: String, amount: String, merchant: String?, ref: String?) {
        val r = p("VM-BANK-S", text)!!
        assertEquals(text, BigDecimal(amount), r.amount)
        assertEquals(text, merchant, r.merchant)
        assertEquals(text, ref, r.refId)
        assertTrue(text, r.confident)
    }

    @Test fun parsesBankSmsFormats() {
        check("Sent Rs.500.00\nFrom HDFC Bank A/C *1234\nTo SWIGGY\nOn 12/12/26\nRef 123456789012\nNot You?", "500.00", "SWIGGY", "123456789012")
        check("Sent Rs.80.00 from Kotak Bank AC X1234 to chai@ybl on 12-12-26.UPI Ref 123456789012. Not you?", "80.00", "chai", "123456789012")
        check("ICICI Bank Acct XX123 debited for Rs 250.00 on 12-Dec-26; ZOMATO credited. UPI:123456789012.", "250.00", "ZOMATO", "123456789012")
        check("A/C X1234 debited by 99.0 on date 12Dec26 trf to RAJESH STORES Refno 123456789012", "99.0", "RAJESH STORES", "123456789012")
        check("Spent Rs.1250 On HDFC Bank Card 1234 At AMAZON On 2026-12-12", "1250", "AMAZON", null)
    }

    @Test fun amountWithoutCurrencyMarkerRejected() {
        assertNull(p("Bank", "order 250 confirmed"))
    }

    @Test fun capturesRefId() {
        assertEquals("123456789012", p("GPay", "Rs.10 paid", "UPI Ref No 123456789012")!!.refId)
    }

    @Test fun noAmountReturnsNull() {
        assertNull(p("Bank", "Welcome to the app"))
    }

    // --- C2: amount must be the debit figure, not a balance/limit ---
    @Test fun picksDebitAmountNotBalance() {
        assertEquals(BigDecimal("250"), p("Bank", "Avbl Bal Rs.9,999.00. Rs.250 debited for UPI")!!.amount)
    }

    @Test fun picksDebitAmountWhenLimitFirst() {
        assertEquals(BigDecimal("1250"), p("Bank", "Available limit Rs.50,000. Rs.1,250 spent at AMAZON")!!.amount)
    }

    // --- C3: credit-card debits must be logged ---
    @Test fun creditCardDebitIsLogged() {
        val r = p("Bank", "Rs.1,250 spent on your HDFC Credit Card")!!
        assertEquals(BigDecimal("1250"), r.amount)
        assertEquals(PaymentDirection.DEBIT, r.direction)
    }

    // --- C4: direction of "sent" ---
    @Test fun sentYouIsNotDebit() {
        assertNull(p("Bank", "Rajesh sent you Rs.500"))
    }

    @Test fun sentToIsDebit() {
        assertEquals(BigDecimal("500"), p("Bank", "Rs.500 sent to Swiggy")!!.amount)
    }

    // --- C5: requests / promos are not spends ---
    @Test fun collectRequestIsDropped() {
        assertNull(p("PhonePe", "Payment request sent: Rs.500 to Swiggy"))
    }

    @Test fun promoIsDropped() {
        assertNull(p("Shop", "Purchase now at Rs.999 only"))
    }
}
