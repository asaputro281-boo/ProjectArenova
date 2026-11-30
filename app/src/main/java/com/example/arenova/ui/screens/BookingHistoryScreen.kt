package com.example.arenova.ui.screens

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.window.Dialog
import com.example.arenova.R
import com.example.arenova.data.model.BookingHistoryItem
import com.example.arenova.data.model.BookingStatus
import com.example.arenova.data.model.defaultBookingHistoryList
import com.example.arenova.ui.theme.ArenovaBorderGray
import com.example.arenova.ui.theme.ArenovaDarkText
import com.example.arenova.ui.theme.ArenovaErrorLightBg
import com.example.arenova.ui.theme.ArenovaErrorRed
import com.example.arenova.ui.theme.ArenovaScreenBg
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaTheme

private val RevoraGreenStart = Color(0xFF43A047)
private val RevoraGreenEnd = Color(0xFF2E7D32)
private val RevoraGreenSoftBg = Color(0xFFE8F5E9)

private val RevoraGreenGradient = Brush.horizontalGradient(
    colors = listOf(RevoraGreenStart, RevoraGreenEnd)
)

@Composable
fun BookingHistoryScreen(
    bookings: List<BookingHistoryItem> = defaultBookingHistoryList(),
    onNotificationClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onCancelBooking: (BookingHistoryItem) -> Unit = {},
    onTabSelected: (DashboardTab) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedBooking by remember { mutableStateOf<BookingHistoryItem?>(null) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(ArenovaScreenBg)
            .statusBarsPadding(),
        containerColor = ArenovaScreenBg,
        bottomBar = {
            ArenovaBottomNavigation(
                selectedTab = DashboardTab.RIWAYAT,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // ==========================================
            // 1. TOP APP BAR (Selaras dengan Beranda & Profil)
            // ==========================================
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    brush = RevoraGreenGradient,
                                    shape = RoundedCornerShape(11.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_receipt),
                                contentDescription = "Logo Riwayat Booking",
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "Riwayat Booking",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArenovaDarkText
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onNotificationClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_bell),
                                contentDescription = "Notifikasi",
                                tint = ArenovaDarkText,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    brush = RevoraGreenGradient,
                                    shape = CircleShape
                                )
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onProfileClick() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_user),
                                contentDescription = "Profil",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 2. DAFTAR KARTU RIWAYAT BOOKING
            // ==========================================
            if (bookings.isEmpty()) {
                BookingHistoryEmptyState(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(
                        items = bookings,
                        key = { it.id }
                    ) { booking ->
                        BookingHistoryCard(
                            item = booking,
                            onClick = { selectedBooking = booking }
                        )
                    }
                }
            }
        }
    }

    // Dialog Detail Booking saat kartu dipilih
    selectedBooking?.let { activeItem ->
        BookingDetailDialog(
            booking = activeItem,
            onDismiss = { selectedBooking = null },
            onCancelBooking = {
                onCancelBooking(activeItem)
                selectedBooking = null
            }
        )
    }
}

@Composable
private fun BookingHistoryCard(
    item: BookingHistoryItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        shadowElevation = 1.5.dp,
        border = BorderStroke(1.dp, Color(0xFFF1F5F9))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = item.displayTitle,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ArenovaDarkText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.displaySchedule,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = ArenovaSubtitleGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            BookingStatusPill(status = item.status)
        }
    }
}

@Composable
private fun BookingStatusPill(
    status: BookingStatus,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = status.badgeBgColor
    ) {
        Text(
            text = status.label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = status.badgeTextColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun BookingHistoryEmptyState(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(color = RevoraGreenSoftBg, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_receipt),
                contentDescription = null,
                tint = RevoraGreenEnd,
                modifier = Modifier.size(30.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Belum Ada Riwayat Booking",
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = ArenovaDarkText,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Pesanan lapangan Anda akan muncul di sini setelah melakukan booking.",
            fontSize = 13.sp,
            color = ArenovaSubtitleGray,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun BookingDetailDialog(
    booking: BookingHistoryItem,
    onDismiss: () -> Unit,
    onCancelBooking: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color.White,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Detail Booking",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )
                    BookingStatusPill(status = booking.status)
                }

                Spacer(modifier = Modifier.height(14.dp))

                HorizontalDivider(color = ArenovaBorderGray, thickness = 1.dp)

                Spacer(modifier = Modifier.height(14.dp))

                if (booking.bookingCode.isNotBlank()) {
                    DetailInfoRow(label = "Kode Booking", value = booking.bookingCode)
                    Spacer(modifier = Modifier.height(10.dp))
                }
                DetailInfoRow(label = "Lapangan", value = booking.displayTitle)
                Spacer(modifier = Modifier.height(10.dp))
                DetailInfoRow(label = "Jadwal", value = booking.displaySchedule)

                if (booking.paymentMethod.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailInfoRow(label = "Pembayaran", value = booking.paymentMethod)
                }
                if (booking.totalPrice.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    DetailInfoRow(label = "Total", value = booking.totalPrice, highlightValue = true)
                }

                Spacer(modifier = Modifier.height(20.dp))

                if (booking.status.isActive) {
                    OutlinedButton(
                        onClick = onCancelBooking,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ArenovaErrorRed.copy(alpha = 0.4f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ArenovaErrorLightBg,
                            contentColor = ArenovaErrorRed
                        )
                    ) {
                        Text(
                            text = "Batalkan Booking",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        contentColor = Color.White
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(brush = RevoraGreenGradient),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Tutup",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    label: String,
    value: String,
    highlightValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = ArenovaSubtitleGray
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = if (highlightValue) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlightValue) RevoraGreenEnd else ArenovaDarkText,
            textAlign = TextAlign.End
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BookingHistoryScreenPreview() {
    ArenovaTheme {
        BookingHistoryScreen()
    }
}
