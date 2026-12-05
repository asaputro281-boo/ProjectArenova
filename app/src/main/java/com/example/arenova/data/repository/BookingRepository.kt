package com.example.arenova.data.repository

import com.example.arenova.data.model.BookingHistoryItem
import com.example.arenova.data.model.BookingStatus
import com.example.arenova.data.model.parseOccupiedHours
import com.google.firebase.firestore.FirebaseFirestore

object BookingRepository {

    private const val COLLECTION_BOOKINGS = "bookings"
    private const val COLLECTION_BOOKING_SLOTS = "booking_slots"
    private const val COLLECTION_USERS = "users"
    internal const val POINTS_PER_BOOKING = 50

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
     * Menyimpan booking baru secara atomik menggunakan Firestore Transaction + kunci slot (`booking_slots`)
     * untuk mencegah double booking saat dua pengguna memesan lapangan dan jam yang sama bersamaan.
     */
    fun saveBooking(
        item: BookingHistoryItem,
        onComplete: (Boolean, String?) -> Unit = { _, _ -> }
    ) {
        val hours = item.occupiedHours()
        if (hours.isEmpty()) {
            saveBookingDirect(item) { ok ->
                onComplete(ok, if (ok) null else "Gagal menyimpan booking")
            }
            return
        }

        try {
            val db = FirebaseFirestore.getInstance()
            val bookingsCol = db.collection(COLLECTION_BOOKINGS)
            val slotsCol = db.collection(COLLECTION_BOOKING_SLOTS)
            val docRef = if (item.id.isNotBlank()) bookingsCol.document(item.id) else bookingsCol.document()
            val finalItem = if (item.id.isNotBlank()) item else item.copy(id = docRef.id)
            val slotRefs = hours.sorted().map { hour ->
                hour to slotsCol.document(
                    buildSlotDocumentId(
                        sportType = finalItem.sportType,
                        courtName = finalItem.courtName,
                        date = finalItem.date,
                        hour = hour
                    )
                )
            }

            val userRef = if (finalItem.userId.isNotBlank()) {
                db.collection(COLLECTION_USERS).document(finalItem.userId)
            } else {
                null
            }

            db.runTransaction { transaction ->
                for ((hour, slotRef) in slotRefs) {
                    val snapshot = transaction.get(slotRef)
                    if (snapshot.exists()) {
                        val isSlotActive = snapshot.getBoolean("isActive") ?: true
                        val slotStatus = snapshot.getString("status").orEmpty()
                        val slotBookingId = snapshot.getString("bookingId").orEmpty()
                        if (isSlotActive &&
                            !slotStatus.equals(BookingStatus.DIBATALKAN.name, ignoreCase = true) &&
                            slotBookingId != finalItem.id
                        ) {
                            throw IllegalStateException("Slot jam ${hour.toString().padStart(2, '0')}:00 sudah dipesan pengguna lain")
                        }
                    }
                }

                val userSnap = userRef?.let { transaction.get(it) }

                transaction.set(docRef, finalItem.toMap())
                for ((hour, slotRef) in slotRefs) {
                    transaction.set(
                        slotRef,
                        mapOf(
                            "bookingId" to finalItem.id,
                            "userId" to finalItem.userId,
                            "courtName" to finalItem.courtName,
                            "sportType" to finalItem.sportType,
                            "date" to finalItem.date,
                            "hour" to hour,
                            "status" to finalItem.status.name,
                            "isActive" to finalItem.status.isActive,
                            "createdAt" to finalItem.createdAt
                        )
                    )
                }

                if (userRef != null && userSnap != null && userSnap.exists()) {
                    val currentPoints = (userSnap.getLong("arenaPoints") ?: 250L).toInt()
                    val currentMatches = (userSnap.getLong("totalMatches") ?: 0L).toInt()
                    transaction.update(
                        userRef,
                        mapOf(
                            "arenaPoints" to (currentPoints + POINTS_PER_BOOKING),
                            "totalMatches" to (currentMatches + 1)
                        )
                    )
                }
                null
            }
                .addOnSuccessListener { onComplete(true, null) }
                .addOnFailureListener { ex ->
                    val message = if (ex is IllegalStateException && !ex.message.isNullOrBlank()) {
                        ex.message
                    } else {
                        ex.localizedMessage ?: "Gagal menyimpan booking ke server"
                    }
                    onComplete(false, message)
                }
        } catch (e: Exception) {
            onComplete(false, e.localizedMessage ?: "Gagal menyimpan booking")
        }
    }

    private fun saveBookingDirect(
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
     * Memperbarui status booking di Firestore (misalnya dibatalkan) dan melepas kunci slot terkait.
     */
    fun updateBookingStatus(
        bookingId: String,
        status: BookingStatus,
        bookingItem: BookingHistoryItem? = null,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (bookingId.isBlank()) {
            onComplete(false)
            return
        }
        try {
            val db = FirebaseFirestore.getInstance()
            val bookingRef = db.collection(COLLECTION_BOOKINGS).document(bookingId)
            val userRef = if (!status.isActive && bookingItem != null && bookingItem.userId.isNotBlank()) {
                db.collection(COLLECTION_USERS).document(bookingItem.userId)
            } else {
                null
            }

            db.runTransaction { transaction ->
                val bookingSnap = transaction.get(bookingRef)
                val prevStatus = BookingStatus.fromName(bookingSnap.getString("status"))
                val userSnap = userRef?.let { transaction.get(it) }

                transaction.update(bookingRef, "status", status.name)

                if (!status.isActive && bookingItem != null) {
                    bookingItem.occupiedHours().forEach { hour ->
                        val slotId = buildSlotDocumentId(
                            sportType = bookingItem.sportType,
                            courtName = bookingItem.courtName,
                            date = bookingItem.date,
                            hour = hour
                        )
                        transaction.delete(db.collection(COLLECTION_BOOKING_SLOTS).document(slotId))
                    }

                    if (prevStatus.isActive && userRef != null && userSnap != null && userSnap.exists()) {
                        val currentPoints = (userSnap.getLong("arenaPoints") ?: 250L).toInt()
                        val currentMatches = (userSnap.getLong("totalMatches") ?: 0L).toInt()
                        transaction.update(
                            userRef,
                            mapOf(
                                "arenaPoints" to maxOf(0, currentPoints - POINTS_PER_BOOKING),
                                "totalMatches" to maxOf(0, currentMatches - 1)
                            )
                        )
                    }
                }
                null
            }
                .addOnSuccessListener { onComplete(true) }
                .addOnFailureListener { onComplete(false) }
        } catch (_: Exception) {
            onComplete(false)
        }
    }

    internal fun buildSlotDocumentId(
        sportType: String,
        courtName: String,
        date: String,
        hour: Int
    ): String {
        val normalize: (String) -> String = { raw ->
            raw.trim()
                .lowercase()
                .replace(Regex("""[^a-z0-9]+"""), "_")
                .trim('_')
                .ifBlank { "default" }
        }
        val hourStr = hour.toString().padStart(2, '0')
        return "${normalize(sportType)}_${normalize(courtName)}_${normalize(date)}_$hourStr"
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
