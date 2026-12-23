package com.clearsms.app

import com.clearsms.app.data.crypto.BackupCryptoManager
import com.clearsms.app.domain.intelligence.DateTimeParser
import com.clearsms.app.domain.intelligence.OtpDetector
import com.clearsms.app.domain.intelligence.ReminderExtractor
import com.clearsms.app.domain.intelligence.RuleBasedClassificationEngine
import com.clearsms.app.domain.intelligence.SenderIdentifier
import com.clearsms.app.domain.intelligence.SpamDetector
import com.clearsms.app.domain.intelligence.TransactionParser
import com.clearsms.app.domain.intelligence.TravelBookingParser
import com.clearsms.app.domain.model.BookingType
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceEngineTest {

    private val engine = RuleBasedClassificationEngine()

    @Test
    fun senderIdentifier_parsesIndianDltHeaders() {
        val hdfc = SenderIdentifier.identify("AD-HDFCBK")
        assertEquals("HDFC Bank", hdfc.displayName)
        assertTrue(hdfc.isCommercial)
        assertFalse(hdfc.isPhoneNumber)

        val phone = SenderIdentifier.identify("+91 98765 43210")
        assertEquals("9876543210", phone.normalizedKey)
        assertTrue(phone.isPhoneNumber)

        val missing = SenderIdentifier.identify("")
        assertEquals("Unknown", missing.rawAddress)
    }

    @Test
    fun otpDetector_extractsValidOtpAndAvoidsFalsePositives() {
        val sbi = OtpDetector.extract("482910 is your OTP for SBI login. Do NOT share with anyone.")
        assertNotNull(sbi)
        assertEquals("482910", sbi?.code)
        assertTrue((sbi?.confidence ?: 0f) >= 0.95f)

        val hindi = OtpDetector.extract("आपका लेनदेन OTP 739201 है। इसे साझा न करें।")
        assertEquals("739201", hindi?.code)

        // Must NOT flag plain debit or PNR messages as OTP
        assertNull(OtpDetector.extract("Rs. 1,450.00 debited from A/c **4821 on 23-Dec-2026."))
        assertNull(OtpDetector.extract("PNR 8421930574 Train 12302 confirmed."))
    }

    @Test
    fun transactionParser_extractsDebitCreditRefundAndBillDue() {
        val debit = TransactionParser.parse(
            "Rs. 1,450.50 debited from A/c **4821 at SWIGGY via UPI."
        )
        assertNotNull(debit)
        assertEquals(TransactionType.DEBIT, debit?.type)
        assertEquals(1450.50, debit?.amount ?: 0.0, 0.001)
        assertEquals("4821", debit?.accountLast4)

        val credit = TransactionParser.parse("INR 55,000 credited to A/c 1122 towards Salary.")
        assertEquals(TransactionType.CREDIT, credit?.type)
        assertEquals(55000.0, credit?.amount ?: 0.0, 0.001)

        val bill = TransactionParser.parse("HDFC Card **9012 total due Rs. 14,820.00 due date 05-Jan-2027.")
        assertEquals(TransactionType.BILL_DUE, bill?.type)

        val refund = TransactionParser.parse("Refund of ₹499.00 processed to your card ending 3344.")
        assertEquals(TransactionType.REFUND, refund?.type)
    }

    @Test
    fun travelParser_extractsIndianRailwaysFlightBusAndDelivery() {
        val train = TravelBookingParser.parse(
            "PNR 8421930574 Train 12302 NDLS to HWH confirmed. DOJ 28-Dec-2026.",
            "IRCTC"
        )
        assertEquals(BookingType.TRAIN, train?.type)
        assertEquals("8421930574", train?.referenceNumber)
        assertNotNull(train?.officialUrl)

        val flight = TravelBookingParser.parse(
            "IndiGo Flight 6E-214 BLR to DEL booking ref AB12CD confirmed for 02-Jan-2027 07:30 AM.",
            "IndiGo"
        )
        assertEquals(BookingType.FLIGHT, flight?.type)
        assertEquals("AB12CD", flight?.referenceNumber)

        val delivery = TravelBookingParser.parse(
            "Out for delivery: Amazon order ID 404-7788990 arriving today.",
            "Amazon"
        )
        assertEquals(BookingType.DELIVERY, delivery?.type)
    }

    @Test
    fun spamDetector_flagsPhishingAndBlockedSenders() {
        val scam = SpamDetector.evaluate(
            "Congratulations! You won Rs. 50,000 lottery prize! Claim at http://bit.ly/scam",
            isBlockedSender = false
        )
        assertTrue(scam.isSpam)

        val promo = SpamDetector.evaluate(
            "Mega Sale! Flat 50% OFF. Use code SAVE50. T&C apply.",
            isBlockedSender = false
        )
        assertFalse(promo.isSpam)
        assertTrue(promo.isPromo)

        val blocked = SpamDetector.evaluate("Hello", isBlockedSender = true)
        assertTrue(blocked.isSpam)
    }

    @Test
    fun dateTimeAndReminderExtractor_handlesValidAndInvalidDates() {
        assertNotNull(DateTimeParser.extractTimestamp("Due on 30-Dec-2026"))
        assertNull(DateTimeParser.extractTimestamp("Invalid date 31-Feb-2026"))

        val rem = ReminderExtractor.extract(
            "Your electricity bill of Rs. 2,180.00 is due on 30-Dec-2026.",
            "BESCOM",
            System.currentTimeMillis()
        )
        assertNotNull(rem)
        assertEquals("Bill Payment", rem?.category)
        assertTrue(rem?.dedupKey?.contains("bescom") == true)
    }

    @Test
    fun classificationEngine_respectsUserOverrideAndFallsBackToOther() {
        val overridden = engine.classify(
            address = "AD-HDFCBK",
            body = "Rs. 500 debited from A/c **1234",
            userOverride = SmsCategory.IMPORTANT
        )
        assertEquals(SmsCategory.IMPORTANT, overridden.category)
        assertEquals(1.0f, overridden.confidence, 0.001f)

        val uncertain = engine.classify("XX-UNKNOWN", "System update complete.")
        assertEquals(SmsCategory.OTHER, uncertain.category)
    }

    @Test
    fun backupCryptoManager_encryptsAndDecryptsAndDetectsTampering() {
        val secret = "ClearSMS-Passphrase-2026"
        val data = "{\"messages\":[{\"body\":\"Test SMS नमस्ते\"}]}".toByteArray(Charsets.UTF_8)

        val encrypted = BackupCryptoManager.encrypt(data, secret)
        val decrypted = BackupCryptoManager.decrypt(encrypted, secret)
        assertEquals(data.toString(Charsets.UTF_8), decrypted.toString(Charsets.UTF_8))

        val wrongPassFailed = runCatching {
            BackupCryptoManager.decrypt(encrypted, "WrongPassphrase")
        }.isFailure
        assertTrue(wrongPassFailed)

        val tampered = encrypted.copy(sha256Checksum = "000000")
        val tamperFailed = runCatching {
            BackupCryptoManager.decrypt(tampered, secret)
        }.isFailure
        assertTrue(tamperFailed)
    }
}
