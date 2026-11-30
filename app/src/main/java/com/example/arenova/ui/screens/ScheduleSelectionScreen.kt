package com.example.arenova.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.arenova.R
import com.example.arenova.ui.theme.ArenovaBorderGray
import com.example.arenova.ui.theme.ArenovaDarkText
import com.example.arenova.ui.theme.ArenovaErrorLightBg
import com.example.arenova.ui.theme.ArenovaErrorRed
import com.example.arenova.ui.theme.ArenovaScreenBg
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaTheme
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.util.Locale

private val RevoraGreenStart = Color(0xFF43A047)
private val RevoraGreenEnd = Color(0xFF2E7D32)
private val RevoraGreenPrimary = Color(0xFF388E3C)
private val RevoraGreenSoftBg = Color(0xFFE8F5E9)

private val RevoraGreenGradient = Brush.horizontalGradient(
    colors = listOf(RevoraGreenStart, RevoraGreenEnd)
)

private val IndonesianShortMonths = listOf(
    "Jan", "Feb", "Mar", "Apr", "Mei", "Jun",
    "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
)

private val IndonesianFullMonths = listOf(
    "Januari", "Februari", "Maret", "April", "Mei", "Juni",
    "Juli", "Agustus", "September", "Oktober", "November", "Desember"
)

private val IndonesianCalendarWeekDays = listOf("Min", "Sen", "Sel", "Rab", "Kam", "Jum", "Sab")

private const val CLOSING_HOUR = 18

data class TimeSlotItem(
    val startHour: Int,
    val period: String
) {
    val endHour: Int
        get() = startHour + 1

    val label: String
        get() = String.format(Locale.getDefault(), "%02d–%02d", startHour, endHour)
}

private val DefaultDailySlots = listOf(
    TimeSlotItem(8, "Pagi"),
    TimeSlotItem(9, "Pagi"),
    TimeSlotItem(10, "Siang"),
    TimeSlotItem(11, "Siang"),
    TimeSlotItem(13, "Siang"),
    TimeSlotItem(14, "Siang"),
    TimeSlotItem(15, "Sore"),
    TimeSlotItem(16, "Sore"),
    TimeSlotItem(17, "Sore")
)

private val AvailableSlotHours = DefaultDailySlots.map { it.startHour }.toSet()

private fun formatShortIndonesianDate(date: LocalDate): String {
    val monthName = IndonesianShortMonths[date.monthValue - 1]
    return String.format(Locale.getDefault(), "%02d %s %d", date.dayOfMonth, monthName, date.year)
}

private fun getIndonesianDayName(date: LocalDate): String {
    return when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "Senin"
        DayOfWeek.TUESDAY -> "Selasa"
        DayOfWeek.WEDNESDAY -> "Rabu"
        DayOfWeek.THURSDAY -> "Kamis"
        DayOfWeek.FRIDAY -> "Jumat"
        DayOfWeek.SATURDAY -> "Sabtu"
        DayOfWeek.SUNDAY -> "Minggu"
    }
}

private fun getIndonesianShortDayName(date: LocalDate): String {
    return when (date.dayOfWeek) {
        DayOfWeek.MONDAY -> "Sen"
        DayOfWeek.TUESDAY -> "Sel"
        DayOfWeek.WEDNESDAY -> "Rab"
        DayOfWeek.THURSDAY -> "Kam"
        DayOfWeek.FRIDAY -> "Jum"
        DayOfWeek.SATURDAY -> "Sab"
        DayOfWeek.SUNDAY -> "Min"
    }
}

private fun formatQuickChipDate(date: LocalDate): String {
    val dayShort = getIndonesianShortDayName(date)
    val monthShort = IndonesianShortMonths[date.monthValue - 1]
    return String.format(Locale.getDefault(), "%s, %02d %s", dayShort, date.dayOfMonth, monthShort)
}

@Composable
fun ScheduleSelectionScreen(
    court: CourtDetailItem = CourtDetailItem(),
    bookedHours: Set<Int> = emptySet(),
    isLoadingAvailability: Boolean = false,
    onDateSelected: (formattedDate: String) -> Unit = {},
    onBackClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onProceedClick: (CourtDetailItem, String, String, Int, String) -> Unit = { _, _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val currentHour = remember { LocalTime.now().hour }

    val initialDate = remember(today, currentHour) {
        if (currentHour >= CLOSING_HOUR - 1) today.plusDays(1) else today
    }

    var selectedDate by remember { mutableStateOf(initialDate) }
    var showCalendarPopup by remember { mutableStateOf(false) }
    var showDurationMenu by remember { mutableStateOf(false) }
    var selectedStartHour by remember { mutableStateOf<Int?>(null) }
    var selectedDurationHours by remember { mutableIntStateOf(1) }

    val quickDates = remember(initialDate) {
        (0L until 14L).map { initialDate.plusDays(it) }
    }
    val quickDateListState = rememberLazyListState()

    LaunchedEffect(selectedDate) {
        val index = quickDates.indexOf(selectedDate)
        if (index >= 0) {
            quickDateListState.animateScrollToItem(index)
        }
    }

    val formattedShortDate = remember(selectedDate) { formatShortIndonesianDate(selectedDate) }

    LaunchedEffect(formattedShortDate) {
        onDateSelected(formattedShortDate)
    }

    fun isHourPast(hour: Int): Boolean {
        return selectedDate == today && hour <= currentHour
    }

    fun isHourAvailable(hour: Int): Boolean {
        return AvailableSlotHours.contains(hour) && !bookedHours.contains(hour) && !isHourPast(hour)
    }

    fun canBookRange(startHour: Int, duration: Int): Boolean {
        if (startHour + duration > CLOSING_HOUR) return false
        return (startHour until (startHour + duration)).all { isHourAvailable(it) }
    }

    LaunchedEffect(selectedDate, bookedHours) {
        val currentStart = selectedStartHour
        if (currentStart == null || !isHourAvailable(currentStart)) {
            val firstAvailable = DefaultDailySlots.firstOrNull { isHourAvailable(it.startHour) }?.startHour
            selectedStartHour = firstAvailable
            selectedDurationHours = 1
        } else {
            while (selectedDurationHours > 1 && !canBookRange(currentStart, selectedDurationHours)) {
                selectedDurationHours--
            }
        }
    }

    val basePriceNumber = remember(court.price) {
        val digits = court.price.filter { it.isDigit() }
        digits.toIntOrNull() ?: 100000
    }

    val totalPriceNumber = basePriceNumber * selectedDurationHours
    val formattedTotalPrice = remember(totalPriceNumber) {
        val formatter = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"))
        "Rp ${formatter.format(totalPriceNumber)}"
    }

    val activeStartHour = selectedStartHour
    val timeRangeLabel = if (activeStartHour != null) {
        val endHour = activeStartHour + selectedDurationHours
        String.format(Locale.getDefault(), "%02d:00 - %02d:00 WIB", activeStartHour, endHour)
    } else {
        "Belum ada jam dipilih"
    }

    val availableSlotsCount = DefaultDailySlots.count { isHourAvailable(it.startHour) }
    val anySlotAvailable = availableSlotsCount > 0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenovaScreenBg,
        topBar = {
            ScheduleTopBar(
                onBackClick = onBackClick,
                onShareClick = {
                    onShareClick()
                    Toast.makeText(context, "Membagikan jadwal ${court.name}", Toast.LENGTH_SHORT).show()
                },
                onProfileClick = onProfileClick
            )
        },
        bottomBar = {
            ScheduleBottomBar(
                totalPrice = formattedTotalPrice,
                isProceedEnabled = activeStartHour != null && !isLoadingAvailability,
                onProceedClick = {
                    if (activeStartHour != null) {
                        onProceedClick(
                            court,
                            formattedShortDate,
                            timeRangeLabel,
                            selectedDurationHours,
                            formattedTotalPrice
                        )
                    } else {
                        Toast.makeText(
                            context,
                            "Pilih tanggal dan jam yang masih tersedia terlebih dahulu",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ==========================================
            // 1. ARENA SUMMARY CARD (TOP)
            // ==========================================
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 1.dp,
                border = BorderStroke(1.dp, Color(0xFFF1F5F9))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .background(
                                color = RevoraGreenSoftBg,
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (court.sportType.contains("Badminton", ignoreCase = true) ||
                                    court.sportType.contains("Padel", ignoreCase = true)
                                ) {
                                    R.drawable.ic_racket
                                } else {
                                    R.drawable.ic_ball_soccer
                                }
                            ),
                            contentDescription = "Sport Icon",
                            tint = RevoraGreenPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (court.name.isNotBlank()) court.name else "Lapangan 1",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArenovaDarkText
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${court.sportType} • ${court.courtTag}",
                            fontSize = 12.sp,
                            color = ArenovaSubtitleGray
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Rp",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RevoraGreenEnd
                        )
                        Text(
                            text = court.price.replace("Rp", "").trim(),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = RevoraGreenEnd
                        )
                        Text(
                            text = "/ jam",
                            fontSize = 11.5.sp,
                            color = ArenovaSubtitleGray
                        )
                    }
                }
            }

            // ==========================================
            // 2. SECTION: PILIH TANGGAL (COMPACT + POPUP)
            // ==========================================
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Tanggal",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )

                    Text(
                        text = if (initialDate == today) "Hari Ini" else "Besok",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RevoraGreenEnd,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedDate = initialDate
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    onClick = { showCalendarPopup = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    border = BorderStroke(1.dp, ArenovaBorderGray)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .background(RevoraGreenSoftBg, RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_calendar),
                                contentDescription = "Kalender",
                                tint = RevoraGreenPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = formattedShortDate,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ArenovaDarkText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isLoadingAvailability) {
                                    "${getIndonesianDayName(selectedDate)} • Memeriksa slot..."
                                } else {
                                    "${getIndonesianDayName(selectedDate)} • Tersedia $availableSlotsCount slot"
                                },
                                fontSize = 12.sp,
                                color = ArenovaSubtitleGray
                            )
                        }

                        Icon(
                            painter = painterResource(id = R.drawable.ic_calendar_edit),
                            contentDescription = "Buka Kalender",
                            tint = ArenovaSubtitleGray,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    state = quickDateListState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(quickDates) { _, dateItem ->
                        val isDateSelected = dateItem == selectedDate
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (isDateSelected) {
                                        Modifier.background(brush = RevoraGreenGradient)
                                    } else {
                                        Modifier
                                            .background(Color.White)
                                            .border(1.dp, ArenovaBorderGray, RoundedCornerShape(20.dp))
                                    }
                                )
                                .clickable { selectedDate = dateItem }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = formatQuickChipDate(dateItem),
                                fontSize = 12.5.sp,
                                fontWeight = if (isDateSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isDateSelected) Color.White else ArenovaDarkText
                            )
                        }
                    }
                }
            }

            // ==========================================
            // 3. SECTION: JAM TERSEDIA (08–18)
            // ==========================================
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Jam Tersedia",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = ArenovaDarkText
                            )
                            if (isLoadingAvailability) {
                                Spacer(modifier = Modifier.width(8.dp))
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = RevoraGreenPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (isLoadingAvailability) {
                                "Memeriksa ketersediaan jadwal..."
                            } else {
                                "Pilih jam mulai latihan Anda"
                            },
                            fontSize = 12.sp,
                            color = ArenovaSubtitleGray
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LegendDot(
                            label = "Kosong",
                            dotColor = Color(0xFFDBEAFE),
                            borderColor = null,
                            textColor = ArenovaSubtitleGray
                        )
                        LegendDot(
                            label = "Dipilih",
                            dotColor = RevoraGreenPrimary,
                            borderColor = null,
                            textColor = RevoraGreenPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (!anySlotAvailable && !isLoadingAvailability) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = ArenovaErrorLightBg
                    ) {
                        Text(
                            text = "Semua slot pada tanggal ini sudah penuh atau terlewat. Silakan pilih tanggal lain.",
                            fontSize = 12.5.sp,
                            color = ArenovaErrorRed,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }

                val rows = DefaultDailySlots.chunked(3)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { slot ->
                                val isBooked = bookedHours.contains(slot.startHour)
                                val isPast = isHourPast(slot.startHour)
                                val isAvailable = !isBooked && !isPast
                                val isSelected = activeStartHour != null &&
                                    slot.startHour in activeStartHour until (activeStartHour + selectedDurationHours) &&
                                    isAvailable

                                val bgBrush = if (isSelected) RevoraGreenGradient else null
                                val bgColor = when {
                                    isSelected -> Color.Transparent
                                    !isAvailable -> Color(0xFFF1F5F9)
                                    else -> Color.White
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .shadow(
                                            elevation = if (isSelected || !isAvailable) 0.dp else 1.dp,
                                            shape = RoundedCornerShape(14.dp),
                                            clip = false
                                        ),
                                    shape = RoundedCornerShape(14.dp),
                                    color = bgColor,
                                    border = if (!isSelected && isAvailable) {
                                        BorderStroke(1.dp, ArenovaBorderGray)
                                    } else {
                                        null
                                    }
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(
                                                if (bgBrush != null) {
                                                    Modifier.background(bgBrush)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .clickable(enabled = isAvailable) {
                                                selectedStartHour = slot.startHour
                                                while (selectedDurationHours > 1 &&
                                                    !canBookRange(slot.startHour, selectedDurationHours)
                                                ) {
                                                    selectedDurationHours--
                                                }
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = slot.label,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            color = when {
                                                isSelected -> Color.White
                                                !isAvailable -> Color(0xFF94A3B8)
                                                else -> ArenovaDarkText
                                            }
                                        )

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = when {
                                                isSelected -> "Dipilih"
                                                isBooked -> "Penuh"
                                                isPast -> "Lewat"
                                                else -> slot.period
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = when {
                                                isSelected -> Color.White.copy(alpha = 0.95f)
                                                !isAvailable -> Color(0xFF94A3B8)
                                                else -> ArenovaSubtitleGray
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ==========================================
            // 4. SECTION: DURASI (JAM)
            // ==========================================
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Durasi (jam)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )

                    Text(
                        text = "Maksimal 3 jam",
                        fontSize = 12.sp,
                        color = ArenovaSubtitleGray
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { if (activeStartHour != null) showDurationMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 0.5.dp,
                        border = BorderStroke(1.dp, ArenovaBorderGray)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(RevoraGreenSoftBg, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_timer),
                                    contentDescription = "Durasi",
                                    tint = RevoraGreenPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$selectedDurationHours jam",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ArenovaDarkText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = timeRangeLabel,
                                    fontSize = 12.sp,
                                    color = ArenovaSubtitleGray
                                )
                            }

                            Icon(
                                painter = painterResource(id = R.drawable.ic_chevron_down),
                                contentDescription = "Pilih Durasi",
                                tint = ArenovaSubtitleGray,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showDurationMenu,
                        onDismissRequest = { showDurationMenu = false },
                        containerColor = Color.White
                    ) {
                        listOf(1, 2, 3).forEach { hours ->
                            val isOptionAllowed = activeStartHour != null && canBookRange(activeStartHour, hours)
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "$hours Jam",
                                        fontWeight = if (selectedDurationHours == hours) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            !isOptionAllowed -> Color(0xFF94A3B8)
                                            selectedDurationHours == hours -> RevoraGreenEnd
                                            else -> ArenovaDarkText
                                        }
                                    )
                                },
                                enabled = isOptionAllowed,
                                onClick = {
                                    selectedDurationHours = hours
                                    showDurationMenu = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(1, 2, 3).forEach { hours ->
                        val isOptionAllowed = activeStartHour != null && canBookRange(activeStartHour, hours)
                        val isSelected = selectedDurationHours == hours && isOptionAllowed

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    when {
                                        isSelected -> Modifier.background(brush = RevoraGreenGradient)
                                        !isOptionAllowed -> Modifier
                                            .background(Color(0xFFF1F5F9))
                                            .border(1.dp, ArenovaBorderGray, RoundedCornerShape(20.dp))
                                        else -> Modifier
                                            .background(Color.White)
                                            .border(1.dp, ArenovaBorderGray, RoundedCornerShape(20.dp))
                                    }
                                )
                                .clickable(enabled = isOptionAllowed) {
                                    selectedDurationHours = hours
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$hours Jam",
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isSelected -> Color.White
                                    !isOptionAllowed -> Color(0xFF94A3B8)
                                    else -> ArenovaDarkText
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showCalendarPopup) {
        ScheduleCalendarPopupDialog(
            selectedDate = selectedDate,
            minDate = initialDate,
            resetLabel = if (initialDate == today) "Hari Ini" else "Besok",
            onDateSelected = { pickedDate ->
                selectedDate = pickedDate
                showCalendarPopup = false
            },
            onDismiss = { showCalendarPopup = false }
        )
    }
}

@Composable
private fun ScheduleCalendarPopupDialog(
    selectedDate: LocalDate,
    minDate: LocalDate,
    resetLabel: String,
    onDateSelected: (LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var displayedMonth by remember(selectedDate) { mutableStateOf(YearMonth.from(selectedDate)) }
    val canGoPrevious = displayedMonth > YearMonth.from(minDate)
    val monthTitle = "${IndonesianFullMonths[displayedMonth.monthValue - 1]} ${displayedMonth.year}"

    val firstDayOfMonth = displayedMonth.atDay(1)
    val leadingEmptyDays = firstDayOfMonth.dayOfWeek.value % 7
    val totalDaysInMonth = displayedMonth.lengthOfMonth()

    val calendarCells = remember(displayedMonth) {
        buildList<LocalDate?> {
            repeat(leadingEmptyDays) { add(null) }
            for (day in 1..totalDaysInMonth) {
                add(displayedMonth.atDay(day))
            }
            while (size % 7 != 0) {
                add(null)
            }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 336.dp),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // Popup Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Tanggal",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_close),
                            contentDescription = "Tutup",
                            tint = ArenovaSubtitleGray,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Month navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prev = displayedMonth.minusMonths(1)
                            if (prev >= YearMonth.from(minDate)) {
                                displayedMonth = prev
                            }
                        },
                        enabled = canGoPrevious,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_right),
                            contentDescription = "Bulan Sebelumnya",
                            tint = if (canGoPrevious) ArenovaDarkText else Color(0xFFCBD5E1),
                            modifier = Modifier
                                .size(16.dp)
                                .rotate(180f)
                        )
                    }

                    Text(
                        text = monthTitle,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )

                    IconButton(
                        onClick = { displayedMonth = displayedMonth.plusMonths(1) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_chevron_right),
                            contentDescription = "Bulan Berikutnya",
                            tint = ArenovaDarkText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Weekday labels
                Row(modifier = Modifier.fillMaxWidth()) {
                    IndonesianCalendarWeekDays.forEach { dayLabel ->
                        Text(
                            text = dayLabel,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = ArenovaSubtitleGray,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                Spacer(modifier = Modifier.height(6.dp))

                // Compact Day grid
                val weeks = calendarCells.chunked(7)
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    weeks.forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            week.forEach { cellDate ->
                                if (cellDate == null) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                    )
                                } else {
                                    val isDisabled = cellDate.isBefore(minDate)
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == minDate

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .padding(horizontal = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .then(
                                                    when {
                                                        isSelected -> Modifier.background(brush = RevoraGreenGradient)
                                                        isToday -> Modifier
                                                            .background(RevoraGreenSoftBg, CircleShape)
                                                            .border(1.dp, RevoraGreenPrimary, CircleShape)
                                                        else -> Modifier
                                                    }
                                                )
                                                .clickable(enabled = !isDisabled) {
                                                    onDateSelected(cellDate)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = cellDate.dayOfMonth.toString(),
                                                fontSize = 12.5.sp,
                                                fontWeight = when {
                                                    isSelected || isToday -> FontWeight.Bold
                                                    else -> FontWeight.Medium
                                                },
                                                color = when {
                                                    isSelected -> Color.White
                                                    isDisabled -> Color(0xFFCBD5E1)
                                                    isToday -> RevoraGreenEnd
                                                    else -> ArenovaDarkText
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = resetLabel,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RevoraGreenEnd,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDateSelected(minDate) }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )

                    Text(
                        text = "Tutup",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = ArenovaSubtitleGray,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { onDismiss() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(
    label: String,
    dotColor: Color,
    borderColor: Color?,
    textColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape)
                .then(
                    if (borderColor != null) {
                        Modifier.border(1.dp, borderColor, CircleShape)
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor
        )
    }
}

@Composable
private fun ScheduleTopBar(
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ArenovaScreenBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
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
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Text(
                    text = "Pilih Jadwal",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = ArenovaDarkText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onShareClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_share),
                        contentDescription = "Bagikan",
                        tint = ArenovaDarkText,
                        modifier = Modifier.size(20.dp)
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
                        contentDescription = "Profil Pengguna",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleBottomBar(
    totalPrice: String,
    isProceedEnabled: Boolean,
    onProceedClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = Color.White,
        shadowElevation = 10.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawLine(
                        color = Color(0xFFF1F5F9),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Pembayaran:",
                        fontSize = 13.sp,
                        color = ArenovaSubtitleGray
                    )

                    Text(
                        text = totalPrice,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = RevoraGreenEnd
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onProceedClick,
                    enabled = isProceedEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(
                            elevation = if (isProceedEnabled) 3.dp else 0.dp,
                            shape = RoundedCornerShape(14.dp),
                            ambientColor = RevoraGreenPrimary.copy(alpha = 0.35f),
                            spotColor = RevoraGreenPrimary.copy(alpha = 0.45f)
                        ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.Transparent,
                        disabledContainerColor = Color(0xFFE2E8F0),
                        contentColor = Color.White,
                        disabledContentColor = Color(0xFF94A3B8)
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isProceedEnabled) {
                                    Modifier.background(brush = RevoraGreenGradient)
                                } else {
                                    Modifier.background(Color(0xFFE2E8F0))
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "LANJUT",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isProceedEnabled) Color.White else Color(0xFF94A3B8)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_forward),
                                contentDescription = "Lanjut Pembayaran",
                                tint = if (isProceedEnabled) Color.White else Color(0xFF94A3B8),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ScheduleSelectionScreenPreview() {
    ArenovaTheme {
        ScheduleSelectionScreen(
            bookedHours = setOf(17)
        )
    }
}
