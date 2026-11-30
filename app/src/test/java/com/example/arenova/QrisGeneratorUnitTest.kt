package com.example.arenova

import com.example.arenova.data.model.QrisGenerator
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrisGeneratorUnitTest {

    @Test
    fun createTransaction_generatesUniqueQrisPerTransaction() {
        val tx1 = QrisGenerator.createTransaction(
            courtName = "Arenova Arena",
            courtTag = "Lapangan Futsal A",
            amountText = "Rp 100.000"
        )
        val tx2 = QrisGenerator.createTransaction(
            courtName = "Arenova Arena",
            courtTag = "Lapangan Futsal A",
            amountText = "Rp 100.000"
        )

        assertNotEquals(tx1.bookingId, tx2.bookingId)
        assertNotEquals(tx1.nmid, tx2.nmid)
        assertNotEquals(tx1.qrisPayload, tx2.qrisPayload)
        assertEquals(100_000L, tx1.amountNumeric)
        assertTrue(tx1.nmid.startsWith("ID10200"))
    }

    @Test
    fun encodeQrMatrix_withCenterBadgeOcclusion_remainsScannableByZxing() {
        val tx = QrisGenerator.createTransaction(
            courtName = "Arenova Arena",
            courtTag = "Lapangan Futsal A",
            amountText = "Rp 150.000"
        )
        val matrix = QrisGenerator.encodeQrMatrix(tx.qrisPayload)

        val scale = 8
        val imgWidth = matrix.width * scale
        val imgHeight = matrix.height * scale
        val pixels = IntArray(imgWidth * imgHeight)

        // Simulasikan rendering canvas beserta lencana tengah berukuran 20%
        val badgeHalf = (imgWidth * 0.20) / 2.0
        val centerX = imgWidth / 2.0
        val centerY = imgHeight / 2.0

        for (y in 0 until imgHeight) {
            for (x in 0 until imgWidth) {
                val inCenterBadge = kotlin.math.abs(x - centerX) <= badgeHalf &&
                    kotlin.math.abs(y - centerY) <= badgeHalf
                val isDark = !inCenterBadge && matrix[x / scale, y / scale]
                pixels[y * imgWidth + x] = if (isDark) 0xFF0F172A.toInt() else 0xFFFFFFFF.toInt()
            }
        }

        val source = RGBLuminanceSource(imgWidth, imgHeight, pixels)
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val decoded = QRCodeReader().decode(bitmap)

        assertEquals(tx.qrisPayload, decoded.text)
    }

    @Test
    fun decodeQrFromYuv_andPixels_decodesValidQrAndRejectsBlankImage() {
        val sampleQrText = "00020101021226570016ID.CO.ARENOVA.WWW0116ID102001234567890210ARN-123456530336054061000005802ID5907ARENOVA6007JAKARTA6304ABCD"
        val matrix = QrisGenerator.encodeQrMatrix(sampleQrText)

        val scale = 6
        val imgWidth = matrix.width * scale
        val imgHeight = matrix.height * scale
        val yuvBytes = ByteArray(imgWidth * imgHeight)
        val pixels = IntArray(imgWidth * imgHeight)

        for (y in 0 until imgHeight) {
            for (x in 0 until imgWidth) {
                val isDark = matrix[x / scale, y / scale]
                yuvBytes[y * imgWidth + x] = if (isDark) 0x10.toByte() else 0xEB.toByte()
                pixels[y * imgWidth + x] = if (isDark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }

        assertEquals(sampleQrText, QrisGenerator.decodeQrFromYuv(yuvBytes, imgWidth, imgHeight))
        assertEquals(sampleQrText, QrisGenerator.decodeQrFromPixels(pixels, imgWidth, imgHeight))

        val blankYuv = ByteArray(100 * 100) { 0xFF.toByte() }
        assertNull(QrisGenerator.decodeQrFromYuv(blankYuv, 100, 100))
    }
}
