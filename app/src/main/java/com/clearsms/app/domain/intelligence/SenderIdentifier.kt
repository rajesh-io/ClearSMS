package com.clearsms.app.domain.intelligence

import com.clearsms.app.domain.model.SenderInfo

/**
 * Parses Indian DLT alphanumeric headers (e.g., AD-HDFCBK, VM-IRCTC, JK-AMZNIN)
 * and normalizes phone numbers for consistent sender grouping and local learning.
 */
object SenderIdentifier {

    private val dltHeaderRegex = Regex("^[A-Za-z]{2}[-\\s]?([A-Za-z0-9]{3,10})$")
    private val phoneRegex = Regex("^\\+?\\d[\\d\\s-]{6,15}$")

    private val knownSenders = mapOf(
        "HDFCBK" to "HDFC Bank",
        "HDFCCC" to "HDFC Credit Card",
        "ICICIB" to "ICICI Bank",
        "SBIBNK" to "State Bank of India",
        "SBIINB" to "SBI NetBanking",
        "SBICRD" to "SBI Card",
        "AXISBK" to "Axis Bank",
        "KOTAKB" to "Kotak Bank",
        "PNBSMS" to "Punjab National Bank",
        "BOBTXN" to "Bank of Baroda",
        "CANBNK" to "Canara Bank",
        "IDFCFB" to "IDFC FIRST Bank",
        "INDUSB" to "IndusInd Bank",
        "PAYTM" to "Paytm",
        "PAYTMB" to "Paytm Bank",
        "GPAY" to "Google Pay",
        "PHONEP" to "PhonePe",
        "PHONPE" to "PhonePe",
        "IRCTC" to "IRCTC",
        "IRCTCI" to "IRCTC",
        "RAILWY" to "Indian Railways",
        "INDIGO" to "IndiGo",
        "AIRIND" to "Air India",
        "VISTAR" to "Vistara",
        "AKASA" to "Akasa Air",
        "REDBUS" to "redBus",
        "ABHIBS" to "AbhiBus",
        "MAKEMT" to "MakeMyTrip",
        "GOIBIB" to "Goibibo",
        "CLEAR" to "Cleartrip",
        "OYO" to "OYO Rooms",
        "BMYSHW" to "BookMyShow",
        "AMZNIN" to "Amazon",
        "AMAZON" to "Amazon",
        "FLPKRT" to "Flipkart",
        "SWIGGY" to "Swiggy",
        "ZOMATO" to "Zomato",
        "BLINKI" to "Blinkit",
        "BESCOM" to "BESCOM",
        "TATAPL" to "Tata Power",
        "ADANIE" to "Adani Electricity",
        "TPCODL" to "TPCODL",
        "AIRTEL" to "Airtel",
        "JIOINF" to "Jio",
        "MYJIO" to "MyJio",
        "VILTD" to "Vi",
        "BSNL" to "BSNL",
        "UIDAI" to "UIDAI / Aadhaar",
        "EPFOHO" to "EPFO",
        "INCOMT" to "Income Tax India",
        "BLUDRT" to "Blue Dart",
        "DLHVR" to "Delhivery"
    )

    fun identify(rawAddress: String?): SenderInfo {
        val cleaned = rawAddress?.trim().orEmpty()
        if (cleaned.isEmpty()) {
            return SenderInfo(
                rawAddress = "Unknown",
                normalizedKey = "unknown",
                shortCode = "UNKNOWN",
                displayName = "Unknown Sender",
                isCommercial = false,
                isPhoneNumber = false
            )
        }

        val isPhone = phoneRegex.matches(cleaned)
        if (isPhone) {
            val digitsOnly = cleaned.filter { it.isDigit() }
            val normalized = if (digitsOnly.length > 10) digitsOnly.takeLast(10) else digitsOnly
            return SenderInfo(
                rawAddress = cleaned,
                normalizedKey = normalized,
                shortCode = normalized,
                displayName = cleaned,
                isCommercial = false,
                isPhoneNumber = true
            )
        }

        val upper = cleaned.uppercase()
        val shortCode = dltHeaderRegex.find(upper)?.groupValues?.get(1) ?: upper.replace("-", "")
        val friendlyName = knownSenders.entries.firstOrNull { (key, _) ->
            shortCode == key || shortCode.startsWith(key)
        }?.value ?: shortCode

        return SenderInfo(
            rawAddress = cleaned,
            normalizedKey = shortCode.lowercase(),
            shortCode = shortCode,
            displayName = friendlyName,
            isCommercial = true,
            isPhoneNumber = false
        )
    }
}
