package com.example.ui.wallet

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper

@Composable
fun InrWalletScreen(
    language: AppLanguage,
    seedBalance: String,
    onBalanceUpdated: (String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    walletViewModel: InrWalletViewModel = viewModel()
) {
    BackHandler {
        onBackClick()
    }

    val uiState by walletViewModel.uiState.collectAsStateWithLifecycle()
    val strings = InrWalletStrings.forLanguage(language)
    val context = LocalContext.current

    val filteredTransactions = remember(uiState.wallet.transactions, uiState.selectedFilter) {
        InrWalletViewModel.filterTransactions(uiState.wallet.transactions, uiState.selectedFilter)
    }

    LaunchedEffect(Unit) {
        walletViewModel.loadWallet(seedBalance)
    }

    LaunchedEffect(uiState.wallet.balanceFormatted, uiState.isLoading) {
        if (!uiState.isLoading) {
            onBalanceUpdated(uiState.wallet.balanceFormatted)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(WalletBgCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("inr_wallet_screen_root"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (uiState.isLoading && uiState.wallet.transactions.isEmpty() && uiState.wallet.balanceAmount == 0.0) {
            LinearProgressIndicator(
                color = WalletCardRedStart,
                trackColor = WalletGoldBorder,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1) Live Wallet Card
            LiveWalletHeroCard(
                wallet = uiState.wallet,
                strings = strings,
                activePanel = uiState.activePanel,
                onAddMoneyClick = { walletViewModel.toggleAddMoneyPanel() },
                onWithdrawMoneyClick = { walletViewModel.toggleWithdrawPanel() }
            )

            // Transparent Purpose & Policy Clarification Card
            WalletPurposeNoticeCard(strings = strings)

            // Inline Feedback Banner (Success / Validation Error)
            uiState.bannerMessage?.let { msg ->
                WalletBannerAlert(
                    message = msg,
                    isError = uiState.bannerIsError,
                    onDismiss = { walletViewModel.dismissBanner() }
                )
            }

            // 2) Add Money 3-Step Panel
            AnimatedVisibility(visible = uiState.activePanel == WalletActionPanel.ADD_MONEY) {
                AddMoneyPanel(
                    uiState = uiState,
                    strings = strings,
                    onAmountChange = walletViewModel::onAddAmountChange,
                    onBankingNameChange = walletViewModel::onAddBankingNameChange,
                    onProceedToPay = { walletViewModel.proceedToAddStep2(language) },
                    onStepChange = walletViewModel::goToAddStep,
                    onTransactionIdChange = walletViewModel::onAddTransactionIdChange,
                    onAgreeChange = walletViewModel::onAgreeAddChange,
                    onSubmitAddMoney = {
                        walletViewModel.submitAddMoney(language, onBalanceUpdated)
                    }
                )
            }

            // 3) Withdraw Money Request Panel
            AnimatedVisibility(visible = uiState.activePanel == WalletActionPanel.WITHDRAW) {
                WithdrawMoneyPanel(
                    uiState = uiState,
                    strings = strings,
                    onAmountChange = walletViewModel::onWdAmountChange,
                    onBankingNameChange = walletViewModel::onWdBankingNameChange,
                    onMobileOrUpiChange = walletViewModel::onWdMobileOrUpiChange,
                    onAgreeChange = walletViewModel::onAgreeWdChange,
                    onSubmitWithdraw = {
                        walletViewModel.submitWithdrawMoney(language, onBalanceUpdated)
                    }
                )
            }

            // 4) Transaction History Header + Instant Filter Chips
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.txHistoryTitle,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 19.sp,
                        color = WalletInkDark
                    )
                )
                IconButton(
                    onClick = {
                        walletViewModel.loadWallet(
                            seedBalance = uiState.wallet.balanceFormatted,
                            showLoading = true
                        )
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("wallet_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh",
                        tint = WalletCardRedStart
                    )
                }
            }

            WalletFilterChipsRow(
                selectedFilter = uiState.selectedFilter,
                transactions = uiState.wallet.transactions,
                strings = strings,
                onFilterSelected = walletViewModel::onFilterSelected
            )

            if (filteredTransactions.isEmpty()) {
                val emptyText = if (uiState.wallet.transactions.isEmpty()) {
                    strings.emptyTxHistory
                } else {
                    strings.emptyFilteredTxHistory
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, WalletGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(WalletCardMid.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = WalletCardMid,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = emptyText,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.5.sp,
                                color = WalletInkMuted
                            ),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredTransactions.forEach { tx ->
                        WalletTransactionRow(
                            tx = tx,
                            strings = strings,
                            onViewReceiptClick = {
                                QrAndCardHelper.openExternalUrl(context, tx.receiptUrl)
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
