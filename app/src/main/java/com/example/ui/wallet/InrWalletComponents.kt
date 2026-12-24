package com.example.ui.wallet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.SouthWest
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.example.data.InrWalletData
import com.example.data.PortalUrls
import com.example.data.SanatanamNetworkClient
import com.example.data.WalletTransaction
import com.example.data.WalletTxStatus
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

// Exact INR Wallet Light Royal Sindoori-Bhagwa-Cream Palette
val WalletBgCream = Color(0xFFFFF8F3)
val WalletCardRedStart = Color(0xFFC91C1C)
val WalletCardMid = Color(0xFFE84A12)
val WalletCardOrangeEnd = Color(0xFFFF751A)
val WalletBorderAccent = Color(0xFFB8290A)
val WalletLiveGreen = Color(0xFF38FF7A)
val WalletInkDark = Color(0xFF3A0C06)
val WalletInkMuted = Color(0xFF7A4424)
val WalletGoldBorder = Color(0xFFF1D7B0)
val WalletCreditGreen = Color(0xFF1B8A3D)
val WalletDebitRed = Color(0xFFC91C1C)

@Composable
fun LiveWalletHeroCard(
    wallet: InrWalletData,
    strings: InrWalletStrings,
    activePanel: WalletActionPanel,
    onAddMoneyClick: () -> Unit,
    onWithdrawMoneyClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "live_wallet_dot")
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_scale"
    )

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, WalletBorderAccent),
        modifier = modifier
            .fillMaxWidth()
            .testTag("live_wallet_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(WalletCardRedStart, WalletCardMid, WalletCardOrangeEnd)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header: Live Wallet + Glowing Green Live Badge
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.liveWallet,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = Color.White
                                )
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color.Black.copy(alpha = 0.24f))
                                .border(1.dp, WalletLiveGreen.copy(alpha = 0.6f), RoundedCornerShape(50))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .scale(dotScale)
                                    .clip(CircleShape)
                                    .background(WalletLiveGreen)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.liveBadge,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = WalletLiveGreen
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Centered Live Balance
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = strings.availableBalanceHint,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.88f)
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "₹${wallet.balanceFormatted}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 36.sp,
                                color = Color.White
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("wallet_live_balance")
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 2 Action Buttons: + Add Money | - Withdraw Money
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isAddActive = activePanel == WalletActionPanel.ADD_MONEY
                        Button(
                            onClick = onAddMoneyClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isAddActive) Color(0xFFFFF1D6) else Color.White,
                                contentColor = WalletCardRedStart
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("wallet_add_money_btn")
                        ) {
                            Text(
                                text = strings.addMoneyButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = WalletCardRedStart
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        val isWdActive = activePanel == WalletActionPanel.WITHDRAW
                        OutlinedButton(
                            onClick = onWithdrawMoneyClick,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, Color.White),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isWdActive) Color.White.copy(alpha = 0.25f) else Color.Black.copy(alpha = 0.14f),
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("wallet_withdraw_btn")
                        ) {
                            Text(
                                text = strings.withdrawMoneyButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bottom accent bar matching #B8290A -> #C91C1C
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(
                        Brush.horizontalGradient(listOf(WalletBorderAccent, WalletCardRedStart))
                    )
            )
        }
    }
}

@Composable
fun AddMoneyPanel(
    uiState: InrWalletUiState,
    strings: InrWalletStrings,
    onAmountChange: (String) -> Unit,
    onBankingNameChange: (String) -> Unit,
    onProceedToPay: () -> Unit,
    onStepChange: (Int) -> Unit,
    onTransactionIdChange: (String) -> Unit,
    onAgreeChange: (Boolean) -> Unit,
    onSubmitAddMoney: () -> Unit
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(1.2.dp, WalletGoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("add_money_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.addPanelTitle,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontSize = 19.sp,
                        color = WalletInkDark
                    )
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(WalletCardMid.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = strings.stepLabel(uiState.addStep),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = WalletCardRedStart
                        )
                    )
                }
            }

            // 3-step progress bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (step in 1..3) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (step <= uiState.addStep) WalletCardMid else WalletGoldBorder.copy(alpha = 0.6f)
                            )
                    )
                }
            }

            when (uiState.addStep) {
                1 -> {
                    WalletTextField(
                        value = uiState.addAmount,
                        onValueChange = onAmountChange,
                        label = strings.enterAmountLabel,
                        placeholder = strings.enterAmountPlaceholder,
                        keyboardType = KeyboardType.Decimal,
                        testTag = "add_amount_input"
                    )
                    WalletTextField(
                        value = uiState.addBankingName,
                        onValueChange = onBankingNameChange,
                        label = strings.enterBankingNameLabel,
                        placeholder = strings.enterBankingNamePlaceholder,
                        keyboardType = KeyboardType.Text,
                        testTag = "add_banking_name_input"
                    )
                    Button(
                        onClick = onProceedToPay,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WalletCardMid,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 50.dp)
                            .testTag("proceed_to_pay_btn")
                    ) {
                        Text(
                            text = strings.proceedToPay,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }
                }

                2 -> {
                    val chosenAmt = uiState.addAmount.ifBlank { "1.00" }
                    Text(
                        text = strings.upiQrTitle,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = WalletCardRedStart
                        )
                    )
                    Text(
                        text = strings.upiQrInstruction(chosenAmt),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = WalletInkDark
                        )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(WalletBgCream)
                            .border(1.5.dp, WalletGoldBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            SubcomposeAsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(PortalUrls.UPI_QR_IMAGE)
                                    .memoryCacheKey(PortalUrls.UPI_QR_IMAGE)
                                    .diskCacheKey(PortalUrls.UPI_QR_IMAGE)
                                    .memoryCachePolicy(CachePolicy.ENABLED)
                                    .diskCachePolicy(CachePolicy.ENABLED)
                                    .crossfade(false)
                                    .build(),
                                imageLoader = SanatanamNetworkClient.imageLoader(context),
                                contentDescription = strings.upiQrTitle,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(220.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(6.dp)
                                    .testTag("upi_qr_image"),
                                loading = {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = WalletCardMid)
                                    }
                                },
                                error = {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Rounded.QrCodeScanner,
                                                contentDescription = null,
                                                tint = WalletCardMid,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = PortalUrls.UPI_QR_IMAGE,
                                                fontSize = 11.sp,
                                                color = WalletInkMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.qrLoadHint,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = WalletInkMuted
                                )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onStepChange(1) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WalletInkMuted),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("add_step2_back_btn")
                        ) {
                            Text(
                                text = strings.backButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = WalletInkDark
                                )
                            )
                        }

                        Button(
                            onClick = { onStepChange(3) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WalletCardMid),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("add_step2_next_btn")
                        ) {
                            Text(
                                text = strings.nextStepButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }

                3 -> {
                    WalletTextField(
                        value = uiState.addTransactionId,
                        onValueChange = onTransactionIdChange,
                        label = strings.enterTxIdLabel,
                        placeholder = strings.enterTxIdPlaceholder,
                        keyboardType = KeyboardType.Text,
                        testTag = "add_tx_id_input"
                    )

                    ConsentCheckboxRow(
                        checked = uiState.agreeAdd,
                        text = strings.agreeAddText,
                        onCheckedChange = onAgreeChange,
                        testTag = "agree_add_checkbox"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onStepChange(2) },
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WalletInkMuted),
                            modifier = Modifier
                                .weight(0.9f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("add_step3_back_btn")
                        ) {
                            Text(
                                text = strings.backButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = WalletInkDark
                                )
                            )
                        }

                        Button(
                            onClick = onSubmitAddMoney,
                            enabled = !uiState.isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = WalletCardRedStart),
                            modifier = Modifier
                                .weight(1.3f)
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("submit_add_request_btn")
                        ) {
                            if (uiState.isSubmitting) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (uiState.isSubmitting) strings.submittingLabel else strings.submitRequestButton,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WithdrawMoneyPanel(
    uiState: InrWalletUiState,
    strings: InrWalletStrings,
    onAmountChange: (String) -> Unit,
    onBankingNameChange: (String) -> Unit,
    onMobileOrUpiChange: (String) -> Unit,
    onAgreeChange: (Boolean) -> Unit,
    onSubmitWithdraw: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 5.dp,
        border = BorderStroke(1.2.dp, WalletGoldBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("withdraw_money_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.withdrawPanelTitle,
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontSize = 19.sp,
                    color = WalletInkDark
                )
            )

            WalletTextField(
                value = uiState.wdAmount,
                onValueChange = onAmountChange,
                label = strings.enterAmountLabel,
                placeholder = strings.enterAmountPlaceholder,
                keyboardType = KeyboardType.Decimal,
                testTag = "wd_amount_input"
            )
            WalletTextField(
                value = uiState.wdBankingName,
                onValueChange = onBankingNameChange,
                label = strings.enterBankingNameLabel,
                placeholder = strings.enterBankingNamePlaceholder,
                keyboardType = KeyboardType.Text,
                testTag = "wd_banking_name_input"
            )
            WalletTextField(
                value = uiState.wdMobileOrUpi,
                onValueChange = onMobileOrUpiChange,
                label = strings.enterMobileOrUpiLabel,
                placeholder = strings.enterMobileOrUpiPlaceholder,
                keyboardType = KeyboardType.Text,
                testTag = "wd_mobile_upi_input"
            )

            ConsentCheckboxRow(
                checked = uiState.agreeWd,
                text = strings.agreeWithdrawText,
                onCheckedChange = onAgreeChange,
                testTag = "agree_wd_checkbox"
            )

            Button(
                onClick = onSubmitWithdraw,
                enabled = !uiState.isSubmitting,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WalletCardRedStart),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("submit_withdraw_btn")
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (uiState.isSubmitting) strings.submittingLabel else strings.submitWithdrawButton,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.White
                    )
                )
            }
        }
    }
}

@Composable
fun WalletFilterChipsRow(
    selectedFilter: WalletTxFilter,
    transactions: List<WalletTransaction>,
    strings: InrWalletStrings,
    onFilterSelected: (WalletTxFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("wallet_filter_chips_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WalletTxFilter.entries.forEach { filter ->
            val count = InrWalletViewModel.filterTransactions(transactions, filter).size
            val isSelected = selectedFilter == filter
            val bgColor = if (isSelected) WalletCardRedStart else Color.White
            val textColor = if (isSelected) Color.White else WalletInkDark
            val borderColor = if (isSelected) WalletCardRedStart else WalletGoldBorder

            Surface(
                shape = RoundedCornerShape(50),
                color = bgColor,
                border = BorderStroke(1.dp, borderColor),
                shadowElevation = if (isSelected) 3.dp else 0.dp,
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onFilterSelected(filter) }
                    .testTag("wallet_filter_${filter.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.filterLabel(filter),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.sp,
                            color = textColor
                        )
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isSelected) Color.White.copy(alpha = 0.24f)
                                else WalletBgCream
                            )
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = if (isSelected) Color.White else WalletInkMuted
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WalletTransactionRow(
    tx: WalletTransaction,
    strings: InrWalletStrings,
    onViewReceiptClick: () -> Unit
) {
    val accentColor = if (tx.isCredit) WalletCreditGreen else WalletDebitRed
    val arrowIcon = if (tx.isCredit) Icons.Rounded.SouthWest else Icons.Rounded.NorthEast
    val signedAmount = if (tx.isCredit) "+₹${tx.amountFormatted}" else "-₹${tx.amountFormatted}"

    val statusColor = when (tx.status) {
        WalletTxStatus.APPROVED -> WalletCreditGreen
        WalletTxStatus.REJECTED, WalletTxStatus.FAILED -> WalletDebitRed
        WalletTxStatus.PENDING -> Color(0xFFD97706)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, WalletGoldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = arrowIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.txLabel(tx.kind, tx.customLabel),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.5.sp,
                            color = WalletInkDark
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (tx.timestamp.isNotBlank()) {
                        Text(
                            text = tx.timestamp,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 11.5.sp,
                                color = WalletInkMuted
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = signedAmount,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = accentColor
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(statusColor.copy(alpha = 0.13f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = strings.statusText(tx.status),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.5.sp,
                                color = statusColor
                            )
                        )
                    }
                }
            }

            if (tx.txId.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ID: ${tx.txId}",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 11.sp,
                            color = WalletInkMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onViewReceiptClick,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, WalletCardMid),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = WalletCardMid,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = strings.viewReceipt,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = WalletCardMid
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WalletBannerAlert(
    message: String,
    isError: Boolean,
    onDismiss: () -> Unit
) {
    val accent = if (isError) WalletDebitRed else WalletCreditGreen
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onDismiss() }
            .testTag("wallet_banner_alert")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.5.sp,
                    lineHeight = 18.sp,
                    color = WalletInkDark
                ),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WalletTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    keyboardType: KeyboardType,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = {
            Text(
                text = label,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp)
            )
        },
        placeholder = {
            Text(
                text = placeholder,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 12.5.sp, color = WalletInkMuted.copy(alpha = 0.65f))
            )
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = WalletCardMid,
            unfocusedBorderColor = WalletGoldBorder,
            focusedLabelColor = WalletCardRedStart,
            cursorColor = WalletCardMid
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
private fun ConsentCheckboxRow(
    checked: Boolean,
    text: String,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(WalletBgCream)
            .border(1.dp, WalletGoldBorder, RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                checkedColor = WalletCardRedStart,
                uncheckedColor = WalletInkMuted
            ),
            modifier = Modifier.testTag(testTag)
        )
        Text(
            text = text,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = WalletInkDark
            ),
            modifier = Modifier
                .weight(1f)
                .padding(top = 8.dp, end = 6.dp)
        )
    }
}

@Composable
fun WalletPurposeNoticeCard(
    strings: InrWalletStrings,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFFF4E6),
        border = BorderStroke(1.dp, WalletGoldBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("wallet_purpose_notice_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = strings.walletPurposeTitle,
                    tint = WalletCardMid,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.walletPurposeTitle,
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = WalletInkDark
                    )
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(WalletCardMid.copy(alpha = 0.12f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = strings.walletPurposeBadge,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 10.5.sp,
                        color = WalletCardRedStart
                    )
                )
            }
            Text(
                text = strings.walletPurposeBody,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = WalletInkMuted
                )
            )
        }
    }
}
