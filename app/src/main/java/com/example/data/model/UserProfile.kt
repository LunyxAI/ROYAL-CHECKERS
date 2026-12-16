package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AccountType(val value: String) {
    GOOGLE("GOOGLE"),
    GUEST("GUEST");

    companion object {
        fun fromRaw(raw: String?): AccountType {
            return entries.firstOrNull { it.value == raw } ?: GOOGLE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val publicId: String = "",
    val accountType: String = AccountType.GOOGLE.value,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Double = 1.0,
    val musicVolume: Double = 0.7,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val level: Long = 1L,
    val xp: Long = 0L,
    val coins: Long = 300L,
    val equippedSkinId: String = "skin_01",
    val avatarPath: String = "avatars/default/avatar_01_cavaleiro.png",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedAccountType(): AccountType = AccountType.fromRaw(accountType)
    fun winRatePercent(): Int = if (gamesPlayed <= 0L) 0 else ((wins * 100L) / gamesPlayed).toInt()
}

@Keep
@IgnoreExtraProperties
data class PublicPlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val publicId: String = "",
    val accountType: String = AccountType.GOOGLE.value,
    val level: Long = 1L,
    val equippedSkinId: String = "skin_01",
    val avatarPath: String = "avatars/default/avatar_01_cavaleiro.png",
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val onlineStatus: String = "ONLINE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
