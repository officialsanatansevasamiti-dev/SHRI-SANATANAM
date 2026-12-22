package com.example.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.SanatanamNetworkClient
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import java.io.File

internal val VipCreamBg = Color(0xFFFDF2D0)
internal val VipCreamSoft = Color(0xFFFFF9E8)
internal val VipCardWhite = Color(0xFFFFFDF8)
internal val VipBorderGold = Color(0xFFEBD39D)
internal val VipBorderDashed = Color(0xFFE2BA66)
internal val VipMaroon = Color(0xFF6B0F1A)
internal val VipCrimson = Color(0xFF9E1B24)
internal val VipBhagwa = Color(0xFFD9480F)
internal val VipGold = Color(0xFFF59E0B)
internal val VipAmberLight = Color(0xFFFCD34D)
internal val VipInk = Color(0xFF6B2D0B)
internal val VipInkMuted = Color(0xFF9E4713)
internal val VipEmerald = Color(0xFF059669)
internal val VipDanger = Color(0xFFDC2626)

internal val VipGradientBrush = Brush.horizontalGradient(
    colors = listOf(VipCrimson, VipBhagwa, VipGold)
)

@Composable
internal fun VipEditHeader(
    username: String,
    identity: String,
    isMember: Boolean,
    planPrice: String,
    onBackClick: () -> Unit,
    onUpgradeClick: () -> Unit
) {
    Surface(
        color = VipCardWhite,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, VipBorderGold),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(VipCreamBg)
                    .border(1.dp, VipBorderGold, CircleShape)
                    .testTag("edit_profile_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = VipMaroon
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.edit_profile_header_title),
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.5.sp,
                        color = VipMaroon
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        append("@${username.ifBlank { "member" }}")
                        if (identity.isNotBlank()) append(" • $identity")
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 11.5.sp,
                        color = VipInkMuted
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isMember) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = VipEmerald,
                    shadowElevation = 2.dp,
                    modifier = Modifier.testTag("edit_profile_verified_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.edit_profile_verified_member),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White
                            ),
                            maxLines = 1
                        )
                    }
                }
            } else {
                Surface(
                    onClick = onUpgradeClick,
                    shape = RoundedCornerShape(50),
                    color = Color.Transparent,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(VipGradientBrush)
                        .testTag("edit_profile_header_upgrade_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = VipCrimson,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            text = "₹${planPrice.ifBlank { "3100" }}",
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = Color.White
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VipMembershipCtaCard(
    planTitle: String,
    planPrice: String,
    planCode: String,
    onUpgradeClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.horizontalGradient(listOf(VipMaroon, VipCrimson, VipBhagwa))
            )
            .border(1.dp, VipAmberLight.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .testTag("edit_profile_upgrade_cta")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Verified,
                    contentDescription = null,
                    tint = VipAmberLight,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "VERIFIED MEMBERSHIP AVAILABLE",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.5.sp,
                        letterSpacing = 0.6.sp,
                        color = VipAmberLight
                    )
                )
            }
            Text(
                text = "${planTitle.ifBlank { "Sanatanam Membership" }} — ₹${planPrice.ifBlank { "3100" }}",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = Color.White
                )
            )
            Text(
                text = "Code: ${planCode.ifBlank { "sanatanam" }} • क्या आप इसे लेना चाहते हैं?",
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 12.sp,
                    color = Color(0xFFFFEFC2)
                )
            )
            Button(
                onClick = onUpgradeClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VipAmberLight,
                    contentColor = VipMaroon
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.edit_profile_upgrade_samiti),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )
            }
        }
    }
}

@Composable
internal fun VipCoverProfileCard(
    coverUrl: String,
    localCoverPath: String,
    profileUrl: String,
    localProfilePath: String,
    onPickCover: () -> Unit,
    onPickProfile: () -> Unit
) {
    val context = LocalContext.current
    val coverData: Any = if (localCoverPath.isNotBlank()) File(localCoverPath) else coverUrl
    val profileData: Any = if (localProfilePath.isNotBlank()) File(localProfilePath) else profileUrl

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = VipCardWhite,
        border = BorderStroke(1.5.dp, VipBorderGold),
        shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VipCreamSoft)
                    .border(1.dp, VipBorderGold, RoundedCornerShape(16.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(coverData)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    error = painterResource(id = R.drawable.shri_sanatanam_logo),
                    contentDescription = stringResource(R.string.cd_cover_photo),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    onClick = onPickCover,
                    shape = RoundedCornerShape(50),
                    color = Color.Black.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, VipAmberLight.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("edit_profile_cover_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = stringResource(R.string.edit_profile_pick_cover_cd),
                            tint = VipAmberLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.edit_profile_change_cover),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = VipAmberLight
                            )
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .offset(y = (-24).dp)
            ) {
                Box(modifier = Modifier.size(96.dp)) {
                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(listOf(VipGold, VipBhagwa, VipMaroon))
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(profileData)
                                .crossfade(true)
                                .build(),
                            imageLoader = SanatanamNetworkClient.imageLoader(context),
                            error = painterResource(id = R.drawable.shri_sanatanam_logo),
                            contentDescription = stringResource(R.string.cd_profile_photo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    }
                    IconButton(
                        onClick = onPickProfile,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 6.dp, y = 6.dp)
                            .testTag("edit_profile_avatar_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(VipGradientBrush)
                                .border(2.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.edit_profile_pick_profile_cd),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.edit_profile_photo_hint),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.5.sp,
                        color = VipInkMuted
                    ),
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
internal fun VipAadhaarCardSlot(
    label: String,
    buttonText: String,
    remoteUrl: String,
    localPath: String,
    uploadContentDesc: String,
    testTag: String,
    onUploadClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasImage = localPath.isNotBlank() || remoteUrl.isNotBlank()
    val imgData: Any = if (localPath.isNotBlank()) File(localPath) else remoteUrl

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(85.6f / 54f)
                .clip(RoundedCornerShape(14.dp))
                .background(VipCreamSoft)
                .drawBehind {
                    drawRoundRect(
                        color = VipBorderDashed,
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                        ),
                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    )
                }
                .clickable(onClick = onUploadClick),
            contentAlignment = Alignment.Center
        ) {
            if (hasImage) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imgData)
                        .crossfade(true)
                        .build(),
                    imageLoader = SanatanamNetworkClient.imageLoader(context),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = VipInkMuted,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            color = VipInkMuted
                        )
                    )
                }
            }
        }
        OutlinedButton(
            onClick = onUploadClick,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, VipBorderGold),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = VipCreamBg,
                contentColor = VipInk
            ),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag(testTag)
        ) {
            Text(
                text = buttonText,
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun VipChangePasswordCard(
    currentPassword: String,
    newPassword: String,
    confirmPassword: String,
    onCurrentPasswordChange: (String) -> Unit,
    onNewPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    isUpdating: Boolean,
    showForgotNotice: Boolean,
    onUpdatePassword: () -> Unit,
    onForgotPasswordClick: () -> Unit
) {
    var showCur by rememberSaveable { mutableStateOf(false) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var showCfm by rememberSaveable { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = VipCardWhite,
        border = BorderStroke(1.5.dp, VipBorderGold),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("edit_profile_password_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = VipMaroon,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.edit_profile_password_section),
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = VipMaroon
                    )
                )
            }

            PasswordFieldItem(
                value = currentPassword,
                onValueChange = onCurrentPasswordChange,
                placeholder = stringResource(R.string.edit_profile_cur_pass_hint),
                visible = showCur,
                onToggleVisible = { showCur = !showCur },
                enabled = !isUpdating,
                testTag = "edit_profile_cur_pass_field"
            )
            PasswordFieldItem(
                value = newPassword,
                onValueChange = onNewPasswordChange,
                placeholder = stringResource(R.string.edit_profile_new_pass_hint),
                visible = showNew,
                onToggleVisible = { showNew = !showNew },
                enabled = !isUpdating,
                testTag = "edit_profile_new_pass_field"
            )
            PasswordFieldItem(
                value = confirmPassword,
                onValueChange = onConfirmPasswordChange,
                placeholder = stringResource(R.string.edit_profile_cfm_pass_hint),
                visible = showCfm,
                onToggleVisible = { showCfm = !showCfm },
                enabled = !isUpdating,
                testTag = "edit_profile_cfm_pass_field"
            )

            AnimatedVisibility(visible = showForgotNotice, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFFFBEB),
                    border = BorderStroke(1.dp, Color(0xFFFCD34D)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_profile_forgot_notice")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.edit_profile_forgot_label),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.sp,
                                color = Color(0xFF7C2D12)
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.edit_profile_forgot_link),
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = VipCrimson,
                                textDecoration = TextDecoration.Underline
                            ),
                            modifier = Modifier
                                .clickable(onClick = onForgotPasswordClick)
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Button(
                onClick = onUpdatePassword,
                enabled = !isUpdating,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VipMaroon,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("edit_profile_update_pass_button")
            ) {
                if (isUpdating) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.edit_profile_update_pass_btn),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                )
            }
        }
    }
}

@Composable
private fun PasswordFieldItem(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    visible: Boolean,
    onToggleVisible: () -> Unit,
    enabled: Boolean,
    testTag: String
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                text = placeholder,
                style = TextStyle(fontFamily = PoppinsFontFamily, fontSize = 13.sp, color = VipInkMuted.copy(alpha = 0.7f))
            )
        },
        trailingIcon = {
            IconButton(onClick = onToggleVisible) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(
                        if (visible) R.string.delete_account_hide_password else R.string.delete_account_show_password
                    ),
                    tint = VipInkMuted
                )
            }
        },
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        colors = vipFieldColors(),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
internal fun VipFieldLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = VipInk
        )
    )
}

@Composable
internal fun vipFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VipBhagwa,
    unfocusedBorderColor = VipBorderGold,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedTextColor = VipInk,
    unfocusedTextColor = VipInk
)
