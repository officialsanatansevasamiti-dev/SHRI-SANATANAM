package com.example.ui.wallet

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.InrWalletData
import com.example.data.InrWalletRepository
import com.example.data.PortalUrls
import com.example.data.WalletTransaction
import com.example.data.WalletTxKind
import com.example.data.WalletTxStatus
import com.example.ui.onboarding.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class WalletActionPanel {
    NONE,
    ADD_MONEY,
    WITHDRAW
}

data class InrWalletUiState(
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val wallet: InrWalletData = InrWalletData(),
    val activePanel: WalletActionPanel = WalletActionPanel.NONE,
    val addStep: Int = 1,
    val addAmount: String = "",
    val addBankingName: String = "",
    val addTransactionId: String = "",
    val agreeAdd: Boolean = false,
    val wdAmount: String = "",
    val wdBankingName: String = "",
    val wdMobileOrUpi: String = "",
    val agreeWd: Boolean = false,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false
)

class InrWalletViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = InrWalletRepository(application)

    private val _uiState = MutableStateFlow(InrWalletUiState())
    val uiState: StateFlow<InrWalletUiState> = _uiState.asStateFlow()

    fun loadWallet(seedBalance: String = "0.00") {
        viewModelScope.launch {
            val seedNum = InrWalletRepository.parseAmount(seedBalance)
            _uiState.update { current ->
                current.copy(
                    isLoading = true,
                    wallet = if (current.wallet.transactions.isEmpty() && current.wallet.balanceAmount == 0.0) {
                        current.wallet.copy(
                            balanceAmount = seedNum,
                            balanceFormatted = InrWalletRepository.formatMoney(seedNum)
                        )
                    } else {
                        current.wallet
                    }
                )
            }
            val result = repository.fetchWallet(seedBalance)
            result.onSuccess { loaded ->
                _uiState.update { it.copy(isLoading = false, wallet = loaded) }
            }.onFailure {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun toggleAddMoneyPanel() {
        _uiState.update { current ->
            val next = if (current.activePanel == WalletActionPanel.ADD_MONEY) {
                WalletActionPanel.NONE
            } else {
                WalletActionPanel.ADD_MONEY
            }
            current.copy(
                activePanel = next,
                addStep = 1,
                bannerMessage = null,
                bannerIsError = false
            )
        }
    }

    fun toggleWithdrawPanel() {
        _uiState.update { current ->
            val next = if (current.activePanel == WalletActionPanel.WITHDRAW) {
                WalletActionPanel.NONE
            } else {
                WalletActionPanel.WITHDRAW
            }
            current.copy(
                activePanel = next,
                bannerMessage = null,
                bannerIsError = false
            )
        }
    }

    fun onAddAmountChange(value: String) {
        _uiState.update { it.copy(addAmount = sanitizeDecimalInput(value), bannerMessage = null) }
    }

    fun onAddBankingNameChange(value: String) {
        _uiState.update { it.copy(addBankingName = value, bannerMessage = null) }
    }

    fun onAddTransactionIdChange(value: String) {
        _uiState.update { it.copy(addTransactionId = value, bannerMessage = null) }
    }

    fun onAgreeAddChange(checked: Boolean) {
        _uiState.update { it.copy(agreeAdd = checked, bannerMessage = null) }
    }

    fun proceedToAddStep2(language: AppLanguage) {
        val strings = InrWalletStrings.forLanguage(language)
        val state = _uiState.value
        val amt = state.addAmount.toDoubleOrNull()
        if (amt == null || amt < 1.0) {
            _uiState.update { it.copy(bannerMessage = strings.errInvalidAmountMin1, bannerIsError = true) }
            return
        }
        if (state.addBankingName.trim().isEmpty()) {
            _uiState.update { it.copy(bannerMessage = strings.errBankingNameRequired, bannerIsError = true) }
            return
        }
        _uiState.update {
            it.copy(
                addStep = 2,
                addAmount = InrWalletRepository.formatMoney(amt),
                bannerMessage = null,
                bannerIsError = false
            )
        }
    }

    fun goToAddStep(step: Int) {
        _uiState.update { it.copy(addStep = step.coerceIn(1, 3), bannerMessage = null, bannerIsError = false) }
    }

    fun submitAddMoney(language: AppLanguage, onBalanceUpdated: (String) -> Unit) {
        val strings = InrWalletStrings.forLanguage(language)
        val state = _uiState.value
        val amt = state.addAmount.toDoubleOrNull()
        if (amt == null || amt < 1.0) {
            _uiState.update { it.copy(bannerMessage = strings.errInvalidAmountMin1, bannerIsError = true) }
            return
        }
        if (state.addBankingName.trim().isEmpty()) {
            _uiState.update { it.copy(bannerMessage = strings.errBankingNameRequired, bannerIsError = true) }
            return
        }
        if (state.addTransactionId.trim().length < 3) {
            _uiState.update { it.copy(bannerMessage = strings.errTxIdRequired, bannerIsError = true) }
            return
        }
        if (!state.agreeAdd) {
            _uiState.update { it.copy(bannerMessage = strings.errAgreeAddRequired, bannerIsError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, bannerMessage = null) }
            val result = repository.submitAddMoney(
                amount = amt,
                bankingName = state.addBankingName,
                transactionId = state.addTransactionId,
                agreed = state.agreeAdd,
                isHindi = language == AppLanguage.HI
            )
            if (result.ok) {
                val refreshed = repository.fetchWallet(_uiState.value.wallet.balanceFormatted).getOrNull()
                    ?: result.updatedWallet
                    ?: _uiState.value.wallet

                val formattedAmt = InrWalletRepository.formatMoney(amt)
                val txIdClean = state.addTransactionId.trim()
                val finalTransactions = if (refreshed.transactions.any { it.txId.equals(txIdClean, ignoreCase = true) }) {
                    refreshed.transactions
                } else {
                    listOf(
                        WalletTransaction(
                            txId = txIdClean,
                            isCredit = true,
                            amountFormatted = formattedAmt,
                            kind = WalletTxKind.ADD_MONEY,
                            status = WalletTxStatus.PENDING,
                            receiptUrl = PortalUrls.txReceiptUrl(txIdClean)
                        )
                    ) + refreshed.transactions
                }

                val updatedWallet = refreshed.copy(transactions = finalTransactions)
                onBalanceUpdated(updatedWallet.balanceFormatted)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        wallet = updatedWallet,
                        activePanel = WalletActionPanel.NONE,
                        addStep = 1,
                        addAmount = "",
                        addBankingName = "",
                        addTransactionId = "",
                        agreeAdd = false,
                        bannerMessage = result.message,
                        bannerIsError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = result.message,
                        bannerIsError = true
                    )
                }
            }
        }
    }

    fun onWdAmountChange(value: String) {
        _uiState.update { it.copy(wdAmount = sanitizeDecimalInput(value), bannerMessage = null) }
    }

    fun onWdBankingNameChange(value: String) {
        _uiState.update { it.copy(wdBankingName = value, bannerMessage = null) }
    }

    fun onWdMobileOrUpiChange(value: String) {
        _uiState.update { it.copy(wdMobileOrUpi = value, bannerMessage = null) }
    }

    fun onAgreeWdChange(checked: Boolean) {
        _uiState.update { it.copy(agreeWd = checked, bannerMessage = null) }
    }

    fun submitWithdrawMoney(language: AppLanguage, onBalanceUpdated: (String) -> Unit) {
        val strings = InrWalletStrings.forLanguage(language)
        val state = _uiState.value
        val amt = state.wdAmount.toDoubleOrNull()
        val available = state.wallet.balanceAmount
        if (amt == null || amt < 1.0) {
            _uiState.update { it.copy(bannerMessage = strings.errInvalidAmountMin1, bannerIsError = true) }
            return
        }
        if (amt > available) {
            _uiState.update {
                it.copy(
                    bannerMessage = strings.errWithdrawExceedsBalance(state.wallet.balanceFormatted),
                    bannerIsError = true
                )
            }
            return
        }
        if (state.wdBankingName.trim().isEmpty()) {
            _uiState.update { it.copy(bannerMessage = strings.errBankingNameRequired, bannerIsError = true) }
            return
        }
        if (state.wdMobileOrUpi.trim().length < 3) {
            _uiState.update { it.copy(bannerMessage = strings.errMobileOrUpiRequired, bannerIsError = true) }
            return
        }
        if (!state.agreeWd) {
            _uiState.update { it.copy(bannerMessage = strings.errAgreeWithdrawRequired, bannerIsError = true) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, bannerMessage = null) }
            val result = repository.submitWithdrawMoney(
                amount = amt,
                bankingName = state.wdBankingName,
                mobileOrUpi = state.wdMobileOrUpi,
                agreed = state.agreeWd,
                isHindi = language == AppLanguage.HI
            )
            if (result.ok) {
                val refreshed = repository.fetchWallet(_uiState.value.wallet.balanceFormatted).getOrNull()
                    ?: result.updatedWallet
                    ?: _uiState.value.wallet

                val formattedAmt = InrWalletRepository.formatMoney(amt)
                val updatedWallet = if (refreshed.transactions.size > _uiState.value.wallet.transactions.size) {
                    refreshed
                } else {
                    val syntheticId = "WD-${System.currentTimeMillis()}"
                    refreshed.copy(
                        transactions = listOf(
                            WalletTransaction(
                                txId = syntheticId,
                                isCredit = false,
                                amountFormatted = formattedAmt,
                                kind = WalletTxKind.WITHDRAW_UPI,
                                status = WalletTxStatus.PENDING,
                                receiptUrl = PortalUrls.INR_WALLET
                            )
                        ) + refreshed.transactions
                    )
                }

                onBalanceUpdated(updatedWallet.balanceFormatted)
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        wallet = updatedWallet,
                        activePanel = WalletActionPanel.NONE,
                        wdAmount = "",
                        wdBankingName = "",
                        wdMobileOrUpi = "",
                        agreeWd = false,
                        bannerMessage = result.message,
                        bannerIsError = false
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        bannerMessage = result.message,
                        bannerIsError = true
                    )
                }
            }
        }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerMessage = null, bannerIsError = false) }
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var dotSeen = false
        for (ch in raw) {
            if (ch.isDigit()) {
                sb.append(ch)
            } else if (ch == '.' && !dotSeen) {
                dotSeen = true
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
