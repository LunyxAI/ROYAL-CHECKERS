package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class InventorySkin(
    @DocumentId val skinId: String = "",
    val source: String = "STARTER",
    @ServerTimestamp val unlockedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendEntry(
    @DocumentId val friendUid: String = "",
    val nickname: String = "",
    val publicId: String = "",
    val level: Long = 1L,
    val equippedSkinId: String = "skin_01",
    val avatarPath: String = "avatars/default/avatar_01_cavaleiro.png",
    val onlineStatus: String = "OFFLINE",
    @ServerTimestamp val addedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FriendRequest(
    @DocumentId val id: String = "",
    val fromUid: String = "",
    val fromNickname: String = "",
    val fromPublicId: String = "",
    val fromLevel: Long = 1L,
    val toUid: String = "",
    val toNickname: String = "",
    val toPublicId: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RecentOpponent(
    @DocumentId val opponentUid: String = "",
    val nickname: String = "",
    val publicId: String = "",
    val level: Long = 1L,
    val result: String = "WIN",
    @ServerTimestamp val playedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RouletteSpinLog(
    @DocumentId val requestId: String = "",
    val rewardType: String = "COINS",
    val rewardLabel: String = "",
    val coinsGranted: Long = 0L,
    val skinId: String = "",
    val convertedDuplicate: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AchievementProgress(
    @DocumentId val achievementId: String = "",
    val unlocked: Boolean = false,
    val progress: Long = 0L,
    val target: Long = 1L,
    @ServerTimestamp val unlockedAt: Timestamp? = null,
)
