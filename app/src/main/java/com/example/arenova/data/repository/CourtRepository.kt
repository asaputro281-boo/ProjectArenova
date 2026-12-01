package com.example.arenova.data.repository

import com.example.arenova.data.model.CourtModel
import com.example.arenova.data.model.SportCategoryModel
import com.example.arenova.data.model.defaultSeedCategories
import com.example.arenova.data.model.defaultSeedCourts
import com.example.arenova.ui.screens.CourtDetailItem
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions

object CourtRepository {

    private const val COLLECTION_CATEGORIES = "kategori_lapangan"
    private const val COLLECTION_COURTS = "lapangan"

    @Volatile
    private var hasSeededThisSession = false

    /**
     * Mengisi data awal `kategori_lapangan` dan `lapangan` ke Firestore secara otomatis
     * apabila koleksi masih kosong atau belum memiliki dokumen yang valid.
     * Aman dipanggil berulang kali (idempoten).
     */
    fun seedInitialDataIfNeeded(onComplete: (Boolean) -> Unit = {}) {
        if (hasSeededThisSession) {
            onComplete(true)
            return
        }

        try {
            val db = FirebaseFirestore.getInstance()
            db.collection(COLLECTION_CATEGORIES)
                .get()
                .addOnSuccessListener { categorySnap ->
                    val hasValidCategories = categorySnap.documents.any { doc ->
                        val name = doc.getString("name").orEmpty()
                        name.isNotBlank()
                    }

                    db.collection(COLLECTION_COURTS)
                        .get()
                        .addOnSuccessListener { courtSnap ->
                            val hasValidCourts = courtSnap.documents.any { doc ->
                                val name = doc.getString("name").orEmpty()
                                val sportType = doc.getString("sportType").orEmpty()
                                name.isNotBlank() && sportType.isNotBlank()
                            }

                            if (hasValidCategories && hasValidCourts) {
                                hasSeededThisSession = true
                                onComplete(true)
                                return@addOnSuccessListener
                            }

                            val batch = db.batch()
                            if (!hasValidCategories) {
                                defaultSeedCategories().forEach { category ->
                                    val docRef = db.collection(COLLECTION_CATEGORIES).document(category.id)
                                    batch.set(docRef, category.toMap(), SetOptions.merge())
                                }
                            }
                            if (!hasValidCourts) {
                                defaultSeedCourts().forEach { court ->
                                    val docRef = db.collection(COLLECTION_COURTS).document(court.id)
                                    batch.set(docRef, court.toMap(), SetOptions.merge())
                                }
                            }

                            batch.commit()
                                .addOnSuccessListener {
                                    hasSeededThisSession = true
                                    onComplete(true)
                                }
                                .addOnFailureListener {
                                    onComplete(false)
                                }
                        }
                        .addOnFailureListener {
                            onComplete(false)
                        }
                }
                .addOnFailureListener {
                    onComplete(false)
                }
        } catch (_: Exception) {
            onComplete(false)
        }
    }

    /**
     * Mengambil daftar kategori olahraga dari koleksi `kategori_lapangan`.
     */
    fun fetchCategories(onResult: (List<SportCategoryModel>) -> Unit) {
        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_CATEGORIES)
                .get()
                .addOnSuccessListener { snapshot ->
                    val items = snapshot.documents
                        .mapNotNull { doc ->
                            doc.data?.let { SportCategoryModel.fromMap(it, doc.id) }
                        }
                        .filter { it.isActive && it.name.isNotBlank() }
                        .sortedBy { it.order }

                    onResult(items.ifEmpty { defaultSeedCategories() })
                }
                .addOnFailureListener {
                    onResult(defaultSeedCategories())
                }
        } catch (_: Exception) {
            onResult(defaultSeedCategories())
        }
    }

    /**
     * Mengambil detail 1 lapangan berdasarkan ID dari Firestore `lapangan`,
     * dengan fallback ke data bawaan jika offline atau tidak ditemukan di cache lokal.
     */
    fun fetchCourtById(
        courtId: String,
        onResult: (CourtDetailItem?) -> Unit
    ) {
        if (courtId.isBlank()) {
            onResult(null)
            return
        }
        val fallback = defaultSeedCourts()
            .firstOrNull { it.id.equals(courtId, ignoreCase = true) }
            ?.toCourtDetailItem()

        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_COURTS)
                .document(courtId)
                .get()
                .addOnSuccessListener { doc ->
                    val data = doc.data
                    if (doc.exists() && data != null) {
                        val parsed = CourtModel.fromMap(data, doc.id)
                        if (parsed.isActive && parsed.name.isNotBlank()) {
                            onResult(parsed.toCourtDetailItem())
                            return@addOnSuccessListener
                        }
                    }
                    onResult(fallback)
                }
                .addOnFailureListener {
                    onResult(fallback)
                }
        } catch (_: Exception) {
            onResult(fallback)
        }
    }

    /**
     * Mengambil daftar lapangan berdasarkan cabang olahraga dari koleksi `lapangan`.
     * Jika belum ada data di Firestore atau perangkat offline, otomatis memakai data bawaan.
     */
    fun fetchCourtsBySport(
        sportType: String,
        onResult: (List<CourtDetailItem>) -> Unit
    ) {
        val fallback = defaultSeedCourts()
            .filter { it.sportType.equals(sportType, ignoreCase = true) }
            .map { it.toCourtDetailItem() }

        try {
            FirebaseFirestore.getInstance()
                .collection(COLLECTION_COURTS)
                .whereEqualTo("sportType", sportType)
                .get()
                .addOnSuccessListener { snapshot ->
                    val remote = snapshot.documents
                        .mapNotNull { doc ->
                            doc.data?.let { CourtModel.fromMap(it, doc.id) }
                        }
                        .filter { it.isActive && it.name.isNotBlank() }
                        .sortedBy { it.id }
                        .map { it.toCourtDetailItem() }

                    onResult(remote.ifEmpty { fallback })
                }
                .addOnFailureListener {
                    onResult(fallback)
                }
        } catch (_: Exception) {
            onResult(fallback)
        }
    }
}
