package com.example.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountVault
import com.example.data.DashboardProfile
import com.example.data.SanatanamNetworkClient
import com.example.data.SanatanamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = false,
    val profile: DashboardProfile = DashboardProfile(),
    val errorMessage: String? = null
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SanatanamRepository(application)
    private var lastFetchTimeMs: Long = 0L

    private val _uiState = MutableStateFlow(
        run {
            val cached = SanatanamNetworkClient.loadCachedProfile(application)
            DashboardUiState(
                isLoading = cached == null,
                profile = cached ?: DashboardProfile()
            )
        }
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    fun seedAndRefresh(seedProfile: DashboardProfile?) {
        val cached = repository.getCachedProfile()
        val cachedWalletBal = SanatanamNetworkClient.loadCachedWallet(getApplication())?.balanceFormatted
        val rawBest = when {
            seedProfile != null && cached != null -> {
                if (cached.isServerSynced && !seedProfile.isServerSynced) {
                    cached.copy(inrWallet = seedProfile.inrWallet.ifBlank { cached.inrWallet })
                } else {
                    seedProfile
                }
            }
            seedProfile != null -> seedProfile
            else -> cached
        }
        val bestLocal = rawBest?.copy(
            inrWallet = cachedWalletBal?.ifBlank { rawBest.inrWallet } ?: rawBest.inrWallet
        )

        if (bestLocal != null) {
            _uiState.update { it.copy(profile = bestLocal, isLoading = false) }
        }

        val now = System.currentTimeMillis()
        val showProgress = bestLocal == null || !bestLocal.isServerSynced
        if (bestLocal == null || !bestLocal.isServerSynced || (now - lastFetchTimeMs) > 8_000L) {
            refreshDashboard(showLoading = showProgress)
        }
    }

    fun refreshDashboard(showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading && !_uiState.value.profile.isServerSynced) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            val result = repository.fetchDashboard()
            result.onSuccess { loaded ->
                lastFetchTimeMs = System.currentTimeMillis()
                AccountVault.snapshotActiveSession(getApplication())
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        profile = loaded,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage
                    )
                }
            }
        }
    }

    fun logout(onLoggedOut: (DashboardProfile?) -> Unit) {
        viewModelScope.launch {
            val nextActive = repository.logout()
            onLoggedOut(nextActive)
        }
    }
}
