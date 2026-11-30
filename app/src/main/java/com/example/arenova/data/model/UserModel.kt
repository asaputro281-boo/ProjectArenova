package com.example.arenova.data.model

data class UserModel(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val photoUrl: String = "",
    val isBookingReminderEnabled: Boolean = true,
    val isPromoInfoEnabled: Boolean = false,
    val role: String = "member",
    val arenaPoints: Int = 250,
    val totalMatches: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "fullName" to fullName,
        "email" to email,
        "photoUrl" to photoUrl,
        "isBookingReminderEnabled" to isBookingReminderEnabled,
        "isPromoInfoEnabled" to isPromoInfoEnabled,
        "role" to role,
        "arenaPoints" to arenaPoints,
        "totalMatches" to totalMatches,
        "createdAt" to createdAt
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): UserModel {
            return UserModel(
                uid = map["uid"] as? String ?: "",
                fullName = map["fullName"] as? String ?: "",
                email = map["email"] as? String ?: "",
                photoUrl = map["photoUrl"] as? String ?: "",
                isBookingReminderEnabled = map["isBookingReminderEnabled"] as? Boolean ?: true,
                isPromoInfoEnabled = map["isPromoInfoEnabled"] as? Boolean ?: false,
                role = map["role"] as? String ?: "member",
                arenaPoints = (map["arenaPoints"] as? Number)?.toInt() ?: 250,
                totalMatches = (map["totalMatches"] as? Number)?.toInt() ?: 0,
                createdAt = (map["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
            )
        }
    }
}
