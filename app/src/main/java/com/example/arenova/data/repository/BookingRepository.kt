package com.example.arenova.data.repository

import com.example.arenova.data.model.BookingHistoryItem
import com.example.arenova.data.model.BookingStatus
import com.example.arenova.data.model.parseOccupiedHours
import com.google.firebase.firestore.FirebaseFirestore

object BookingRepository {

    private const val COLLECTION_BOOKINGS = "bookings"

    /**
     * Mengambil daftar jam yang sudah terpesan untuk lapangan, jenis olahraga, dan tanggal tertentu
     * dari Firestore serta menggabungkannya dengan state lokal agar tetap akurat saat offline/demo.
     */
    fun fetchBookedHours(
        courtName: String,
        sportType: String,
        date: String,
        localBookings: List<BookingHistoryItem>,
        onResult: (Set<Int>) -> Unit
    ) {
        val localOccupied = collectLocalOccupiedHours(
            courtName = courtName,
            sportType = sportType,
            date = date,
            bookings = localBookings
        )

        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_BOOKINGS)
                .whereEqualTo("courtName", courtName)
                .whereEqualTo("date", date)
                .get()
                .addOnSuccessListener { snapshot ->
                    val remoteOccupied = snapshot.documents
                        .mapNotNull { doc -> doc.data?.let { BookingHistoryItem.fromMap(it) } }
                        .filter { item ->
                            item.status.isActive &&
                                (sportType.isBlank() || item.sportType.equals(sportType, ignoreCase = true))
                        }
                        .flatMap { it.occupiedHours() }
                        .toSet()

                    onResult(localOccupied + remoteOccupied)
                }
                .addOnFailureListener {
                    onResult(localOccupied)
                }
        } catch (_: Exception) {
            onResult(localOccupied)
        }
    }

    /**
     * Mengambil riwayat booking milik user tertentu dari koleksi Firestore `bookings`.
     * Mengembalikan `null` jika gagal mengambil dari server (misalnya offline).
     */
    fun fetchUserBookings(
        uid: String,
        onResult: (List<BookingHistoryItem>?) -> Unit
    ) {
        if (uid.isBlank()) {
            onResult(emptyList())
            return
        }
        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_BOOKINGS)
                .whereEqualTo("userId", uid)
                .get()
                .addOnSuccessListener { snapshot ->
                    val items = snapshot.documents
                        .mapNotNull { doc ->
                            doc.data?.let { data ->
                                val parsed = BookingHistoryItem.fromMap(data)
                                if (parsed.id.isBlank()) parsed.copy(id = doc.id) else parsed
                            }
                        }
                        .sortedByDescending { it.createdAt }
                    onResult(items)
                }
                .addOnFailureListener {
                    onResult(null)
                }
        } catch (_: Exception) {
            onResult(null)
        }
    }

    /**
     * Menyimpan booking baru ke koleksi Firestore `bookings`.
     */
    fun saveBooking(
        item: BookingHistoryItem,
        onComplete: (Boolean) -> Unit = {}
    ) {
        try {
            val collection = FirebaseFirestore.getInstance().collection(COLLECTION_BOOKINGS)
            val docRef = if (item.id.isNotBlank()) collection.document(item.id) else collection.document()
            val finalItem = if (item.id.isNotBlank()) item else item.copy(id = docRef.id)
            docRef.set(finalItem.toMap())
                .addOnSuccessListener { onComplete(true) }
                .addOnFailureListener { onComplete(false) }
        } catch (_: Exception) {
            onComplete(false)
        }
    }

    /**
     * Memperbarui status booking di Firestore (misalnya dibatalkan).
     */
    fun updateBookingStatus(
        bookingId: String,
        status: BookingStatus,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (bookingId.isBlank()) {
            onComplete(false)
            return
        }
        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_BOOKINGS)
                .document(bookingId)
                .update("status", status.name)
                .addOnSuccessListener { onComplete(true) }
                .addOnFailureListener { onComplete(false) }
        } catch (_: Exception) {
            onComplete(false)
        }
    }

    private fun collectLocalOccupiedHours(
        courtName: String,
        sportType: String,
        date: String,
        bookings: List<BookingHistoryItem>
    ): Set<Int> {
        return bookings
            .filter { item ->
                item.status.isActive &&
                    item.courtName.equals(courtName, ignoreCase = true) &&
                    item.date.equals(date, ignoreCase = true) &&
                    (sportType.isBlank() || item.sportType.equals(sportType, ignoreCase = true))
            }
            .flatMap { parseOccupiedHours(it.timeSlot) }
            .toSet()
    }
}
