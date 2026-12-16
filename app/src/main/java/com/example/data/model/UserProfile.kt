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
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = false,
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun resolvedAccountType(): AccountType = AccountType.fromRaw(accountType)
}

@Keep
@IgnoreExtraProperties
data class PublicPlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nickname: String = "",
    val publicId: String = "",
    val accountType: String = AccountType.GOOGLE.value,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
