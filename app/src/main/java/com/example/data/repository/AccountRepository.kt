package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AccountType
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
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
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
                        "vibrationEnabled" to true,
                        "notificationsEnabled" to false,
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

    suspend fun deleteAccountPermanently(
        userId: String,
        knownPublicId: String?,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val user = auth.currentUser
                ?: throw IllegalStateException("Sessão expirada. Entre novamente para excluir a conta.")
            check(user.uid == userId) { "Identidade inconsistente para exclusão." }

            val resolvedPublicId = knownPublicId?.takeIf { it.isNotBlank() }
                ?: db.collection("users").document(userId).get().await().getString("publicId")

            val batch = db.batch()
            batch.delete(db.collection("users").document(userId))
            batch.delete(db.collection("public_profiles").document(userId))
            if (!resolvedPublicId.isNullOrBlank()) {
                batch.delete(db.collection("public_ids").document(resolvedPublicId))
            }
            batch.commit().await()

            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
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
