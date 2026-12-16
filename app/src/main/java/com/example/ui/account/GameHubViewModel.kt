package com.example.ui.account

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioManager
import com.example.audio.SfxEvent
import com.example.data.catalog.RoyalCatalog
import com.example.data.model.AchievementProgress
import com.example.data.model.FriendEntry
import com.example.data.model.FriendRequest
import com.example.data.model.InventorySkin
import com.example.data.model.PublicPlayerProfile
import com.example.data.model.RecentOpponent
import com.example.data.model.RouletteSpinLog
import com.example.data.model.UserProfile
import com.example.data.remote.RouletteSpinResult
import com.example.data.remote.ServerAuthorityClient
import com.example.data.remote.StorePurchaseResult
import com.example.data.repository.AccountRepository
import com.example.data.repository.SocialRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class GameHubViewModel(
    private val accountRepository: AccountRepository,
    private val socialRepository: SocialRepository,
    private val serverClient: ServerAuthorityClient,
    private val currentUserId: String,
) : ViewModel() {

    val inventory: StateFlow<List<InventorySkin>> =
        safeFlow(accountRepository.observeInventory(currentUserId), emptyList(), "inventory")

    val rouletteLogs: StateFlow<List<RouletteSpinLog>> =
        safeFlow(accountRepository.observeRouletteLogs(currentUserId), emptyList(), "roulette_logs")

    val achievements: StateFlow<List<AchievementProgress>> =
        safeFlow(accountRepository.observeAchievements(currentUserId), emptyList(), "achievements")

    val friends: StateFlow<List<FriendEntry>> =
        safeFlow(socialRepository.observeFriends(currentUserId), emptyList(), "friends")

    private var seenInitialFriendRequests = false
    private var knownIncomingRequestIds: Set<String> = emptySet()

    val incomingRequests: StateFlow<List<FriendRequest>> =
        safeFlow(
            socialRepository.observeIncomingRequests(currentUserId).onEach { requests ->
                val currentIds = requests.map { it.id }.toSet()
                if (seenInitialFriendRequests && (currentIds - knownIncomingRequestIds).isNotEmpty()) {
                    AudioManager.playSfx(SfxEvent.FRIEND_REQUEST)
                }
                seenInitialFriendRequests = true
                knownIncomingRequestIds = currentIds
            },
            emptyList(),
            "incoming_requests",
        )

    val outgoingRequests: StateFlow<List<FriendRequest>> =
        safeFlow(socialRepository.observeOutgoingRequests(currentUserId), emptyList(), "outgoing_requests")

    val recentOpponents: StateFlow<List<RecentOpponent>> =
        safeFlow(socialRepository.observeRecentOpponents(currentUserId), emptyList(), "recent_opponents")

    private val _searchResults = MutableStateFlow<List<PublicPlayerProfile>>(emptyList())
    val searchResults: StateFlow<List<PublicPlayerProfile>> = _searchResults.asStateFlow()

    private val _isSearching = MutableStateFlow(false)
    val isSearching: StateFlow<Boolean> = _isSearching.asStateFlow()

    private val _inspectedPlayer = MutableStateFlow<PublicPlayerProfile?>(null)
    val inspectedPlayer: StateFlow<PublicPlayerProfile?> = _inspectedPlayer.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _lastRouletteResult = MutableStateFlow<RouletteSpinResult?>(null)
    val lastRouletteResult: StateFlow<RouletteSpinResult?> = _lastRouletteResult.asStateFlow()

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun clearLastRouletteResult() {
        _lastRouletteResult.value = null
    }

    fun clearInspectedPlayer() {
        _inspectedPlayer.value = null
    }

    fun equipSkin(skinId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = accountRepository.equipSkin(currentUserId, skinId)
            _isBusy.value = false
            result.onSuccess {
                AudioManager.playSfx(SfxEvent.VAULT_EQUIP)
                _feedbackMessage.value = "Skin equipada com sucesso."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Não foi possível equipar esta skin."
            }
        }
    }

    fun selectDefaultAvatar(avatarPath: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = accountRepository.updateAvatarPath(currentUserId, avatarPath)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Avatar atualizado."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Falha ao atualizar avatar."
            }
        }
    }

    fun searchPlayers(query: String) {
        viewModelScope.launch {
            _isSearching.value = true
            _feedbackMessage.value = null
            val result = socialRepository.searchPlayers(query)
            _isSearching.value = false
            result.onSuccess { list ->
                _searchResults.value = list
                if (list.isEmpty()) {
                    _feedbackMessage.value = "Nenhum jogador encontrado para \"$query\"."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao buscar jogadores."
            }
        }
    }

    fun inspectPublicPlayer(targetUid: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = socialRepository.fetchPublicProfile(targetUid)
            _isBusy.value = false
            result.onSuccess { profile ->
                if (profile != null) {
                    _inspectedPlayer.value = profile
                } else {
                    _feedbackMessage.value = "Perfil público não encontrado."
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Falha ao carregar perfil."
            }
        }
    }

    fun sendFriendRequest(myProfile: UserProfile, target: PublicPlayerProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = socialRepository.sendFriendRequest(myProfile, target)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "Solicitação enviada para ${target.nickname}."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao enviar solicitação."
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest, myProfile: UserProfile) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = socialRepository.acceptFriendRequest(request, myProfile)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "${request.fromNickname} adicionado aos seus amigos."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao aceitar solicitação."
            }
        }
    }

    fun declineFriendRequest(requestId: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = socialRepository.declineFriendRequest(requestId)
            _isBusy.value = false
            result.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao recusar solicitação."
            }
        }
    }

    fun removeFriend(friendUid: String, friendNickname: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = socialRepository.removeFriend(currentUserId, friendUid)
            _isBusy.value = false
            result.onSuccess {
                _feedbackMessage.value = "$friendNickname removido da lista de amigos."
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Erro ao remover amigo."
            }
        }
    }

    fun purchaseStoreOffer(offerId: String, onSuccess: (StorePurchaseResult) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val requestId = UUID.randomUUID().toString()
            val result = serverClient.purchaseStoreOffer(offerId = offerId, requestId = requestId)
            _isBusy.value = false
            result.onSuccess { purchased ->
                AudioManager.playSfx(SfxEvent.COINS_SPEND)
                AudioManager.playSfx(SfxEvent.VAULT_EQUIP)
                _feedbackMessage.value = "Compra confirmada pelo servidor! Item desbloqueado no Cofre."
                onSuccess(purchased)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Não foi possível concluir a compra."
            }
        }
    }

    fun spinRoulette(onResult: (RouletteSpinResult) -> Unit = {}) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            AudioManager.playSfx(SfxEvent.COINS_SPEND)
            AudioManager.playSfx(SfxEvent.ROULETTE_SPIN)
            val requestId = UUID.randomUUID().toString()
            val result = serverClient.spinRoulette(requestId = requestId)
            _isBusy.value = false
            result.onSuccess { spin ->
                val rarity = if (spin.skinId.isNotBlank() && !spin.convertedDuplicate) {
                    RoyalCatalog.findSkin(spin.skinId).rarity
                } else {
                    null
                }
                AudioManager.onRouletteReward(rarity = rarity, coinsGranted = spin.coinsGranted)
                _lastRouletteResult.value = spin
                onResult(spin)
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Não foi possível girar a roleta."
            }
        }
    }

    private fun <T> safeFlow(
        source: Flow<T>,
        fallback: T,
        label: String,
    ): StateFlow<T> {
        return source
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                _feedbackMessage.value = rootError.localizedMessage ?: "Erro ao carregar $label."
                emit(fallback)
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = fallback,
            )
    }

    private companion object {
        const val TAG = "GameHubVM"
    }
}
