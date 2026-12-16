package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AccountType
import com.example.data.model.AchievementProgress
import com.example.data.model.InventorySkin
import com.example.data.model.RouletteSpinLog
import com.example.data.model.UserProfile
import com.example.data.validation.NicknameValidationResult
import com.example.data.validation.NicknameValidator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.SecureRandom

class AccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val random = SecureRandom()
    private val idAlphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val skinIdRegex = Regex("^skin_[0-9]{2}$")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário não autenticado.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventorySkin>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/inventory"
        emitAll(
            db.collection("users").document(userId).collection("inventory")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            InventorySkin::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRouletteLogs(userId: String): Flow<List<RouletteSpinLog>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/roulette_logs"
        emitAll(
            db.collection("users").document(userId).collection("roulette_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            RouletteSpinLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<AchievementProgress>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/achievements"
        emitAll(
            db.collection("users").document(userId).collection("achievements")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            AchievementProgress::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun createProfileWithUniquePublicId(
        userId: String,
        rawNickname: String,
        accountType: AccountType,
    ): Result<UserProfile> {
        val nickname = rawNickname.trim()
        when (val validation = NicknameValidator.validate(nickname)) {
            is NicknameValidationResult.Invalid -> {
                return Result.failure(IllegalArgumentException(validation.message))
            }
            NicknameValidationResult.Valid -> Unit
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        if (uid != userId) {
            return Result.failure(IllegalStateException("Sessão alterada durante o cadastro."))
        }

        val defaultAvatar = "avatars/default/avatar_01_cavaleiro.png"
        val defaultSkin = "skin_01"

        var lastError: Exception? = null
        repeat(6) {
            val candidatePublicId = generateCandidatePublicId()
            try {
                val existingReservation = db.collection("public_ids")
                    .document(candidatePublicId)
                    .get()
                    .await()
                if (existingReservation.exists()) {
                    return@repeat
                }

                val batch = db.batch()
                val publicIdRef = db.collection("public_ids").document(candidatePublicId)
                val publicProfileRef = db.collection("public_profiles").document(uid)
                val userRef = db.collection("users").document(uid)

                batch.set(
                    publicIdRef,
                    mapOf(
                        "userId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    publicProfileRef,
                    mapOf(
                        "userId" to uid,
                        "nickname" to nickname,
                        "publicId" to candidatePublicId,
                        "accountType" to accountType.value,
                        "level" to 1L,
                        "equippedSkinId" to defaultSkin,
                        "avatarPath" to defaultAvatar,
                        "gamesPlayed" to 0L,
                        "wins" to 0L,
                        "onlineStatus" to "ONLINE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "nickname" to nickname,
                        "publicId" to candidatePublicId,
                        "accountType" to accountType.value,
                        "soundEnabled" to true,
                        "musicEnabled" to true,
                        "sfxVolume" to 1.0,
                        "musicVolume" to 0.7,
                        "vibrationEnabled" to true,
                        "notificationsEnabled" to false,
                        "level" to 1L,
                        "xp" to 0L,
                        "coins" to 300L,
                        "equippedSkinId" to defaultSkin,
                        "avatarPath" to defaultAvatar,
                        "gamesPlayed" to 0L,
                        "wins" to 0L,
                        "losses" to 0L,
                        "draws" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )

                batch.commit().await()

                return Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        nickname = nickname,
                        publicId = candidatePublicId,
                        accountType = accountType.value,
                        level = 1L,
                        xp = 0L,
                        coins = 300L,
                        equippedSkinId = defaultSkin,
                        avatarPath = defaultAvatar,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                handleFirestoreError(e, OperationType.CREATE, "users/$uid")
            }
        }

        return Result.failure(
            lastError ?: IllegalStateException("Não foi possível gerar um ID público único. Tente novamente.")
        )
    }

    suspend fun updateSettings(
        userId: String,
        soundEnabled: Boolean,
        musicEnabled: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
        vibrationEnabled: Boolean,
        notificationsEnabled: Boolean,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado diferente do proprietário." }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "soundEnabled" to soundEnabled,
                        "musicEnabled" to musicEnabled,
                        "sfxVolume" to sfxVolume.coerceIn(0f, 1f).toDouble(),
                        "musicVolume" to musicVolume.coerceIn(0f, 1f).toDouble(),
                        "vibrationEnabled" to vibrationEnabled,
                        "notificationsEnabled" to notificationsEnabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAvatarPath(
        userId: String,
        avatarPath: String,
    ): Result<Unit> {
        val trimmed = avatarPath.trim()
        if (trimmed.length !in 10..250) {
            return Result.failure(IllegalArgumentException("Caminho de avatar inválido."))
        }
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado diferente do proprietário." }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "avatarPath" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "avatarPath" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun equipSkin(
        userId: String,
        skinId: String,
    ): Result<Unit> {
        if (!skinIdRegex.matches(skinId)) {
            return Result.failure(IllegalArgumentException("Identificador de skin inválido."))
        }
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Usuário autenticado diferente do proprietário." }
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "equippedSkinId" to skinId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("public_profiles").document(uid),
                mapOf(
                    "equippedSkinId" to skinId,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAccountPermanently(
        userId: String,
        knownPublicId: String?,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Sessão expirada. Entre novamente para excluir a conta.")
            check(user.uid == userId) { "Identidade inconsistente para exclusão." }

            val userRef = db.collection("users").document(userId)
            val resolvedPublicId = knownPublicId?.takeIf { it.isNotBlank() }
                ?: userRef.get().await().getString("publicId")

            val refsToDelete = mutableListOf(
                userRef,
                db.collection("public_profiles").document(userId),
            )
            if (!resolvedPublicId.isNullOrBlank()) {
                refsToDelete.add(db.collection("public_ids").document(resolvedPublicId))
            }

            val subcollections = listOf(
                "inventory",
                "roulette_logs",
                "transactions",
                "achievements",
                "recent_opponents",
                "friends",
            )
            for (sub in subcollections) {
                val docs = userRef.collection(sub).get().await().documents
                docs.forEach { refsToDelete.add(it.reference) }
            }

            val outgoingRequests = db.collection("friend_requests")
                .whereEqualTo("fromUid", userId)
                .get()
                .await()
                .documents
            outgoingRequests.forEach { refsToDelete.add(it.reference) }

            val incomingRequests = db.collection("friend_requests")
                .whereEqualTo("toUid", userId)
                .get()
                .await()
                .documents
            incomingRequests.forEach { refsToDelete.add(it.reference) }

            // Commit deletes in batches of 400 (below Firestore 500 write limit)
            refsToDelete.distinctBy { it.path }.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun unwrapAndHandleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun generateCandidatePublicId(): String {
        val suffix = buildString(6) {
            repeat(6) {
                append(idAlphabet[random.nextInt(idAlphabet.length)])
            }
        }
        return "RC$suffix"
    }
}
