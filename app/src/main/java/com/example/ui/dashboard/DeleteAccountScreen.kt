package com.example.ui.dashboard

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AccountDeletionParser
import com.example.data.AccountDeletionRepository
import com.example.data.DashboardProfile
import com.example.ui.components.RemoteCircleImage
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import kotlinx.coroutines.launch

private val DangerRedDark = Color(0xFF991B1B)
private val DangerRed = Color(0xFFDC2626)
private val DangerBgSoft = Color(0xFFFEF2F2)
private val DangerBorderSoft = Color(0xFFFECACA)
private val SuccessGreenDark = Color(0xFF166534)
private val SuccessGreen = Color(0xFF16A34A)
private val SuccessBgSoft = Color(0xFFDCFCE7)
private val SuccessBorderSoft = Color(0xFF86EFAC)

/**
 * Native Account Deletion screen mirroring https://shrisanatanam.com/delete.php.
 * Intentionally ad-free to keep sensitive account actions clear and compliant.
 */
@Composable
fun DeleteAccountScreen(
    profile: DashboardProfile,
    onBackClick: () -> Unit,
    onAccountDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    autoLoadPage: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val repository = remember(context) { AccountDeletionRepository(context) }

    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmText by rememberSaveable { mutableStateOf("") }
    var ackPermanent by rememberSaveable { mutableStateOf(false) }

    var csrfToken by remember { mutableStateOf("") }
    var serverDisplayName by remember { mutableStateOf("") }
    var serverUsername by remember { mutableStateOf("") }
    var serverIdentity by remember { mutableStateOf("") }

    var isFetchingToken by remember { mutableStateOf(false) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var sessionExpired by remember { mutableStateOf(false) }

    var isDeleted by rememberSaveable { mutableStateOf(false) }
    var deletedName by rememberSaveable { mutableStateOf("") }
    var deletedUsername by rememberSaveable { mutableStateOf("") }

    BackHandler {
        if (isDeleted) {
            onAccountDeleted()
        } else {
            onBackClick()
        }
    }

    LaunchedEffect(errors) {
        if (errors.isNotEmpty()) {
            scrollState.animateScrollTo(0)
        }
    }

    LaunchedEffect(autoLoadPage) {
        if (!autoLoadPage || isDeleted) return@LaunchedEffect
        isFetchingToken = true
        val res = repository.loadDeletePage()
        res.onSuccess { data ->
            csrfToken = data.csrfToken
            if (data.displayName.isNotBlank()) serverDisplayName = data.displayName
            if (data.username.isNotBlank()) serverUsername = data.username
            if (data.identity.isNotBlank()) serverIdentity = data.identity
            sessionExpired = false
        }.onFailure { err ->
            if (err.message == "SESSION_EXPIRED") {
                sessionExpired = true
                errors = listOf("आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।")
            }
        }
        isFetchingToken = false
    }

    val effectiveName = serverDisplayName.ifBlank { profile.displayName }
    val effectiveUsername = serverUsername.ifBlank { profile.username }.removePrefix("@")
    val effectiveIdentity = serverIdentity.ifBlank { profile.identity }.ifBlank { "-" }

    val handleSubmit: () -> Unit = {
        val localErrors = AccountDeletionParser.validateInputs(
            password = password,
            confirmText = confirmText,
            ackPermanent = ackPermanent
        )
        if (localErrors.isNotEmpty()) {
            errors = localErrors
        } else {
            errors = emptyList()
            isSubmitting = true
            scope.launch {
                val result = repository.submitAccountDeletion(
                    password = password,
                    confirmText = confirmText,
                    ackPermanent = ackPermanent,
                    currentCsrfToken = csrfToken,
                    fallbackDisplayName = effectiveName,
                    fallbackUsername = effectiveUsername
                )
                isSubmitting = false
                if (result.ok) {
                    deletedName = result.deletedName.ifBlank { effectiveName }
                    deletedUsername = result.deletedUsername.ifBlank { effectiveUsername }
                    password = ""
                    confirmText = ""
                    isDeleted = true
                } else {
                    if (result.refreshedCsrfToken.isNotBlank()) {
                        csrfToken = result.refreshedCsrfToken
                    }
                    sessionExpired = result.sessionExpired
                    errors = result.errors
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(DashBgCream)
            .imePadding()
            .testTag("delete_account_screen_root")
    ) {
        // Maroon → Dark Bhagwa → Saffron Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF7A140E), DashDarkBhagwa, DashBhagwa)
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = { if (isDeleted) onAccountDeleted() else onBackClick() },
                    modifier = Modifier.testTag("delete_account_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.delete_account_title),
                        style = TextStyle(
                            fontFamily = TiroDevanagariFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = Color.White
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.delete_account_subtitle),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.5.sp,
                            color = Color(0xFFFFE8C2)
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (isFetchingToken || isSubmitting) {
            LinearProgressIndicator(
                color = DangerRed,
                trackColor = DangerBorderSoft,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (isDeleted) {
                    DeleteAccountSuccessCard(
                        deletedName = deletedName,
                        deletedUsername = deletedUsername,
                        onGoToLogin = onAccountDeleted
                    )
                } else {
                    // User Summary Card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, DashBorderGold),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_user_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, DashBhagwa, CircleShape)
                                    .padding(2.dp)
                                    .clip(CircleShape)
                                    .background(DashSurfaceCream)
                            ) {
                                RemoteCircleImage(
                                    url = profile.profilePhoto1x1,
                                    contentDescription = stringResource(R.string.cd_profile_photo),
                                    fallbackRes = R.drawable.shri_sanatanam_logo,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = effectiveName,
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.5.sp,
                                        color = DashInkDark
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "@$effectiveUsername • ID: $effectiveIdentity",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = DashInkMuted
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Warning Banner
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = DangerBgSoft,
                        border = BorderStroke(1.dp, DangerBorderSoft),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_warning_box")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                tint = DangerRedDark,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.delete_account_warning),
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = DangerRedDark
                                )
                            )
                        }
                    }

                    // Error List Box
                    AnimatedVisibility(
                        visible = errors.isNotEmpty(),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DangerBgSoft,
                            border = BorderStroke(1.2.dp, DangerRed.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_account_error_box")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                errors.forEach { err ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Rounded.ErrorOutline,
                                            contentDescription = null,
                                            tint = DangerRedDark,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = err,
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.5.sp,
                                                lineHeight = 18.sp,
                                                color = DangerRedDark
                                            )
                                        )
                                    }
                                }
                                if (sessionExpired) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    OutlinedButton(
                                        onClick = onAccountDeleted,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, DangerRedDark),
                                        modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.delete_account_go_login),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = DangerRedDark
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Form Card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, DashBorderGold),
                        shadowElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 1. Current Password
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredLabel(stringResource(R.string.delete_account_password_label))
                                OutlinedTextField(
                                    value = password,
                                    onValueChange = {
                                        password = it
                                        if (errors.isNotEmpty()) errors = emptyList()
                                    },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.delete_account_password_hint),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 13.5.sp,
                                                color = DashInkMuted.copy(alpha = 0.7f)
                                            )
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = DashInkMuted
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = { passwordVisible = !passwordVisible }
                                        ) {
                                            Icon(
                                                imageVector = if (passwordVisible) {
                                                    Icons.Rounded.VisibilityOff
                                                } else {
                                                    Icons.Rounded.Visibility
                                                },
                                                contentDescription = stringResource(
                                                    if (passwordVisible) {
                                                        R.string.delete_account_hide_password
                                                    } else {
                                                        R.string.delete_account_show_password
                                                    }
                                                ),
                                                tint = DashInkMuted
                                            )
                                        }
                                    },
                                    visualTransformation = if (passwordVisible) {
                                        VisualTransformation.None
                                    } else {
                                        PasswordVisualTransformation()
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = ImeAction.Next
                                    ),
                                    singleLine = true,
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = DangerRed,
                                        unfocusedBorderColor = DashBorderGold,
                                        focusedContainerColor = DashSurfaceCream,
                                        unfocusedContainerColor = Color(0xFFFFFCF8),
                                        focusedTextColor = DashInkDark,
                                        unfocusedTextColor = DashInkDark
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("delete_account_password_field")
                                )
                            }

                            // 2. Confirm DELETE text
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                RequiredLabel(stringResource(R.string.delete_account_confirm_label))
                                OutlinedTextField(
                                    value = confirmText,
                                    onValueChange = {
                                        confirmText = it
                                        if (errors.isNotEmpty()) errors = emptyList()
                                    },
                                    placeholder = {
                                        Text(
                                            text = stringResource(R.string.delete_account_confirm_hint),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.5.sp,
                                                color = DashInkMuted.copy(alpha = 0.65f)
                                            )
                                        )
                                    },
                                    supportingText = {
                                        Text(
                                            text = stringResource(R.string.delete_account_confirm_helper),
                                            style = TextStyle(
                                                fontFamily = PoppinsFontFamily,
                                                fontSize = 11.5.sp,
                                                color = DashInkMuted
                                            )
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(
                                        capitalization = KeyboardCapitalization.Characters,
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Done
                                    ),
                                    singleLine = true,
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = DangerRed,
                                        unfocusedBorderColor = DashBorderGold,
                                        focusedContainerColor = DashSurfaceCream,
                                        unfocusedContainerColor = Color(0xFFFFFCF8),
                                        focusedTextColor = DangerRedDark,
                                        unfocusedTextColor = DashInkDark
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("delete_account_confirm_field")
                                )
                            }

                            // 3. Permanent acknowledgement checkbox
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (ackPermanent) DangerBgSoft else DashSurfaceCream)
                                    .border(
                                        width = 1.dp,
                                        color = if (ackPermanent) DangerBorderSoft else DashBorderGold,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable(
                                        enabled = !isSubmitting,
                                        role = Role.Checkbox,
                                        onClick = {
                                            ackPermanent = !ackPermanent
                                            if (errors.isNotEmpty()) errors = emptyList()
                                        }
                                    )
                                    .padding(horizontal = 8.dp, vertical = 8.dp)
                                    .testTag("delete_account_ack_row"),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = ackPermanent,
                                    onCheckedChange = null,
                                    enabled = !isSubmitting,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = DangerRed,
                                        uncheckedColor = DashInkMuted,
                                        checkmarkColor = Color.White
                                    ),
                                    modifier = Modifier.testTag("delete_account_ack_checkbox")
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.delete_account_ack_text),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        lineHeight = 18.sp,
                                        color = DashInkDark
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            // Action Buttons: Cancel & Delete
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onBackClick,
                                    enabled = !isSubmitting,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.2.dp, DashBorderGold),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .testTag("delete_account_cancel_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.delete_account_cancel),
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            color = DashInkDark
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = handleSubmit,
                                    enabled = !isSubmitting && !sessionExpired,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.Transparent,
                                        disabledContainerColor = Color(0xFFE5C6C6),
                                        contentColor = Color.White,
                                        disabledContentColor = Color.White.copy(alpha = 0.85f)
                                    ),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .defaultMinSize(minHeight = 50.dp)
                                        .shadow(4.dp, RoundedCornerShape(14.dp))
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = if (isSubmitting || sessionExpired) {
                                                    listOf(Color(0xFFB88787), Color(0xFFA87474))
                                                } else {
                                                    listOf(Color(0xFFB91C1C), DangerRed)
                                                }
                                            )
                                        )
                                        .testTag("delete_account_submit_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        if (isSubmitting) {
                                            CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.delete_account_submitting),
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = Color.White
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteForever,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.delete_account_submit),
                                                style = TextStyle(
                                                    fontFamily = PoppinsFontFamily,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp,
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
            }
        }
    }
}

@Composable
private fun RequiredLabel(text: String) {
    Text(
        text = buildAnnotatedString {
            append(text)
            withStyle(SpanStyle(color = DangerRed, fontWeight = FontWeight.Bold)) {
                append(" *")
            }
        },
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = DashInkDark
        )
    )
}

@Composable
private fun DeleteAccountSuccessCard(
    deletedName: String,
    deletedUsername: String,
    onGoToLogin: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SuccessBgSoft,
        border = BorderStroke(1.5.dp, SuccessBorderSoft),
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("delete_account_success_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, SuccessBorderSoft, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = SuccessGreen,
                    modifier = Modifier.size(38.dp)
                )
            }

            Text(
                text = stringResource(R.string.delete_account_success_title),
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = SuccessGreenDark
                ),
                textAlign = TextAlign.Center
            )

            Text(
                text = buildAnnotatedString {
                    append("आपका सदस्य अकाउंट (")
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(deletedName.ifBlank { "सनातन सदस्य" })
                    }
                    if (deletedUsername.isNotBlank()) {
                        append(" / @$deletedUsername")
                    }
                    append(") स्थायी रूप से हटा दिया गया है।")
                },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontSize = 13.5.sp,
                    lineHeight = 21.sp,
                    color = SuccessGreenDark
                ),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onGoToLogin,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.horizontalGradient(listOf(DashSindoori, DashBhagwa))
                    )
                    .testTag("delete_account_login_button")
            ) {
                Text(
                    text = stringResource(R.string.delete_account_go_login),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    ),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
            }
        }
    }
}
