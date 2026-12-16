package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.PublicPlayerProfile
import com.example.data.model.RecentOpponent
import com.example.data.model.UserProfile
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

class SocialRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private val publicIdRegex = Regex("^RC[A-Z0-9]{6}$")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Usuário não autenticado.")
    }

    fun observeFriends(userId: String): Flow<List<FriendEntry>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/friends"
        emitAll(
            db.collection("users").document(userId).collection("friends")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FriendEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.sortedBy { it.nickname.lowercase() }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeIncomingRequests(userId: String): Flow<List<FriendRequest>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "friend_requests"
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("toUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FriendRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.filter { it.status == "PENDING" }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeOutgoingRequests(userId: String): Flow<List<FriendRequest>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "friend_requests"
        emitAll(
            db.collection("friend_requests")
                .whereEqualTo("fromUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            FriendRequest::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }.filter { it.status == "PENDING" }
                }
                .catch { error ->
                    unwrapAndHandleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRecentOpponents(userId: String): Flow<List<RecentOpponent>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/recent_opponents"
        emitAll(
            db.collection("users").document(userId).collection("recent_opponents")
                .orderBy("playedAt", Query.Direction.DESCENDING)
                .limit(20)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(
                            RecentOpponent::class.java,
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

    suspend fun searchPlayers(rawQuery: String): Result<List<PublicPlayerProfile>> {
        val query = rawQuery.trim()
        if (query.length < 2) {
            return Result.failure(IllegalArgumentException("Digite ao menos 2 caracteres ou o ID completo (ex: RC8K2M4P)."))
        }
        return try {
            val uid = requireUserId()
            val upper = query.uppercase()
            if (publicIdRegex.matches(upper)) {
                val idSnap = db.collection("public_ids").document(upper).get().await()
                val targetUid = idSnap.getString("userId")
                if (targetUid.isNullOrBlank() || targetUid == uid) {
                    return Result.success(emptyList())
                }
                val profileSnap = db.collection("public_profiles").document(targetUid).get().await()
                val profile = profileSnap.toObject(
                    PublicPlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                return Result.success(listOfNotNull(profile))
            }

            val querySnap = db.collection("public_profiles")
                .orderBy("nickname")
                .startAt(query)
                .endAt("$query\uf8ff")
                .limit(10)
                .get()
                .await()

            val results = querySnap.documents.mapNotNull { doc ->
                doc.toObject(
                    PublicPlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }.filter { it.userId != uid }

            Result.success(results)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "public_profiles")
            Result.failure(e)
        }
    }

    suspend fun fetchPublicProfile(targetUid: String): Result<PublicPlayerProfile?> {
        return try {
            requireUserId()
            val snap = db.collection("public_profiles").document(targetUid).get().await()
            val profile = if (snap.exists()) {
                snap.toObject(
                    PublicPlayerProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "public_profiles/$targetUid")
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(
        myProfile: UserProfile,
        target: PublicPlayerProfile,
    ): Result<Unit> {
        val requestId = "${myProfile.userId}_${target.userId}"
        return try {
            val uid = requireUserId()
            check(uid == myProfile.userId) { "Usuário autenticado inconsistente." }
            if (uid == target.userId) {
                return Result.failure(IllegalArgumentException("Você não pode adicionar a si mesmo."))
            }

            val existingFriend = db.collection("users").document(uid)
                .collection("friends").document(target.userId)
                .get()
                .await()
            if (existingFriend.exists()) {
                return Result.failure(IllegalStateException("Esse jogador já está na sua lista de amigos."))
            }

            val existingReverse = db.collection("friend_requests")
                .document("${target.userId}_${uid}")
                .get()
                .await()
            if (existingReverse.exists() && existingReverse.getString("status") == "PENDING") {
                return Result.failure(IllegalStateException("Esse jogador já enviou uma solicitação para você. Veja na aba Solicitações."))
            }

            val reqRef = db.collection("friend_requests").document(requestId)
            val existingSame = reqRef.get().await()
            if (existingSame.exists()) {
                if (existingSame.getString("status") == "PENDING") {
                    return Result.failure(IllegalStateException("Você já enviou uma solicitação pendente para ${target.nickname}."))
                } else {
                    reqRef.delete().await()
                }
            }

            reqRef.set(
                mapOf(
                    "fromUid" to uid,
                    "fromNickname" to myProfile.nickname,
                    "fromPublicId" to myProfile.publicId,
                    "fromLevel" to myProfile.level.coerceAtLeast(1L),
                    "toUid" to target.userId,
                    "toNickname" to target.nickname,
                    "toPublicId" to target.publicId,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(
        request: FriendRequest,
        myProfile: UserProfile,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == myProfile.userId && request.toUid == uid) {
                "Apenas o destinatário pode aceitar a solicitação."
            }

            val senderSnap = db.collection("public_profiles").document(request.fromUid).get().await()
            val senderProfile = senderSnap.toObject(
                PublicPlayerProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )

            val senderAvatar = senderProfile?.avatarPath ?: "avatars/default/avatar_01_cavaleiro.png"
            val senderSkin = senderProfile?.equippedSkinId ?: "skin_01"
            val senderLevel = (senderProfile?.level ?: request.fromLevel).coerceAtLeast(1L)
            val senderStatus = senderProfile?.onlineStatus ?: "OFFLINE"

            val myFriendRef = db.collection("users").document(uid)
                .collection("friends").document(request.fromUid)
            val theirFriendRef = db.collection("users").document(request.fromUid)
                .collection("friends").document(uid)

            val myFriendExists = myFriendRef.get().await().exists()
            val theirFriendExists = theirFriendRef.get().await().exists()

            val batch = db.batch()
            batch.update(
                db.collection("friend_requests").document(request.id),
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (!myFriendExists) {
                batch.set(
                    myFriendRef,
                    mapOf(
                        "nickname" to (senderProfile?.nickname ?: request.fromNickname),
                        "publicId" to (senderProfile?.publicId ?: request.fromPublicId),
                        "level" to senderLevel,
                        "equippedSkinId" to senderSkin,
                        "avatarPath" to senderAvatar,
                        "onlineStatus" to senderStatus,
                        "addedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            if (!theirFriendExists) {
                batch.set(
                    theirFriendRef,
                    mapOf(
                        "nickname" to myProfile.nickname,
                        "publicId" to myProfile.publicId,
                        "level" to myProfile.level.coerceAtLeast(1L),
                        "equippedSkinId" to myProfile.equippedSkinId,
                        "avatarPath" to myProfile.avatarPath,
                        "onlineStatus" to "ONLINE",
                        "addedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/${request.id}")
            Result.failure(e)
        }
    }

    suspend fun declineFriendRequest(requestId: String): Result<Unit> {
        return try {
            requireUserId()
            db.collection("friend_requests").document(requestId)
                .update(
                    mapOf(
                        "status" to "DECLINED",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "friend_requests/$requestId")
            Result.failure(e)
        }
    }

    suspend fun removeFriend(myUid: String, friendUid: String): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(uid == myUid) { "Usuário autenticado inconsistente." }
            val batch = db.batch()
            batch.delete(db.collection("users").document(uid).collection("friends").document(friendUid))
            batch.delete(db.collection("users").document(friendUid).collection("friends").document(uid))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$myUid/friends/$friendUid")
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
}
