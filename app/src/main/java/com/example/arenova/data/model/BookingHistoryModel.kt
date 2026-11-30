package com.example.arenova.data.model

import androidx.compose.ui.graphics.Color
import com.example.arenova.ui.theme.ArenovaErrorLightBg
import com.example.arenova.ui.theme.ArenovaErrorRed
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaWarningOrange

enum class BookingStatus(
    val label: String,
    val badgeBgColor: Color,
    val badgeTextColor: Color
) {
    TERKONFIRMASI(
        label = "Terkonfirmasi",
        badgeBgColor = Color(0xFFE8F5E9),
        badgeTextColor = Color(0xFF2E7D32)
    ),
    MENUNGGU(
        label = "Menunggu",
        badgeBgColor = Color(0xFFFEF3C7),
        badgeTextColor = ArenovaWarningOrange
    ),
    DP_DIBAYAR(
        label = "DP Dibayar",
        badgeBgColor = Color(0xFFFFEDD5),
        badgeTextColor = Color(0xFFEA580C)
    ),
    SELESAI(
        label = "Selesai",
        badgeBgColor = Color(0xFFF1F5F9),
        badgeTextColor = ArenovaSubtitleGray
    ),
    DIBATALKAN(
        label = "Dibatalkan",
        badgeBgColor = ArenovaErrorLightBg,
        badgeTextColor = ArenovaErrorRed
    );

    val isActive: Boolean
        get() = this == TERKONFIRMASI || this == MENUNGGU || this == DP_DIBAYAR

    companion object {
        fun fromName(name: String?): BookingStatus {
            return entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: MENUNGGU
        }
    }
}

data class BookingHistoryItem(
    val id: String = "",
    val userId: String = "",
    val bookingCode: String = "",
    val courtName: String = "",
    val sportType: String = "",
    val date: String = "",
    val timeSlot: String = "",
    val status: BookingStatus = BookingStatus.MENUNGGU,
    val totalPrice: String = "",
    val paymentMethod: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val displayTitle: String
        get() = if (sportType.isNotBlank()) "$courtName – $sportType" else courtName

    val displaySchedule: String
        get() = "$date, $timeSlot"

    fun occupiedHours(): Set<Int> = parseOccupiedHours(timeSlot)

    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "userId" to userId,
        "bookingCode" to bookingCode,
        "courtName" to courtName,
        "sportType" to sportType,
        "date" to date,
        "timeSlot" to timeSlot,
        "status" to status.name,
        "totalPrice" to totalPrice,
        "paymentMethod" to paymentMethod,
        "createdAt" to createdAt
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): BookingHistoryItem {
            return BookingHistoryItem(
                id = map["id"] as? String ?: "",
                userId = map["userId"] as? String ?: "",
                bookingCode = map["bookingCode"] as? String ?: "",
                courtName = map["courtName"] as? String ?: "",
                sportType = map["sportType"] as? String ?: "",
                date = map["date"] as? String ?: "",
                timeSlot = map["timeSlot"] as? String ?: "",
                status = BookingStatus.fromName(map["status"] as? String),
                totalPrice = map["totalPrice"] as? String ?: "",
                paymentMethod = map["paymentMethod"] as? String ?: "",
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}

/**
 * Mengurai string rentang jam seperti "15.00–16.00" atau "14:00 - 16:00 WIB"
 * menjadi kumpulan jam mulai yang terpakai (contoh: {14, 15}).
 */
fun parseOccupiedHours(timeSlot: String): Set<Int> {
    val hourMatches = Regex("""(\d{1,2})[.:]\d{2}""").findAll(timeSlot)
        .mapNotNull { it.groupValues[1].toIntOrNull() }
        .toList()
    if (hourMatches.size >= 2) {
        val start = hourMatches[0]
        val end = hourMatches[1]
        if (end > start) {
            return (start until end).toSet()
        }
        return setOf(start)
    }
    if (hourMatches.size == 1) {
        return setOf(hourMatches[0])
    }
    return emptySet()
}

fun defaultBookingHistoryList(): List<BookingHistoryItem> = listOf(
    BookingHistoryItem(
        id = "1",
        bookingCode = "ARN-260101-01",
        courtName = "Lapangan A",
        sportType = "Badminton",
        date = "01 Jan 2026",
        timeSlot = "15.00–16.00",
        status = BookingStatus.TERKONFIRMASI,
        totalPrice = "Rp 65.000",
        paymentMethod = "QRIS"
    ),
    BookingHistoryItem(
        id = "2",
        bookingCode = "ARN-260101-02",
        courtName = "Lapangan B",
        sportType = "Futsal",
        date = "01 Jan 2026",
        timeSlot = "15.00–16.00",
        status = BookingStatus.MENUNGGU,
        totalPrice = "Rp 80.000",
        paymentMethod = "Tunai (Bayar di Tempat)"
    ),
    BookingHistoryItem(
        id = "3",
        bookingCode = "ARN-260101-03",
        courtName = "Lapangan C",
        sportType = "Padel",
        date = "01 Jan 2026",
        timeSlot = "15.00–16.00",
        status = BookingStatus.DP_DIBAYAR,
        totalPrice = "Rp 100.000",
        paymentMethod = "E-Wallet (DP 50%)"
    ),
    BookingHistoryItem(
        id = "4",
        bookingCode = "ARN-260101-04",
        courtName = "Lapangan D",
        sportType = "Mini Soccer",
        date = "01 Jan 2026",
        timeSlot = "15.00–16.00",
        status = BookingStatus.SELESAI,
        totalPrice = "Rp 90.000",
        paymentMethod = "QRIS"
    ),
    BookingHistoryItem(
        id = "5",
        bookingCode = "ARN-260101-05",
        courtName = "Lapangan E",
        sportType = "Badminton",
        date = "01 Jan 2026",
        timeSlot = "15.00–16.00",
        status = BookingStatus.DIBATALKAN,
        totalPrice = "Rp 55.000",
        paymentMethod = "E-Wallet"
    )
)
