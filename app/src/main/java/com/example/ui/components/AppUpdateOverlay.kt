package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppUpdateStatus
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

private val UpdateCreamBg = Color(0xFFFDF3E1)
private val UpdateCardBg = Color(0xFFFFFDF9)
private val UpdateBorder = Color(0xFFE7CCA0)
private val UpdateMaroon = Color(0xFF6B0F1A)
private val UpdateBhagwa = Color(0xFFEA580C)
private val UpdateBhagwaDeep = Color(0xFFB43004)
private val UpdateGold = Color(0xFFE5A823)
private val UpdateInk = Color(0xFF43210D)
private val UpdateMuted = Color(0xFF7B4F33)
private val UpdateCtaGradient = Brush.linearGradient(
    colors = listOf(Color(0xFFF59E0B), Color(0xFFEA580C), Color(0xFFC2410C))
)

/**
 * Full-screen mandatory update gate.
 * Completely blocks interaction and hardware Back press until the user updates from shrisanatanam.com/app.
 */
@Composable
fun ForceUpdateBlockingScreen(
    status: AppUpdateStatus.ForceUpdateRequired,
    isHi: Boolean,
    isChecking: Boolean,
    onUpdateClick: () -> Unit,
    onRecheckClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Hardware back button is intentionally blocked for mandatory updates.
    BackHandler(enabled = true) { /* Mandatory update — block back navigation */ }

    val cfg = status.config
    val latestLabel = cfg.latestVersionName.ifBlank {
        if (cfg.latestVersionCode > 0) "v${cfg.latestVersionCode}" else ""
    }
    val currentLabel = status.currentVersionName.ifBlank { "v${status.currentVersionCode}" }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFFFFE5BC), UpdateCreamBg, Color(0xFFF7E5C6))
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 24.dp)
            .testTag("force_update_blocking_screen"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = UpdateCardBg,
            border = BorderStroke(1.5.dp, UpdateBorder),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 430.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top saffron header strip with logo & update badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(UpdateCtaGradient)
                        .padding(vertical = 26.dp, horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .shadow(8.dp, CircleShape)
                                .clip(CircleShape)
                                .background(Color.White)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .border(2.dp, UpdateGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.shri_sanatanam_logo),
                                contentDescription = "Shri Sanatanam",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x33FFFFFF),
                            border = BorderStroke(1.dp, Color(0x88FFFFFF))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (isHi) "अनिवार्य अपडेट" else "UPDATE REQUIRED",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = Color.White
                                    )
                                )
                            }
                        }
                    }
                }

                // Content body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = cfg.resolvedTitle(isHi),
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 23.sp,
                            lineHeight = 30.sp,
                            color = UpdateMaroon
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("force_update_title")
                    )

                    Text(
                        text = cfg.resolvedMessage(isHi),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            color = UpdateInk
                        ),
                        textAlign = TextAlign.Center
                    )

                    // Version comparison pill
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFFFF6E6),
                        border = BorderStroke(1.dp, UpdateBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isHi) "आपका वर्जन" else "Your Version",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 11.sp,
                                        color = UpdateMuted
                                    )
                                )
                                Text(
                                    text = "$currentLabel (${status.currentVersionCode})",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = Color(0xFFB91C1C)
                                    )
                                )
                            }
                            if (latestLabel.isNotBlank()) {
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(30.dp)
                                        .background(UpdateBorder)
                                )
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (isHi) "नया वर्जन" else "Latest Version",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontSize = 11.sp,
                                            color = UpdateMuted
                                        )
                                    )
                                    Text(
                                        text = "$latestLabel (${cfg.latestVersionCode})",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = Color(0xFF15803D)
                                        )
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isHi) {
                            "पुराना वर्जन अब बंद कर दिया गया है। जारी रखने के लिए कृपया नीचे दिए बटन से नया ऐप इंस्टॉल करें।"
                        } else {
                            "This older version is no longer supported. Please install the latest version to continue."
                        },
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 12.sp,
                            lineHeight = 18.sp,
                            color = UpdateMuted
                        ),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Primary CTA -> opens https://shrisanatanam.com/app
                    Surface(
                        onClick = onUpdateClick,
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("force_update_cta_btn")
                    ) {
                        Row(
                            modifier = Modifier
                                .background(UpdateCtaGradient)
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isHi) "अभी अपडेट करें" else "Update Now",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }

                    // Recheck button
                    Surface(
                        onClick = onRecheckClick,
                        enabled = !isChecking,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF8EC),
                        border = BorderStroke(1.dp, UpdateBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("force_update_recheck_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            if (isChecking) {
                                CircularProgressIndicator(
                                    color = UpdateBhagwa,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = UpdateBhagwaDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isChecking) {
                                    if (isHi) "जाँच हो रही है..." else "Checking..."
                                } else {
                                    if (isHi) "पुनः जाँच करें" else "Check Again"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = UpdateBhagwaDeep
                                )
                            )
                        }
                    }

                    HorizontalDivider(color = UpdateBorder, thickness = 0.8.dp)

                    Text(
                        text = cfg.updateUrl.removePrefix("https://").removePrefix("http://"),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = UpdateMuted
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("force_update_url_text")
                    )
                }
            }
        }
    }
}

/**
 * Dismissible dialog shown when a newer version is available but not yet mandatory.
 */
@Composable
fun OptionalUpdateDialog(
    status: AppUpdateStatus.OptionalUpdate,
    isHi: Boolean,
    onUpdateClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    val cfg = status.config
    Dialog(
        onDismissRequest = onDismissClick,
        properties = DialogProperties(dismissOnBackPress = true, dismissOnClickOutside = true)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = UpdateCardBg,
            border = BorderStroke(1.5.dp, UpdateBorder),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("optional_update_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(UpdateCtaGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = cfg.resolvedTitle(isHi),
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = UpdateMaroon
                    ),
                    textAlign = TextAlign.Center
                )

                Text(
                    text = cfg.resolvedMessage(isHi),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = UpdateInk
                    ),
                    textAlign = TextAlign.Center
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = onDismissClick,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFFF6E6),
                        border = BorderStroke(1.dp, UpdateBorder),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("optional_update_later_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                            Text(
                                text = if (isHi) "बाद में" else "Later",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.5.sp,
                                    color = UpdateBhagwaDeep
                                )
                            )
                        }
                    }

                    Surface(
                        onClick = onUpdateClick,
                        shape = RoundedCornerShape(50),
                        color = Color.Transparent,
                        modifier = Modifier
                            .weight(1.2f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("optional_update_now_btn")
                    ) {
                        Box(
                            modifier = Modifier
                                .background(UpdateCtaGradient)
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isHi) "अपडेट करें" else "Update",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
