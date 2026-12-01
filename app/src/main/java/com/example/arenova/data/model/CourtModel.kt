package com.example.arenova.data.model

import androidx.annotation.DrawableRes
import com.example.arenova.R
import com.example.arenova.ui.screens.CourtDetailItem

data class SportCategoryModel(
    val id: String = "",
    val name: String = "",
    val isActive: Boolean = true,
    val order: Int = 0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "name" to name,
        "isActive" to isActive,
        "order" to order
    )

    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): SportCategoryModel {
            return SportCategoryModel(
                id = (map["id"] as? String).orEmpty().ifBlank { docId },
                name = (map["name"] as? String).orEmpty(),
                isActive = map["isActive"] as? Boolean ?: true,
                order = (map["order"] as? Number)?.toInt() ?: 0
            )
        }
    }
}

data class CourtModel(
    val id: String = "",
    val sportType: String = "",
    val name: String = "",
    val courtTag: String = "INDOOR COURT A",
    val location: String = "",
    val price: String = "",
    val rating: String = "4.9",
    val reviewCount: String = "128 Ulasan",
    val imageKey: String = "img_badminton",
    val description: String = "",
    val courtSize: String = "25 x 15 Meter",
    val rateType: String = "Tarif Reguler",
    val rules: List<String> = defaultCourtRules(),
    val isActive: Boolean = true
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "sportType" to sportType,
        "name" to name,
        "courtTag" to courtTag,
        "location" to location,
        "price" to price,
        "rating" to rating,
        "reviewCount" to reviewCount,
        "imageKey" to imageKey,
        "description" to description,
        "courtSize" to courtSize,
        "rateType" to rateType,
        "rules" to rules,
        "isActive" to isActive
    )

    fun toCourtDetailItem(): CourtDetailItem {
        val defaultDesc = defaultDescriptionForSport(sportType)
        val defaultSize = defaultSizeForSport(sportType)
        return CourtDetailItem(
            id = id,
            name = name.ifBlank { "Lapangan 1" },
            sportType = sportType.ifBlank { "Badminton" },
            courtTag = courtTag.ifBlank { "INDOOR COURT A" },
            location = location.ifBlank { "Kebayoran Baru, Jakarta Selatan" },
            price = price.ifBlank { "Rp 65.000" },
            rating = rating.ifBlank { "4.9" },
            reviewCount = reviewCount.ifBlank { "128 Ulasan" },
            imageRes = resolveCourtImageRes(imageKey, sportType),
            description = description.ifBlank { defaultDesc },
            courtSize = courtSize.ifBlank { defaultSize },
            rateType = rateType.ifBlank { "Tarif Reguler" },
            rules = rules.ifEmpty { defaultCourtRules() }
        )
    }

    companion object {
        fun fromMap(map: Map<String, Any?>, docId: String = ""): CourtModel {
            val rawRules = (map["rules"] as? List<*>)
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val sport = (map["sportType"] as? String).orEmpty()
            return CourtModel(
                id = (map["id"] as? String).orEmpty().ifBlank { docId },
                sportType = sport,
                name = (map["name"] as? String).orEmpty(),
                courtTag = (map["courtTag"] as? String).orEmpty().ifBlank { "INDOOR COURT A" },
                location = (map["location"] as? String).orEmpty(),
                price = (map["price"] as? String).orEmpty(),
                rating = (map["rating"] as? String).orEmpty().ifBlank { "4.9" },
                reviewCount = (map["reviewCount"] as? String).orEmpty().ifBlank { "128 Ulasan" },
                imageKey = (map["imageKey"] as? String).orEmpty(),
                description = (map["description"] as? String).orEmpty(),
                courtSize = (map["courtSize"] as? String).orEmpty().ifBlank { defaultSizeForSport(sport) },
                rateType = (map["rateType"] as? String).orEmpty().ifBlank { "Tarif Reguler" },
                rules = rawRules.ifEmpty { defaultCourtRules() },
                isActive = map["isActive"] as? Boolean ?: true
            )
        }
    }
}

fun defaultCourtRules(): List<String> = listOf(
    "Wajib memakai sepatu sol karet (non-marking shoes).",
    "Hadir minimal 10 menit sebelum waktu sewa dimulai.",
    "Dilarang merokok dan membawa makanan ke dalam area lapangan.",
    "Pembatalan maksimal dilakukan H-1 sebelum jadwal bermain."
)

fun defaultDescriptionForSport(sportType: String): String = when {
    sportType.equals("Badminton", ignoreCase = true) ->
        "Lapangan bulutangkis berstandar PBSI dengan material vinyl interlock berkualitas tinggi yang meredam benturan sendi secara optimal. Dilengkapi tata lampu LED anti-glare 800 lux, sirkulasi udara sejuk, dan ruang ganti privat."
    sportType.equals("Mini Soccer", ignoreCase = true) ->
        "Lapangan mini soccer berstandar internasional dengan rumput sintetis bersertifikasi yang empuk dan aman untuk pergerakan pemain. Dilengkapi lampu sorot stadion terang, area duduk tribun, dan ruang ganti higienis."
    sportType.equals("Padel", ignoreCase = true) ->
        "Lapangan padel modern berdinding kaca tempered berstandar internasional dengan rumput monofilament premium dan pencahayaan malam bebas silau."
    else ->
        "Lapangan berstandar turnamen nasional dengan material vinyl interlock berkualitas tinggi yang meredam benturan lutut secara optimal. Dilengkapi dengan tata lampu LED anti-glare 800 lux, sirkulasi udara sejuk, ruang ganti privat, serta kantin dengan koneksi WiFi berkecepatan tinggi."
}

fun defaultSizeForSport(sportType: String): String = when {
    sportType.equals("Badminton", ignoreCase = true) -> "13.4 x 6.1 Meter"
    sportType.equals("Mini Soccer", ignoreCase = true) -> "50 x 30 Meter"
    sportType.equals("Padel", ignoreCase = true) -> "20 x 10 Meter"
    else -> "25 x 15 Meter"
}

@DrawableRes
fun resolveCourtImageRes(imageKey: String, sportType: String = ""): Int {
    return when (imageKey.trim().lowercase()) {
        "img_badminton" -> R.drawable.img_badminton
        "img_badminton1" -> R.drawable.img_badminton1
        "img_badminton2" -> R.drawable.img_badminton2
        "img_badminton3" -> R.drawable.img_badminton3
        "img_futsal" -> R.drawable.img_futsal
        "img_futsal1" -> R.drawable.img_futsal1
        "img_futsal2" -> R.drawable.img_futsal2
        "img_futsal3" -> R.drawable.img_futsal3
        "img_mini_soccer" -> R.drawable.img_mini_soccer
        "img_mini_soccer1" -> R.drawable.img_mini_soccer1
        "img_mini_soccer2" -> R.drawable.img_mini_soccer2
        "img_mini_soccer3" -> R.drawable.img_mini_soccer3
        "img_padel" -> R.drawable.img_padel
        "img_padel2" -> R.drawable.img_padel2
        "img_padel3" -> R.drawable.img_padel3
        "img_padel4" -> R.drawable.img_padel4
        else -> when {
            sportType.equals("Badminton", ignoreCase = true) -> R.drawable.img_badminton
            sportType.equals("Mini Soccer", ignoreCase = true) -> R.drawable.img_mini_soccer
            sportType.equals("Padel", ignoreCase = true) -> R.drawable.img_padel
            else -> R.drawable.img_futsal
        }
    }
}

fun defaultSeedCategories(): List<SportCategoryModel> = listOf(
    SportCategoryModel(id = "badminton", name = "Badminton", isActive = true, order = 1),
    SportCategoryModel(id = "futsal", name = "Futsal", isActive = true, order = 2),
    SportCategoryModel(id = "mini_soccer", name = "Mini Soccer", isActive = true, order = 3),
    SportCategoryModel(id = "padel", name = "Padel", isActive = true, order = 4)
)

fun defaultSeedCourts(): List<CourtModel> = listOf(
    // Badminton
    CourtModel(
        id = "badminton_1",
        sportType = "Badminton",
        name = "Lapangan 1",
        courtTag = "INDOOR COURT 1",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 65.000",
        rating = "4.9",
        imageKey = "img_badminton",
        description = defaultDescriptionForSport("Badminton"),
        courtSize = "13.4 x 6.1 Meter"
    ),
    CourtModel(
        id = "badminton_2",
        sportType = "Badminton",
        name = "Lapangan 2",
        courtTag = "INDOOR COURT 2",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 55.000",
        rating = "4.8",
        imageKey = "img_badminton1",
        description = defaultDescriptionForSport("Badminton"),
        courtSize = "13.4 x 6.1 Meter"
    ),
    CourtModel(
        id = "badminton_3",
        sportType = "Badminton",
        name = "Lapangan 3",
        courtTag = "INDOOR COURT 3",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 50.000",
        rating = "4.7",
        imageKey = "img_badminton2",
        description = defaultDescriptionForSport("Badminton"),
        courtSize = "13.4 x 6.1 Meter"
    ),
    CourtModel(
        id = "badminton_4",
        sportType = "Badminton",
        name = "Lapangan 4",
        courtTag = "INDOOR COURT 4",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 40.000",
        rating = "4.6",
        imageKey = "img_badminton3",
        description = defaultDescriptionForSport("Badminton"),
        courtSize = "13.4 x 6.1 Meter"
    ),
    // Futsal
    CourtModel(
        id = "futsal_1",
        sportType = "Futsal",
        name = "Lapangan 1",
        courtTag = "INDOOR COURT A",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 80.000",
        rating = "4.9",
        imageKey = "img_futsal",
        description = defaultDescriptionForSport("Futsal"),
        courtSize = "25 x 15 Meter"
    ),
    CourtModel(
        id = "futsal_2",
        sportType = "Futsal",
        name = "Lapangan 2",
        courtTag = "INDOOR COURT B",
        location = "Kebayoran Lama, Jakarta Selatan",
        price = "Rp 75.000",
        rating = "4.8",
        imageKey = "img_futsal1",
        description = defaultDescriptionForSport("Futsal"),
        courtSize = "25 x 15 Meter"
    ),
    CourtModel(
        id = "futsal_3",
        sportType = "Futsal",
        name = "Lapangan 3",
        courtTag = "INDOOR COURT C",
        location = "Setiabudi, Jakarta Selatan",
        price = "Rp 70.000",
        rating = "4.7",
        imageKey = "img_futsal2",
        description = defaultDescriptionForSport("Futsal"),
        courtSize = "25 x 15 Meter"
    ),
    CourtModel(
        id = "futsal_4",
        sportType = "Futsal",
        name = "Lapangan 4",
        courtTag = "INDOOR COURT D",
        location = "Mampang, Jakarta Selatan",
        price = "Rp 65.000",
        rating = "4.6",
        imageKey = "img_futsal3",
        description = defaultDescriptionForSport("Futsal"),
        courtSize = "25 x 15 Meter"
    ),
    // Mini Soccer
    CourtModel(
        id = "mini_soccer_1",
        sportType = "Mini Soccer",
        name = "Lapangan 1",
        courtTag = "OUTDOOR TURF A",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 90.000",
        rating = "4.9",
        imageKey = "img_mini_soccer",
        description = defaultDescriptionForSport("Mini Soccer"),
        courtSize = "50 x 30 Meter"
    ),
    CourtModel(
        id = "mini_soccer_2",
        sportType = "Mini Soccer",
        name = "Lapangan 2",
        courtTag = "OUTDOOR TURF B",
        location = "Kebayoran Lama, Jakarta Selatan",
        price = "Rp 85.000",
        rating = "4.8",
        imageKey = "img_mini_soccer1",
        description = defaultDescriptionForSport("Mini Soccer"),
        courtSize = "50 x 30 Meter"
    ),
    CourtModel(
        id = "mini_soccer_3",
        sportType = "Mini Soccer",
        name = "Lapangan 3",
        courtTag = "OUTDOOR TURF C",
        location = "Setiabudi, Jakarta Selatan",
        price = "Rp 80.000",
        rating = "4.7",
        imageKey = "img_mini_soccer2",
        description = defaultDescriptionForSport("Mini Soccer"),
        courtSize = "50 x 30 Meter"
    ),
    CourtModel(
        id = "mini_soccer_4",
        sportType = "Mini Soccer",
        name = "Lapangan 4",
        courtTag = "OUTDOOR TURF D",
        location = "Mampang, Jakarta Selatan",
        price = "Rp 75.000",
        rating = "4.6",
        imageKey = "img_mini_soccer3",
        description = defaultDescriptionForSport("Mini Soccer"),
        courtSize = "50 x 30 Meter"
    ),
    // Padel
    CourtModel(
        id = "padel_1",
        sportType = "Padel",
        name = "Lapangan 1",
        courtTag = "PANORAMIC COURT 1",
        location = "Kebayoran Baru, Jakarta Selatan",
        price = "Rp 100.000",
        rating = "4.9",
        imageKey = "img_padel",
        description = defaultDescriptionForSport("Padel"),
        courtSize = "20 x 10 Meter"
    ),
    CourtModel(
        id = "padel_2",
        sportType = "Padel",
        name = "Lapangan 2",
        courtTag = "PANORAMIC COURT 2",
        location = "Kebayoran Lama, Jakarta Selatan",
        price = "Rp 95.000",
        rating = "4.8",
        imageKey = "img_padel2",
        description = defaultDescriptionForSport("Padel"),
        courtSize = "20 x 10 Meter"
    ),
    CourtModel(
        id = "padel_3",
        sportType = "Padel",
        name = "Lapangan 3",
        courtTag = "PANORAMIC COURT 3",
        location = "Setiabudi, Jakarta Selatan",
        price = "Rp 90.000",
        rating = "4.7",
        imageKey = "img_padel3",
        description = defaultDescriptionForSport("Padel"),
        courtSize = "20 x 10 Meter"
    ),
    CourtModel(
        id = "padel_4",
        sportType = "Padel",
        name = "Lapangan 4",
        courtTag = "PANORAMIC COURT 4",
        location = "Mampang, Jakarta Selatan",
        price = "Rp 85.000",
        rating = "4.6",
        imageKey = "img_padel4",
        description = defaultDescriptionForSport("Padel"),
        courtSize = "20 x 10 Meter"
    )
)
