package com.example.ui.sangam

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.SangamEventWalletInfo
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import java.util.Locale

@Composable
internal fun EventPassBookingDialog(
    walletInfo: SangamEventWalletInfo,
    holderName: String,
    isBookingBusy: Boolean,
    errorMessage: String?,
    onHolderNameChange: (String) -> Unit,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(
        onDismissRequest = { if (!isBookingBusy) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("event_booking_modal")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Royal Appbar Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EvAppbarBrush)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = "🎟️ Entry Pass Booking",
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = Color.White
                        )
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Wallet Summary Box (exact #walletBox)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = EvIvory,
                        border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WalletInfoRow("Wallet Account:", walletInfo.accountNumber.ifBlank { "-" }, EvInk)
                            WalletInfoRow(
                                "आपका INR Wallet Balance:",
                                "₹${String.format(Locale.US, "%.2f", walletInfo.inrBalance)}",
                                EvInk
                            )
                            HorizontalDivider(color = Color(0xFFFDE68A))
                            WalletInfoRow(
                                "Entry Fees:",
                                "₹${String.format(Locale.US, "%.2f", walletInfo.entryFeeInr)}",
                                Color(0xFF9A3412)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = holderName,
                        onValueChange = onHolderNameChange,
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "आपका नाम",
                                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 14.sp, color = EvMuted)
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EvKesar,
                            unfocusedBorderColor = EvFieldBorder,
                            focusedContainerColor = EvFieldBg,
                            unfocusedContainerColor = EvFieldBg,
                            focusedTextColor = EvInk,
                            unfocusedTextColor = EvInk
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("event_booking_holder_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFECACA)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFB91C1C)
                                ),
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White,
                            border = BorderStroke(1.5.dp, Color(0xFFF3C796)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable(enabled = !isBookingBusy, onClick = onCancel)
                                .testTag("event_booking_cancel_btn")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Cancel",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = EvKesarDeep
                                    )
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1.5f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(50))
                                .background(EvRoyalBtnBrush)
                                .border(1.dp, EvGold, RoundedCornerShape(50))
                                .clickable(enabled = !isBookingBusy, onClick = onConfirm)
                                .testTag("event_booking_confirm_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isBookingBusy) "प्रक्रिया..." else "Confirm Booking",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFFFFE9BD)
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WalletInfoRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontSize = 12.sp,
                color = color
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = color
            )
        )
    }
}

@Composable
internal fun EventPassSuccessDialog(
    passUrl: String,
    onOpenPassUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { popped = true }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.3f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "pass_tick_pop"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = Color.White,
            border = BorderStroke(2.dp, Color(0xFFFBBF24)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("event_booking_success_modal")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(Color(0xFFD1FAE5)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✓",
                        style = TextStyle(
                            fontSize = 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = EvEmerald
                        )
                    )
                }

                Text(
                    text = "आपकी बुकिंग कन्फर्म कर दी गई है।",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color(0xFF064E3B)
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "बुकिंग के बारे में अन्य जानकारी के लिए नीचे लिंक खोलें:",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 12.sp,
                        color = Color(0xFF57534E)
                    ),
                    textAlign = TextAlign.Center
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(EvRoyalBtnBrush)
                        .border(1.dp, EvGold, RoundedCornerShape(16.dp))
                        .clickable { onOpenPassUrl(passUrl) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .testTag("event_pass_link_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = passUrl,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = Color(0xFFFFE9BD)
                        ),
                        textAlign = TextAlign.Center
                    )
                }

                Text(
                    text = "बंद करें",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = EvMuted,
                        textDecoration = TextDecoration.Underline
                    ),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                )
            }
        }
    }
}
