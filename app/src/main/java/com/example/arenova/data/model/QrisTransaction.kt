package com.example.arenova.data.model

import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.security.SecureRandom
import java.util.Locale

data class QrisTransaction(
    val bookingId: String,
    val bookingCode: String,
    val nmid: String,
    val merchantName: String = "Arenova",
    val courtDisplay: String,
    val amountText: String,
    val amountNumeric: Long,
    val qrisPayload: String,
    val createdAt: Long = System.currentTimeMillis()
)

object QrisGenerator {

    private val random = SecureRandom()

    /**
     * Membuat data transaksi QRIS unik per sesi/pemesanan sehingga NMID, referensi transaksi,
     * dan payload QR selalu berbeda untuk setiap pembayaran.
     */
    fun createTransaction(
        courtName: String,
        courtTag: String,
        amountText: String,
        nowMillis: Long = System.currentTimeMillis()
    ): QrisTransaction {
        val randomSuffix = (100000 + random.nextInt(900000)).toString()
        val timeTail = (nowMillis % 1_000_000L).toString().padStart(6, '0')
        val nmidRandom = (100000000L + (random.nextLong() and 0x7FFFFFFFL) % 900000000L)

        val bookingId = "bk_${nowMillis}_$randomSuffix"
        val bookingCode = "ARN-${timeTail.takeLast(3)}${randomSuffix.takeLast(3)}"
        val nmid = "ID10200$nmidRandom"
        val cleanCourt = courtName.ifBlank { "Arenova Arena" }
        val cleanTag = courtTag.ifBlank { "Lapangan A" }
        val courtDisplay = "$cleanCourt • $cleanTag"
        val amountNumeric = parseRupiahAmount(amountText)
        val payload = buildDynamicQrisPayload(
            nmid = nmid,
            merchantName = "ARENOVA",
            merchantCity = "JAKARTA",
            amountNumeric = amountNumeric,
            referenceId = bookingCode,
            nonce = randomSuffix
        )

        return QrisTransaction(
            bookingId = bookingId,
            bookingCode = bookingCode,
            nmid = nmid,
            merchantName = "Arenova",
            courtDisplay = courtDisplay,
            amountText = amountText.ifBlank { "Rp 100.000" },
            amountNumeric = amountNumeric,
            qrisPayload = payload,
            createdAt = nowMillis
        )
    }

    /**
     * Menghasilkan matriks QR standar ISO/IEC 18004 dengan Error Correction Level H
     * agar tetap dapat dipindai kamera meskipun terdapat lencana kecil di bagian tengah.
     */
    fun encodeQrMatrix(content: String): BitMatrix {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        return QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
    }

    /**
     * Mendekode QR Code secara lokal menggunakan ZXing dari buffer YUV kamera (CameraX ImageAnalysis).
     */
    fun decodeQrFromYuv(
        yuvBytes: ByteArray,
        width: Int,
        height: Int
    ): String? {
        if (width <= 0 || height <= 0 || yuvBytes.size < width * height) return null
        return try {
            val source = PlanarYUVLuminanceSource(
                yuvBytes,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
            QRCodeReader().decode(bitmap, hints).text?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Mendekode QR Code secara lokal menggunakan ZXing dari array piksel ARGB gambar/galeri.
     */
    fun decodeQrFromPixels(
        pixels: IntArray,
        width: Int,
        height: Int
    ): String? {
        if (width <= 0 || height <= 0 || pixels.size < width * height) return null
        return try {
            val source = RGBLuminanceSource(width, height, pixels)
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val hints = mapOf(
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
            QRCodeReader().decode(bitmap, hints).text?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    internal fun parseRupiahAmount(priceText: String): Long {
        val digitsOnly = priceText.filter { it.isDigit() }
        return digitsOnly.toLongOrNull()?.takeIf { it > 0L } ?: 100_000L
    }

    internal fun buildDynamicQrisPayload(
        nmid: String,
        merchantName: String,
        merchantCity: String,
        amountNumeric: Long,
        referenceId: String,
        nonce: String
    ): String {
        val merchantAccount = tlv("00", "ID.CO.ARENOVA.WWW") +
            tlv("01", nmid) +
            tlv("02", referenceId)
        val additionalData = tlv("01", referenceId) + tlv("07", "ARN-$nonce")

        val bodyWithoutCrc = buildString {
            append(tlv("00", "01"))
            append(tlv("01", "12")) // 12 = Dynamic QRIS
            append(tlv("26", merchantAccount))
            append(tlv("52", "7941")) // Sports clubs / fields
            append(tlv("53", "360")) // IDR
            append(tlv("54", amountNumeric.toString()))
            append(tlv("58", "ID"))
            append(tlv("59", merchantName.take(25)))
            append(tlv("60", merchantCity.take(15)))
            append(tlv("62", additionalData))
            append("6304")
        }
        val crc = computeCrc16Ccitt(bodyWithoutCrc)
        return bodyWithoutCrc + crc
    }

    private fun tlv(tag: String, value: String): String {
        val len = value.length.toString().padStart(2, '0')
        return "$tag$len$value"
    }

    internal fun computeCrc16Ccitt(input: String): String {
        var crc = 0xFFFF
        for (byte in input.toByteArray(Charsets.UTF_8)) {
            crc = crc xor ((byte.toInt() and 0xFF) shl 8)
            repeat(8) {
                crc = if ((crc and 0x8000) != 0) {
                    (crc shl 1) xor 0x1021
                } else {
                    crc shl 1
                }
                crc = crc and 0xFFFF
            }
        }
        return String.format(Locale.ROOT, "%04X", crc)
    }
}
