package com.example.arenova.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview as CameraPreview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.arenova.R
import com.example.arenova.data.model.QrisGenerator
import com.example.arenova.data.model.QrisTransaction
import com.example.arenova.ui.theme.ArenovaDarkText
import com.example.arenova.ui.theme.ArenovaScreenBg
import com.example.arenova.ui.theme.ArenovaSubtitleGray
import com.example.arenova.ui.theme.ArenovaTheme
import com.google.zxing.common.BitMatrix
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

private val QrisGreenStart = Color(0xFF43A047)
private val QrisGreenEnd = Color(0xFF2E7D32)
private val QrisGreenPrimary = Color(0xFF16A34A)
private val QrisGreenAccent = Color(0xFF10B981)
private val QrisGreenSoftBg = Color(0xFFE8F5E9)
private val QrisGreenGradient = Brush.horizontalGradient(
    colors = listOf(QrisGreenStart, QrisGreenEnd)
)

@Composable
fun ScanQrisScreen(
    transaction: QrisTransaction,
    onBackClick: () -> Unit = {},
    onHelpClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    onChangeMethodClick: () -> Unit = {},
    onQrScanned: (decodedContent: String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    // Hanya countdown tampilan batas waktu pembayaran (tidak pernah auto-pindah)
    var remainingSeconds by remember(transaction.bookingId) { mutableIntStateOf(2 * 60 * 60) }
    var isCameraScannerOpen by remember(transaction.bookingId) { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            if (isInspectionMode) {
                true
            } else {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        )
    }
    var isTorchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    val hasDecoded = remember(transaction.bookingId) { AtomicBoolean(false) }

    val qrMatrix = remember(transaction.qrisPayload) {
        QrisGenerator.encodeQrMatrix(transaction.qrisPayload)
    }

    fun handleQrDetected(rawContent: String) {
        if (hasDecoded.compareAndSet(false, true)) {
            onQrScanned(rawContent)
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        isCameraScannerOpen = true
        if (!granted) {
            Toast.makeText(
                context,
                "Izin kamera dibutuhkan untuk memindai kode QRIS",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val galleryQrLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    decodeQrFromGalleryUri(context, uri)
                }
                if (!decoded.isNullOrBlank()) {
                    handleQrDetected(decoded)
                } else {
                    Toast.makeText(
                        context,
                        "Kode QR tidak terbaca pada gambar yang dipilih",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Countdown batas waktu bayar saja (tanpa auto-konfirmasi)
    LaunchedEffect(transaction.bookingId) {
        while (remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
    }

    BackHandler {
        if (isCameraScannerOpen) {
            isTorchEnabled = false
            isCameraScannerOpen = false
        } else {
            onBackClick()
        }
    }

    if (isCameraScannerOpen) {
        CameraScannerContent(
            transaction = transaction,
            hasCameraPermission = hasCameraPermission,
            isInspectionMode = isInspectionMode,
            isTorchEnabled = isTorchEnabled,
            hasFlashUnit = boundCamera?.cameraInfo?.hasFlashUnit() == true,
            onToggleTorch = {
                val next = !isTorchEnabled
                isTorchEnabled = next
                boundCamera?.cameraControl?.enableTorch(next)
            },
            onCameraBound = { camera -> boundCamera = camera },
            onQrDecoded = ::handleQrDetected,
            onRequestPermission = {
                permissionLauncher.launch(Manifest.permission.CAMERA)
            },
            onPickFromGallery = {
                galleryQrLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onCloseScanner = {
                isTorchEnabled = false
                isCameraScannerOpen = false
            },
            onHelpClick = onHelpClick,
            onProfileClick = onProfileClick,
            modifier = modifier
        )
        return
    }

    val hours = remainingSeconds / 3600
    val minutes = (remainingSeconds % 3600) / 60
    val seconds = remainingSeconds % 60
    val formattedRemaining = String.format(
        Locale.getDefault(),
        "%02d:%02d:%02d",
        hours,
        minutes,
        seconds
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ArenovaScreenBg,
        topBar = {
            QrisTopBar(
                title = "Scan QRIS",
                onBackClick = onBackClick,
                onHelpClick = onHelpClick,
                onProfileClick = onProfileClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 1. Pill Batas Waktu Pembayaran
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFEF3C7),
                border = BorderStroke(1.dp, Color(0xFFFDE68A))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_timer),
                        contentDescription = "Sisa Waktu",
                        tint = Color(0xFFB45309),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Sisa waktu $formattedRemaining",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB45309)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Kartu QRIS Utama (sesuai referensi gambar)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(20.dp),
                        ambientColor = Color.Black.copy(alpha = 0.04f),
                        spotColor = Color.Black.copy(alpha = 0.06f)
                    ),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "QRIS",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ArenovaDarkText
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Text(
                                    text = "STANDAR",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF475569),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = "NMID: ${transaction.nmid}",
                            fontSize = 11.sp,
                            color = ArenovaSubtitleGray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        modifier = Modifier.size(214.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFF1F5F9)),
                        shadowElevation = 2.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            QrisMatrixCanvas(
                                matrix = qrMatrix,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = transaction.merchantName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = ArenovaDarkText
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = transaction.courtDisplay,
                        fontSize = 12.5.sp,
                        color = ArenovaSubtitleGray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)

                    Spacer(modifier = Modifier.height(12.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Total Pembayaran",
                            fontSize = 12.sp,
                            color = ArenovaSubtitleGray
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = transaction.amountText,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = QrisGreenPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3. Tombol Simpan QR & Salin Kode
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val saved = withContext(Dispatchers.IO) {
                                saveQrBitmapToDevice(context, qrMatrix, transaction.bookingCode)
                            }
                            Toast.makeText(
                                context,
                                if (saved) {
                                    "QR Code ${transaction.bookingCode} disimpan ke Galeri"
                                } else {
                                    "Gagal menyimpan QR Code"
                                },
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = ArenovaDarkText
                    ),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    DownloadArrowIcon(
                        tint = ArenovaDarkText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Simpan QR",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArenovaDarkText
                    )
                }

                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("Kode QRIS Arenova", transaction.qrisPayload)
                        )
                        Toast.makeText(
                            context,
                            "Kode QRIS (${transaction.bookingCode}) berhasil disalin",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = ArenovaDarkText
                    ),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_clipboard),
                        contentDescription = "Salin Kode",
                        tint = ArenovaDarkText,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Salin Kode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArenovaDarkText
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Kartu Cara Scan
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(1.5.dp, QrisGreenPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "i",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = QrisGreenPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Cara Scan",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = ArenovaDarkText
                        )
                    }

                    ScanStepRow(
                        number = "1",
                        text = "Buka aplikasi e-wallet atau mobile banking untuk membayar QRIS di atas"
                    )
                    ScanStepRow(
                        number = "2",
                        text = "Atau tekan tombol Scan QR Kamera / Galeri di bawah untuk verifikasi kode QR"
                    )
                    ScanStepRow(
                        number = "3",
                        text = "Setelah kode QR berhasil dipindai ZXing, booking otomatis terkonfirmasi"
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. Tombol Ganti Metode & Scan QR Galeri
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onChangeMethodClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = ArenovaDarkText
                    ),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_refresh),
                        contentDescription = "Ganti Metode",
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Ganti Metode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ArenovaDarkText
                    )
                }

                OutlinedButton(
                    onClick = {
                        galleryQrLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = QrisGreenEnd
                    ),
                    border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_qr_code),
                        contentDescription = "Scan QR Galeri",
                        tint = QrisGreenEnd,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan QR Galeri",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = QrisGreenEnd
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 6. Tombol Utama: Scan QR Kamera (ZXing lokal)
            Button(
                onClick = {
                    if (hasCameraPermission) {
                        isCameraScannerOpen = true
                    } else {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(
                        elevation = 4.dp,
                        shape = RoundedCornerShape(14.dp),
                        ambientColor = QrisGreenPrimary.copy(alpha = 0.35f),
                        spotColor = QrisGreenPrimary.copy(alpha = 0.45f)
                    ),
                shape = RoundedCornerShape(14.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush = QrisGreenGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_camera),
                            contentDescription = "Scan QR Kamera",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "SCAN QR KAMERA",
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 7. Footer QRIS Bank Indonesia
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_lock),
                    contentDescription = "Aman",
                    tint = QrisGreenPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Transaksi aman & terverifikasi oleh QRIS Bank Indonesia",
                    fontSize = 11.5.sp,
                    color = ArenovaSubtitleGray
                )
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun QrisTopBar(
    title: String,
    onBackClick: () -> Unit,
    onHelpClick: () -> Unit,
    onProfileClick: () -> Unit,
    trailingExtra: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = ArenovaScreenBg
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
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

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = title,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = ArenovaDarkText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trailingExtra?.invoke()

                IconButton(
                    onClick = onHelpClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_help_outline),
                        contentDescription = "Bantuan",
                        tint = ArenovaDarkText,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            brush = QrisGreenGradient,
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
private fun CameraScannerContent(
    transaction: QrisTransaction,
    hasCameraPermission: Boolean,
    isInspectionMode: Boolean,
    isTorchEnabled: Boolean,
    hasFlashUnit: Boolean,
    onToggleTorch: () -> Unit,
    onCameraBound: (Camera) -> Unit,
    onQrDecoded: (String) -> Unit,
    onRequestPermission: () -> Unit,
    onPickFromGallery: () -> Unit,
    onCloseScanner: () -> Unit,
    onHelpClick: () -> Unit,
    onProfileClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Color(0xFF0F172A),
        topBar = {
            QrisTopBar(
                title = "Scan Kode QRIS",
                onBackClick = onCloseScanner,
                onHelpClick = onHelpClick,
                onProfileClick = onProfileClick,
                trailingExtra = if (hasCameraPermission && hasFlashUnit) {
                    {
                        IconButton(
                            onClick = onToggleTorch,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lightbulb),
                                contentDescription = if (isTorchEnabled) "Matikan Flash" else "Nyalakan Flash",
                                tint = if (isTorchEnabled) QrisGreenAccent else ArenovaDarkText,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                } else {
                    null
                }
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                color = Color.White,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = transaction.courtDisplay,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArenovaDarkText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Total Pembayaran",
                                fontSize = 11.5.sp,
                                color = ArenovaSubtitleGray
                            )
                        }

                        Text(
                            text = transaction.amountText,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = QrisGreenEnd
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCloseScanner,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_arrow_back),
                                contentDescription = "Lihat QRIS",
                                tint = ArenovaDarkText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Lihat Kode QRIS",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ArenovaDarkText
                            )
                        }

                        OutlinedButton(
                            onClick = onPickFromGallery,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_qr_code),
                                contentDescription = "Scan dari Galeri",
                                tint = QrisGreenEnd,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Dari Galeri",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = QrisGreenEnd
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            if (hasCameraPermission) {
                if (!isInspectionMode) {
                    CameraQrPreview(
                        onCameraBound = onCameraBound,
                        onQrDecoded = onQrDecoded,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ScannerViewfinderOverlay(modifier = Modifier.fillMaxSize())

                Surface(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 20.dp, start = 24.dp, end = 24.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                ) {
                    Text(
                        text = "Arahkan kamera ke kode QRIS / bukti QR",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            } else {
                CameraPermissionFallback(
                    onRequestPermission = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun QrisMatrixCanvas(
    matrix: BitMatrix,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val width = matrix.width
        val height = matrix.height
        if (width <= 0 || height <= 0) return@Canvas

        val cellW = size.width / width
        val cellH = size.height / height
        val moduleColor = Color(0xFF0F172A)

        for (y in 0 until height) {
            for (x in 0 until width) {
                if (matrix[x, y]) {
                    drawRect(
                        color = moduleColor,
                        topLeft = Offset(x * cellW, y * cellH),
                        size = Size(cellW + 0.6f, cellH + 0.6f)
                    )
                }
            }
        }

        // Lencana centang hijau kecil di tengah (aman dalam batas 30% ErrorCorrectionLevel.H)
        val badgeSize = size.minDimension * 0.18f
        val pad = size.minDimension * 0.025f
        val bgSize = badgeSize + pad * 2
        val bgTopLeft = Offset(
            (size.width - bgSize) / 2f,
            (size.height - bgSize) / 2f
        )
        drawRoundRect(
            color = Color.White,
            topLeft = bgTopLeft,
            size = Size(bgSize, bgSize),
            cornerRadius = CornerRadius(bgSize * 0.28f, bgSize * 0.28f)
        )

        val badgeTopLeft = Offset(
            (size.width - badgeSize) / 2f,
            (size.height - badgeSize) / 2f
        )
        drawRoundRect(
            color = QrisGreenAccent,
            topLeft = badgeTopLeft,
            size = Size(badgeSize, badgeSize),
            cornerRadius = CornerRadius(badgeSize * 0.26f, badgeSize * 0.26f)
        )

        val cx = size.width / 2f
        val cy = size.height / 2f
        val checkPath = Path().apply {
            moveTo(cx - badgeSize * 0.24f, cy + badgeSize * 0.02f)
            lineTo(cx - badgeSize * 0.05f, cy + badgeSize * 0.20f)
            lineTo(cx + badgeSize * 0.26f, cy - badgeSize * 0.18f)
        }
        drawPath(
            path = checkPath,
            color = Color.White,
            style = Stroke(
                width = badgeSize * 0.14f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

@Composable
private fun ScanStepRow(
    number: String,
    text: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(QrisGreenSoftBg, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = QrisGreenEnd
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            fontSize = 13.sp,
            color = Color(0xFF334155),
            lineHeight = 18.sp
        )
    }
}

@Composable
private fun DownloadArrowIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = 1.8.dp.toPx()

        drawLine(
            color = tint,
            start = Offset(w * 0.5f, h * 0.14f),
            end = Offset(w * 0.5f, h * 0.66f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val arrowHead = Path().apply {
            moveTo(w * 0.28f, h * 0.46f)
            lineTo(w * 0.5f, h * 0.68f)
            lineTo(w * 0.72f, h * 0.46f)
        }
        drawPath(
            path = arrowHead,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        val tray = Path().apply {
            moveTo(w * 0.16f, h * 0.70f)
            lineTo(w * 0.16f, h * 0.86f)
            lineTo(w * 0.84f, h * 0.86f)
            lineTo(w * 0.84f, h * 0.70f)
        }
        drawPath(
            path = tray,
            color = tint,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
private fun CameraQrPreview(
    onCameraBound: (Camera) -> Unit,
    onQrDecoded: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    DisposableEffect(lifecycleOwner) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val listener = Runnable {
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = CameraPreview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply {
                        setAnalyzer(analysisExecutor) { imageProxy ->
                            analyzeImageProxyWithZxing(imageProxy) { decodedText ->
                                mainExecutor.execute {
                                    onQrDecoded(decodedText)
                                }
                            }
                        }
                    }

                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
                onCameraBound(camera)
            } catch (_: Exception) {
            }
        }
        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            try {
                if (cameraProviderFuture.isDone) {
                    cameraProviderFuture.get().unbindAll()
                }
            } catch (_: Exception) {
            }
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}

private fun analyzeImageProxyWithZxing(
    imageProxy: ImageProxy,
    onDecoded: (String) -> Unit
) {
    try {
        val plane = imageProxy.planes.firstOrNull() ?: return
        val width = imageProxy.width
        val height = imageProxy.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val buffer = plane.buffer

        val yBytes = ByteArray(width * height)
        if (pixelStride == 1 && rowStride == width) {
            buffer.get(yBytes, 0, yBytes.size)
        } else {
            val rowBuffer = ByteArray(rowStride)
            for (row in 0 until height) {
                val remaining = buffer.remaining()
                if (remaining <= 0) break
                val toRead = minOf(rowStride, remaining)
                buffer.get(rowBuffer, 0, toRead)
                if (pixelStride == 1) {
                    System.arraycopy(rowBuffer, 0, yBytes, row * width, minOf(width, toRead))
                } else {
                    for (col in 0 until width) {
                        val idx = col * pixelStride
                        if (idx < toRead) {
                            yBytes[row * width + col] = rowBuffer[idx]
                        }
                    }
                }
            }
        }

        val decoded = QrisGenerator.decodeQrFromYuv(yBytes, width, height)
        if (!decoded.isNullOrBlank()) {
            onDecoded(decoded)
        }
    } catch (_: Exception) {
    } finally {
        imageProxy.close()
    }
}

@Composable
private fun ScannerViewfinderOverlay(
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "QrisScanLine")
    val scanLineFraction by infiniteTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ScanLineY"
    )

    Canvas(
        modifier = modifier.graphicsLayer {
            compositingStrategy = CompositingStrategy.Offscreen
        }
    ) {
        val frameSize = size.minDimension * 0.66f
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f
        val cornerRadius = 22.dp.toPx()

        drawRect(color = Color.Black.copy(alpha = 0.56f))

        drawRoundRect(
            color = Color.Transparent,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            blendMode = BlendMode.Clear
        )

        drawRoundRect(
            color = Color.White.copy(alpha = 0.35f),
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = 1.5.dp.toPx())
        )

        val bracketLen = 30.dp.toPx()
        val strokeWidth = 4.dp.toPx()

        val cornersPath = Path().apply {
            moveTo(left, top + bracketLen)
            lineTo(left, top + cornerRadius * 0.4f)
            quadraticTo(left, top, left + cornerRadius * 0.4f, top)
            lineTo(left + bracketLen, top)

            moveTo(left + frameSize - bracketLen, top)
            lineTo(left + frameSize - cornerRadius * 0.4f, top)
            quadraticTo(left + frameSize, top, left + frameSize, top + cornerRadius * 0.4f)
            lineTo(left + frameSize, top + bracketLen)

            moveTo(left, top + frameSize - bracketLen)
            lineTo(left, top + frameSize - cornerRadius * 0.4f)
            quadraticTo(left, top + frameSize, left + cornerRadius * 0.4f, top + frameSize)
            lineTo(left + bracketLen, top + frameSize)

            moveTo(left + frameSize - bracketLen, top + frameSize)
            lineTo(left + frameSize - cornerRadius * 0.4f, top + frameSize)
            quadraticTo(left + frameSize, top + frameSize, left + frameSize, top + frameSize - cornerRadius * 0.4f)
            lineTo(left + frameSize, top + frameSize - bracketLen)
        }
        drawPath(
            path = cornersPath,
            color = QrisGreenAccent,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val lineY = top + frameSize * scanLineFraction
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    QrisGreenAccent,
                    Color(0xFF6EE7B7),
                    QrisGreenAccent,
                    Color.Transparent
                ),
                startX = left + 12.dp.toPx(),
                endX = left + frameSize - 12.dp.toPx()
            ),
            start = Offset(left + 12.dp.toPx(), lineY),
            end = Offset(left + frameSize - 12.dp.toPx(), lineY),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CameraPermissionFallback(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(QrisGreenSoftBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_camera),
                    contentDescription = "Izin Kamera",
                    tint = QrisGreenEnd,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "Izin Kamera Diperlukan",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ArenovaDarkText,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Aktifkan akses kamera untuk memindai kode QRIS, atau pilih gambar QR dari galeri.",
                fontSize = 13.sp,
                color = ArenovaSubtitleGray,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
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
                        .background(QrisGreenGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "IZINKAN KAMERA",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun saveQrBitmapToDevice(
    context: Context,
    matrix: BitMatrix,
    bookingCode: String
): Boolean {
    return try {
        val sizePx = 800
        val paddingPx = 64
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)

        val modulePaint = Paint().apply {
            color = android.graphics.Color.parseColor("#0F172A")
            isAntiAlias = false
        }

        val qrArea = (sizePx - paddingPx * 2).toFloat()
        val cellW = qrArea / matrix.width
        val cellH = qrArea / matrix.height

        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    val left = paddingPx + x * cellW
                    val top = paddingPx + y * cellH
                    canvas.drawRect(left, top, left + cellW + 0.5f, top + cellH + 0.5f, modulePaint)
                }
            }
        }

        val badgeSize = qrArea * 0.18f
        val bgSize = badgeSize + qrArea * 0.05f
        val cx = sizePx / 2f
        val cy = sizePx / 2f

        val whitePaint = Paint().apply {
            color = android.graphics.Color.WHITE
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(cx - bgSize / 2f, cy - bgSize / 2f, cx + bgSize / 2f, cy + bgSize / 2f),
            bgSize * 0.28f,
            bgSize * 0.28f,
            whitePaint
        )

        val greenPaint = Paint().apply {
            color = android.graphics.Color.parseColor("#10B981")
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(cx - badgeSize / 2f, cy - badgeSize / 2f, cx + badgeSize / 2f, cy + badgeSize / 2f),
            badgeSize * 0.26f,
            badgeSize * 0.26f,
            greenPaint
        )

        val fileName = "QRIS_${bookingCode}_${System.currentTimeMillis()}.png"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Arenova")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: return false
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
        bitmap.recycle()
        true
    } catch (_: Exception) {
        false
    }
}

private fun decodeQrFromGalleryUri(
    context: Context,
    uri: Uri
): String? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > 1280 || bounds.outHeight / sampleSize > 1280) {
            sampleSize *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null

        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        bitmap.recycle()

        QrisGenerator.decodeQrFromPixels(pixels, width, height)
    } catch (_: Exception) {
        null
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ScanQrisScreenPreview() {
    ArenovaTheme {
        ScanQrisScreen(
            transaction = QrisGenerator.createTransaction(
                courtName = "Arenova Arena",
                courtTag = "Lapangan Futsal A",
                amountText = "Rp 100.000"
            )
        )
    }
}
