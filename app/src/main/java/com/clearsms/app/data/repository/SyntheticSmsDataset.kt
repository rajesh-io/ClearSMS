package com.clearsms.app.data.repository

/**
 * Strictly synthetic SMS samples for automated testing and optional empty-inbox preview.
 * Contains zero real personal data.
 */
object SyntheticSmsDataset {
    data class SampleSms(val address: String, val body: String, val minutesAgo: Long)

    val samples: List<SampleSms> = listOf(
        SampleSms(
            "AD-HDFCBK",
            "Rs. 1,450.00 debited from A/c **4821 on 23-Dec-2026 at SWIGGY via UPI Ref 635789123456. Avl bal: Rs. 24,500.00",
            12
        ),
        SampleSms(
            "VK-SBIBNK",
            "482910 is your OTP for online login at SBI NetBanking. Valid for 10 mins. Do NOT share this OTP with anyone.",
            3
        ),
        SampleSms(
            "VM-IRCTC",
            "PNR 8421930574 Train 12302 NDLS to HWH confirmed. DOJ 28-Dec-2026 16:55 hrs. Coach B4 Berth 32.",
            95
        ),
        SampleSms(
            "JX-INDIGO",
            "IndiGo Flight 6E-214 BLR to DEL booking ref AB12CD confirmed for 02-Jan-2027 07:30 AM. Web check-in opens 48 hrs before departure.",
            180
        ),
        SampleSms(
            "BZ-BESCOM",
            "Dear Consumer, your electricity bill of Rs. 2,180.00 is due on 30-Dec-2026. Pay before due date to avoid late fees.",
            260
        ),
        SampleSms(
            "AD-HDFCCC",
            "HDFC Credit Card **9012 statement generated. Total due Rs. 14,820.00. Payment due date 05-Jan-2027.",
            420
        ),
        SampleSms(
            "VK-AMZNIN",
            "Out for delivery: Your Amazon order ID 404-7788990 is arriving today by 7:00 PM.",
            45
        ),
        SampleSms(
            "DM-PRIZE",
            "Congratulations! You won Rs. 50,000 lottery prize! Claim your prize immediately at http://bit.ly/fake-prize",
            310
        ),
        SampleSms(
            "JD-MYNTRA",
            "Mega Sale! Flat 50% OFF on winter wear. Use code WINTER50. Limited period offer. Shop now! T&C apply.",
            520
        ),
        SampleSms(
            "+919876543210",
            "Hey! Are we still meeting tomorrow at 11:00 AM near the metro station?",
            38
        ),
        SampleSms(
            "+919123456789",
            "Thanks for sending the notes! Will catch up this weekend.",
            740
        ),
        SampleSms(
            "AD-ICICIB",
            "Rs. 55,000.00 credited to A/c **1122 on 22-Dec-2026 towards Salary.",
            1440
        ),
        SampleSms(
            "VM-UIDAI",
            "Important alert: Your Aadhaar PVC card request is processed. Keep your documents updated.",
            2100
        ),
        SampleSms(
            "VK-REDBUS",
            "redBus ticket confirmed! Booking ID RB9981234 HYD to BLR on 04-Jan-2027 21:30 hrs. Seat No 12A.",
            1020
        ),
        SampleSms(
            "JM-SBICRD",
            "आपका लेनदेन OTP 739201 है। इसे किसी के साथ साझा न करें।",
            8
        )
    )
}
