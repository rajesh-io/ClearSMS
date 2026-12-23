package com.clearsms.app.domain.intelligence

import com.clearsms.app.domain.model.BookingType
import com.clearsms.app.domain.model.ParsedBooking

/**
 * Extracts travel, reservation, movie, and delivery details from SMS locally.
 * Does NOT fetch or simulate live booking status while offline.
 */
object TravelBookingParser {

    private val pnrRegex = Regex("""\bPNR[\s:#-]*([A-Z0-9]{6,10})\b""", RegexOption.IGNORE_CASE)
    private val trainRegex = Regex("""\b(irctc|train\s*(?:no)?\.?\s*\d{4,5}|indian\s+railways|berth|coach\s+[a-z0-9]+|wl\s*\d+|rac\s*\d+)\b""", RegexOption.IGNORE_CASE)
    private val flightRegex = Regex("""\b(flight|indigo|air\s*india|vistara|akasa|spicejet|boarding\s+pass|departure|terminal\s+\w+)\b""", RegexOption.IGNORE_CASE)
    private val busRegex = Regex("""\b(redbus|abhibus|bus\s+(?:ticket|booking)|volvo|boarding\s+point|seat\s+no)\b""", RegexOption.IGNORE_CASE)
    private val hotelRegex = Regex("""\b(hotel|check-?in|check-?out|oyo|booking\s+confirmed|stay\s+at|reservation\s+confirmed)\b""", RegexOption.IGNORE_CASE)
    private val movieRegex = Regex("""\b(bookmyshow|movie|cinema|pvr|inox|screen\s+\d|show\s+time)\b""", RegexOption.IGNORE_CASE)
    private val deliveryRegex = Regex("""\b(out\s+for\s+delivery|shipped|dispatched|delivered\s+to|awb|tracking\s+(?:id|no)|blue\s*dart|delhivery|courier)\b""", RegexOption.IGNORE_CASE)
    private val refIdRegex = Regex("""\b(?:booking\s*(?:id|ref)|order\s*(?:id|no)|awb|tracking\s*(?:id|no)|ref(?:erence)?\s*(?:id|no))[\s:#-]*([A-Z0-9-]{5,18})\b""", RegexOption.IGNORE_CASE)
    private val routeRegex = Regex("""\b([A-Z]{3,})\s*(?:to|->|-)\s*([A-Z]{3,})\b""")

    fun parse(body: String, senderHeader: String, messageTime: Long = System.currentTimeMillis()): ParsedBooking? {
        if (body.isBlank()) return null

        val pnr = pnrRegex.find(body)?.groupValues?.get(1)?.uppercase()
        val refId = pnr ?: refIdRegex.find(body)?.groupValues?.get(1)?.uppercase()
        val travelDate = DateTimeParser.extractTimestamp(body, messageTime)
        val route = routeRegex.find(body)
        val origin = route?.groupValues?.get(1)
        val destination = route?.groupValues?.get(2)

        return when {
            pnr != null && trainRegex.containsMatchIn(body) -> ParsedBooking(
                type = BookingType.TRAIN,
                referenceNumber = pnr,
                provider = "Indian Railways / IRCTC",
                title = "Train Reservation (PNR $pnr)",
                origin = origin,
                destination = destination,
                travelDate = travelDate,
                officialUrl = "https://www.indianrail.gov.in/enquiry/PNR/PnrEnquiry.html"
            )
            flightRegex.containsMatchIn(body) && (refId != null || pnr != null) -> ParsedBooking(
                type = BookingType.FLIGHT,
                referenceNumber = refId ?: "FLIGHT",
                provider = senderHeader.ifBlank { "Airline" },
                title = if (origin != null && destination != null) "Flight $origin → $destination" else "Flight Booking",
                origin = origin,
                destination = destination,
                travelDate = travelDate,
                officialUrl = null
            )
            busRegex.containsMatchIn(body) && refId != null -> ParsedBooking(
                type = BookingType.BUS,
                referenceNumber = refId,
                provider = senderHeader.ifBlank { "Bus Operator" },
                title = "Bus Booking ($refId)",
                origin = origin,
                destination = destination,
                travelDate = travelDate,
                officialUrl = null
            )
            movieRegex.containsMatchIn(body) -> ParsedBooking(
                type = BookingType.MOVIE,
                referenceNumber = refId ?: "TICKET",
                provider = "Cinema",
                title = "Movie Ticket",
                travelDate = travelDate,
                officialUrl = null
            )
            hotelRegex.containsMatchIn(body) && refId != null -> ParsedBooking(
                type = BookingType.HOTEL,
                referenceNumber = refId,
                provider = senderHeader.ifBlank { "Hotel" },
                title = "Hotel Reservation ($refId)",
                travelDate = travelDate,
                officialUrl = null
            )
            deliveryRegex.containsMatchIn(body) -> ParsedBooking(
                type = BookingType.DELIVERY,
                referenceNumber = refId ?: "SHIPMENT",
                provider = senderHeader.ifBlank { "Courier" },
                title = "Package Delivery",
                travelDate = travelDate,
                officialUrl = null
            )
            trainRegex.containsMatchIn(body) && pnr != null -> ParsedBooking(
                type = BookingType.TRAIN,
                referenceNumber = pnr,
                provider = "Indian Railways",
                title = "Train PNR $pnr",
                travelDate = travelDate,
                officialUrl = "https://www.indianrail.gov.in/enquiry/PNR/PnrEnquiry.html"
            )
            else -> null
        }
    }
}
