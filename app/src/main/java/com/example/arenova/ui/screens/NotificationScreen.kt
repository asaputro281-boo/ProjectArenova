package com.example.arenova.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arenova.R
import com.example.arenova.data.model.BookingHistoryItem
import com.example.arenova.data.model.BookingStatus
import com.example.arenova.ui.theme.ArenovaDarkText
import com.example.arenova.ui.theme.ArenovaPrimaryGreen
import com.example.arenova.ui.theme.ArenovaScreenBg
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaTheme

private val RevoraGreenStart = Color(0xFF43A047)
private val RevoraGreenEnd = Color(0xFF2E7D32)
private val RevoraGreenSoftBg = Color(0xFFE8F5E9)

private val RevoraGreenGradient = Brush.horizontalGradient(
    colors = listOf(RevoraGreenStart, RevoraGreenEnd)
)

data class AppNotificationItem(
    val id: String,
    val title: String,
    val message: String,
    val timeLabel: String,
    val isBookingRelated: Boolean = false,
    val isUnread: Boolean = true
)

fun buildUserNotifications(
    bookings: List<BookingHistoryItem>,
    isPromoEnabled: Boolean,
    readIds: Set<String>
): List<AppNotificationItem> {
    val list = mutableListOf<AppNotificationItem>()

    bookings.forEach { booking ->
        val (title, message) = when (booking.status) {
            BookingStatus.TERKONFIRMASI ->
                "Booking Terkonfirmasi" to "${booking.displayTitle} pada ${booking.displaySchedule} telah aktif (${booking.bookingCode})."
            BookingStatus.MENUNGGU ->
                "Menunggu Pembayaran" to "Selesaikan pembayaran ${booking.totalPrice} untuk ${booking.displayTitle} (${booking.bookingCode})."
            BookingStatus.DP_DIBAYAR ->
                "DP Berhasil Dibayar" to "Uang muka untuk ${booking.displayTitle} (${booking.displaySchedule}) telah diterima."
            BookingStatus.SELESAI ->
                "Pertandingan Selesai" to "Terima kasih telah bermain di ${booking.displayTitle}. Sampai jumpa di jadwal berikutnya!"
            BookingStatus.DIBATALKAN ->
                "Booking Dibatalkan" to "Pemesanan ${booking.displayTitle} (${booking.bookingCode}) telah dibatalkan."
        }
        val notifId = "booking_${booking.id}_${booking.status.name}"
        list.add(
            AppNotificationItem(
                id = notifId,
                title = title,
                message = message,
                timeLabel = booking.date.ifBlank { "Terbaru" },
                isBookingRelated = true,
                isUnread = notifId !in readIds
            )
        )
    }

    if (isPromoEnabled) {
        val promoId = "promo_weekend"
        list.add(
            AppNotificationItem(
                id = promoId,
                title = "Info Promo Akhir Pekan",
                message = "Nikmati potongan harga sewa lapangan pagi hari untuk member aktif Arenova.",
                timeLabel = "Promo",
                isBookingRelated = false,
                isUnread = promoId !in readIds
            )
        )
    }

    val welcomeId = "system_welcome"
    list.add(
        AppNotificationItem(
            id = welcomeId,
            title = "Selamat Datang di Arenova",
            message = "Semua informasi jadwal booking dan pembayaran QRIS Anda akan muncul di sini.",
            timeLabel = "Sistem",
            isBookingRelated = false,
            isUnread = welcomeId !in readIds
        )
    )

    return list
}

@Composable
fun NotificationScreen(
    notifications: List<AppNotificationItem> = emptyList(),
    onBackClick: () -> Unit = {},
    onMarkAllReadClick: () -> Unit = {},
    onNotificationItemClick: (AppNotificationItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackClick)

    val unreadCount = notifications.count { it.isUnread }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ArenovaScreenBg)
            .statusBarsPadding(),
        containerColor = ArenovaScreenBg
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Top Header
            Surface(
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = "Kembali",
                                tint = ArenovaDarkText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text(
                                text = "Notifikasi",
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = ArenovaDarkText
                            )
                            if (unreadCount > 0) {
                                Text(
                                    text = "$unreadCount belum dibaca",
                                    fontSize = 12.sp,
                                    color = ArenovaPrimaryGreen,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    if (unreadCount > 0) {
                        Text(
                            text = "Tandai dibaca",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArenovaPrimaryGreen,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onMarkAllReadClick() }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .background(RevoraGreenSoftBg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_bell),
                                contentDescription = null,
                                tint = ArenovaPrimaryGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Belum Ada Notifikasi",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArenovaDarkText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Pemberitahuan pemesanan dan pembayaran Anda akan tampil di halaman ini.",
                            fontSize = 13.5.sp,
                            color = ArenovaSubtitleGray,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = notifications,
                        key = { it.id }
                    ) { item ->
                        NotificationCard(
                            item = item,
                            onClick = { onNotificationItemClick(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCard(
    item: AppNotificationItem,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = if (item.isUnread) Color(0xFFF4FBF5) else Color.White,
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isUnread) Color(0xFFC8E6C9) else Color(0xFFF1F5F9)
        ),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        brush = RevoraGreenGradient,
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(
                        id = if (item.isBookingRelated) R.drawable.ic_ticket else R.drawable.ic_bell
                    ),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = item.timeLabel,
                        fontSize = 11.5.sp,
                        color = ArenovaSubtitleGray
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.message,
                    fontSize = 13.sp,
                    color = ArenovaSubtitleGray,
                    lineHeight = 18.sp
                )
            }

            if (item.isUnread) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(8.dp)
                        .background(ArenovaPrimaryGreen, CircleShape)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationScreenPreview() {
    ArenovaTheme {
        NotificationScreen(
            notifications = listOf(
                AppNotificationItem(
                    id = "1",
                    title = "Booking Terkonfirmasi",
                    message = "Lapangan 1 – Badminton pada 01 Jan 2026, 15.00–16.00 telah aktif.",
                    timeLabel = "01 Jan 2026",
                    isBookingRelated = true,
                    isUnread = true
                )
            )
        )
    }
}
