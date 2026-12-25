package com.example.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountVault
import com.example.data.DashboardProfile
import com.example.data.SanatanamNetworkClient
import com.example.data.SanatanamRepository
import com.example.util.NetworkBandwidthHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DashboardUiState(
    val isLoading: Boolean = false,
    val boundAccountKey: String = "",
    val profile: DashboardProfile = DashboardProfile(),
    val errorMessage: String? = null
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SanatanamRepository(application)
    private var lastFetchTimeMs: Long = 0L
    private var refreshJob: Job? = null
    private var activeBoundAccountKey: String = AccountVault.getActiveAccountKey(application)

    private val _uiState = MutableStateFlow(
        run {
            val cached = SanatanamNetworkClient.loadCachedProfile(application)
            DashboardUiState(
                isLoading = cached == null,
                boundAccountKey = activeBoundAccountKey,
                profile = cached ?: DashboardProfile()
            )
        }
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    /**
     * Immediately drops any in-flight refresh for the previous account and locks
     * DashboardUiState strictly onto [newProfile] / [accountKey].
     */
    fun resetAndSwitchToAccount(newProfile: DashboardProfile, accountKey: String) {
        refreshJob?.cancel()
        refreshJob = null
        lastFetchTimeMs = 0L
        activeBoundAccountKey = accountKey

        val isolatedWalletBal = SanatanamNetworkClient.loadCachedWallet(getApplication())?.balanceFormatted
        val effectiveProfile = newProfile.copy(
            inrWallet = isolatedWalletBal?.ifBlank { newProfile.inrWallet } ?: newProfile.inrWallet
        )
        _uiState.value = DashboardUiState(
            isLoading = !effectiveProfile.isServerSynced,
            boundAccountKey = accountKey,
            profile = effectiveProfile,
            errorMessage = null
        )
        refreshDashboard(showLoading = !effectiveProfile.isServerSynced)
    }

    fun seedAndRefresh(seedProfile: DashboardProfile?) {
        val currentActiveKey = AccountVault.getActiveAccountKey(getApplication())
        val seedKey = AccountVault.computeAccountKey(seedProfile)

        // If the active account in the vault switched, cancel old jobs and bind strictly to the new account
        if (currentActiveKey.isNotBlank() && !currentActiveKey.equals(activeBoundAccountKey, ignoreCase = true)) {
            val activeCached = repository.getCachedProfile()
            val target = if (seedProfile != null && seedKey.equals(currentActiveKey, ignoreCase = true)) {
                seedProfile
            } else {
                activeCached ?: seedProfile ?: DashboardProfile()
            }
            resetAndSwitchToAccount(target, currentActiveKey)
            return
        }

        val cached = repository.getCachedProfile()
        val cachedKey = AccountVault.computeAccountKey(cached)
        val cachedBelongsToActive = currentActiveKey.isBlank() || cachedKey.equals(currentActiveKey, ignoreCase = true)
        val seedBelongsToActive = seedProfile != null &&
            (currentActiveKey.isBlank() || seedKey.equals(currentActiveKey, ignoreCase = true))

        val cachedWalletBal = SanatanamNetworkClient.loadCachedWallet(getApplication())?.balanceFormatted
        val rawBest = when {
            seedBelongsToActive && cachedBelongsToActive && cached != null -> {
                if (cached.isServerSynced && !seedProfile.isServerSynced) {
                    cached.copy(inrWallet = seedProfile.inrWallet.ifBlank { cached.inrWallet })
                } else {
                    seedProfile
                }
            }
            seedBelongsToActive -> seedProfile
            cachedBelongsToActive -> cached
            else -> seedProfile ?: cached
        }
        val bestLocal = rawBest?.copy(
            inrWallet = cachedWalletBal?.ifBlank { rawBest.inrWallet } ?: rawBest.inrWallet
        )

        if (bestLocal != null) {
            activeBoundAccountKey = currentActiveKey.ifBlank { AccountVault.computeAccountKey(bestLocal) }
            _uiState.update {
                it.copy(
                    boundAccountKey = activeBoundAccountKey,
                    profile = bestLocal,
                    isLoading = false
                )
            }
        }

        val now = System.currentTimeMillis()
        val cooldownMs = NetworkBandwidthHelper.dashboardRefreshCooldownMs(getApplication())
        val showProgress = bestLocal == null || !bestLocal.isServerSynced
        if (bestLocal == null || !bestLocal.isServerSynced || (now - lastFetchTimeMs) > cooldownMs) {
            refreshDashboard(showLoading = showProgress)
        }
    }

    fun refreshDashboard(showLoading: Boolean = true) {
        val startEpoch = SanatanamNetworkClient.activeSessionEpoch.get()
        val startKey = AccountVault.getActiveAccountKey(getApplication())
        activeBoundAccountKey = startKey

        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            if (showLoading && !_uiState.value.profile.isServerSynced) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            val result = repository.fetchDashboard(
                expectedEpoch = startEpoch,
                expectedAccountKey = startKey
            )
            // Strict epoch & account key guard before applying response to UI
            val stillCurrent = SanatanamNetworkClient.activeSessionEpoch.get() == startEpoch &&
                (startKey.isBlank() || AccountVault.getActiveAccountKey(getApplication()).equals(startKey, ignoreCase = true))
            if (!stillCurrent) return@launch

            result.onSuccess { loaded ->
                lastFetchTimeMs = System.currentTimeMillis()
                AccountVault.snapshotActiveSession(getApplication())
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        boundAccountKey = startKey,
                        profile = loaded,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                if (err is CancellationException) return@onFailure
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
        refreshJob?.cancel()
        refreshJob = null
        viewModelScope.launch {
            val nextActive = repository.logout()
            activeBoundAccountKey = AccountVault.getActiveAccountKey(getApplication())
            lastFetchTimeMs = 0L
            onLoggedOut(nextActive)
        }
    }
}
