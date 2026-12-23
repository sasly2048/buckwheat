package com.danilkinkin.buckwheat.autocapture

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentSourcesTest {
    @Test
    fun containsSeededPaymentApps() {
        assertTrue(
            DEFAULT_PAYMENT_PACKAGES.containsAll(
                listOf(
                    "com.msf.kbank.mobile",                   // Kotak811
                    "com.google.android.apps.nbu.paisa.user", // GPay
                    "com.phonepe.app",                        // PhonePe
                    "net.one97.paytm",                        // Paytm
                    "in.org.npci.upiapp",                     // BHIM
                    "com.dreamplug.androidapp",               // CRED
                    "money.super.payments"                    // super.money
                )
            )
        )
    }

    @Test
    fun onlyBankSmsAreRead() {
        val body = "Rs.500 debited from a/c XX12"
        for (s in listOf("VM-HDFCBK", "AX-ICICIT-S", "JD-KOTAKB-T", "HDFC Bank")) assertTrue(s, isBankSender(s, body))
        for (s in listOf("Rahul", "+91 98765 43210", "VM-HDFCBK-P", null)) assertFalse("$s", isBankSender(s, body))
        assertFalse(isBankSender("VM-SWIGGY", "You paid Rs.500 for your order"))
    }
}
