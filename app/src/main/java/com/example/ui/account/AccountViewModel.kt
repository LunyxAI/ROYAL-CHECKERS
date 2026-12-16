package com.example.ui.account

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountType
import com.example.data.model.UserProfile
import com.example.data.repository.AccountRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data object NeedsOnboarding : ProfileUiState
    data class Ready(val profile: UserProfile) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

class AccountViewModel(
    private val repository: AccountRepository,
    private val currentUserId: String,
) : ViewModel() {

    val profileState: StateFlow<ProfileUiState> = repository.observeUserProfile(currentUserId)
        .map { profile ->
            if (profile == null) ProfileUiState.NeedsOnboarding
            else ProfileUiState.Ready(profile)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(ProfileUiState.Error(rootError.localizedMessage ?: "Falha ao carregar perfil do jogador."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ProfileUiState.Loading,
        )

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    fun clearActionError() {
        _actionError.value = null
    }

    fun submitNickname(nickname: String, accountType: AccountType) {
        if (_isSavingProfile.value) return
        viewModelScope.launch {
            _isSavingProfile.value = true
            _actionError.value = null
            val result = repository.createProfileWithUniquePublicId(
                userId = currentUserId,
                rawNickname = nickname,
                accountType = accountType,
            )
            _isSavingProfile.value = false
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Erro ao salvar nickname."
            }
        }
    }

    fun updateSettings(
        soundEnabled: Boolean,
        musicEnabled: Boolean,
        sfxVolume: Float,
        musicVolume: Float,
        vibrationEnabled: Boolean,
        notificationsEnabled: Boolean,
    ) {
        viewModelScope.launch {
            val result = repository.updateSettings(
                userId = currentUserId,
                soundEnabled = soundEnabled,
                musicEnabled = musicEnabled,
                sfxVolume = sfxVolume,
                musicVolume = musicVolume,
                vibrationEnabled = vibrationEnabled,
                notificationsEnabled = notificationsEnabled,
            )
            result.onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Não foi possível salvar suas preferências."
            }
        }
    }

    suspend fun deleteAccountPermanently(knownPublicId: String?): Result<Unit> {
        return repository.deleteAccountPermanently(currentUserId, knownPublicId)
    }

    private companion object {
        const val TAG = "AccountVM"
    }
}
