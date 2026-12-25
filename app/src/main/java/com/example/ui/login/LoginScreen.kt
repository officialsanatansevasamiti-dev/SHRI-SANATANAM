package com.example.ui.login

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.AccountVault
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.SavedAccountSession
import com.example.ui.components.AccountSwitcherDialog
import com.example.ui.components.RemoteCircleImage
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.CinzelDecorativeFontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.util.QrAndCardHelper
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

// Exact Unified Login Screen Palette
private val LoginBgTop = Color(0xFFFFFDF6)
private val LoginBgMid = Color(0xFFFCF2DC)
private val LoginBgBottom = Color(0xFFF7EBD2)
private val LoginSunburstAmber = Color(0xFFF59E0B)
private val LoginGoldBorder = Color(0xFFE6CDA1)
private val LoginCardBg = Color(0xFFFFFDF9)
private val LoginBtnStart = Color(0xFFC2410C)
private val LoginBtnMid = Color(0xFFF59E0B)
private val LoginBtnEnd = Color(0xFFEA580C)
private val LoginInkDark = Color(0xFF3B1508)
private val LoginInkMuted = Color(0xFF784323)
private val LoginCrimsonTitle = Color(0xFF9A1B0C)
private val LoginErrorBg = Color(0xFFFEE2E2)
private val LoginErrorText = Color(0xFFB91C1C)
private val LoginSuccessBg = Color(0xFFDCFCE7)
private val LoginSuccessText = Color(0xFF15803D)

@Composable
fun LoginScreen(
    initialLanguage: AppLanguage,
    onBackClick: () -> Unit,
    onLoginSuccess: (AppLanguage, DashboardProfile?) -> Unit,
    onRegisterClick: () -> Unit = {},
    onSwitchExistingAccount: ((DashboardProfile) -> Unit)? = null,
    onSwitchAccountRequest: ((SavedAccountSession) -> Unit)? = null,
    modifier: Modifier = Modifier,
    loginViewModel: LoginViewModel = viewModel()
) {
    val uiState by loginViewModel.uiState.collectAsStateWithLifecycle()
    var language by rememberSaveable { mutableStateOf(initialLanguage) }
    var showForgetUsernameDialog by remember { mutableStateOf(false) }
    var showForgetPasswordDialog by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val isHindi = language == AppLanguage.HI
    var savedAccounts by remember { mutableStateOf(AccountVault.getSavedAccounts(context)) }
    var activeAccountKey by remember { mutableStateOf(AccountVault.getActiveAccountKey(context)) }

    BackHandler(onBack = onBackClick)

    LoginCreamSunburstBackground(modifier = modifier.testTag("login_screen_root")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LoginTopBar(
                language = language,
                onBackClick = onBackClick,
                onToggleLanguage = {
                    language = if (language == AppLanguage.HI) AppLanguage.EN else AppLanguage.HI
                },
                modifier = Modifier.widthIn(max = 520.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 500.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Crest / Header: Dual logos with diamond divider
                LoginCrestHeader(isHindi = isHindi)

                if (savedAccounts.isNotEmpty() && onSwitchExistingAccount != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = {
                            savedAccounts = AccountVault.getSavedAccounts(context)
                            activeAccountKey = AccountVault.getActiveAccountKey(context)
                            showAccountSwitcher = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = LoginCardBg,
                        border = BorderStroke(1.dp, LoginGoldBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("login_saved_accounts_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwitchAccount,
                                contentDescription = null,
                                tint = LoginBtnStart,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isHindi) {
                                    "सहेजे गए खाते (${savedAccounts.size}/${AccountVault.MAX_SAVED_ACCOUNTS}) • स्विच करें"
                                } else {
                                    "Saved Accounts (${savedAccounts.size}/${AccountVault.MAX_SAVED_ACCOUNTS}) • Switch"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.5.sp,
                                    color = LoginCrimsonTitle
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Login Card (#FFFDF9, border #E6CDA1)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = LoginCardBg,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.3.dp, LoginGoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isHindi) "सदस्य प्रवेश पोर्टल" else "Member Login Portal",
                            style = TextStyle(
                                fontFamily = if (isHindi) TiroDevanagariFontFamily else CinzelDecorativeFontFamily,
                                fontWeight = if (isHindi) FontWeight.Normal else FontWeight.Bold,
                                fontSize = if (isHindi) 22.sp else 19.sp,
                                color = LoginCrimsonTitle
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = if (isHindi) {
                                "एक ही खाते से श्री सनातनम् एवं सनातन सेवा समिति में प्रवेश करें"
                            } else {
                                "One account for Shri Sanatanam & Sanatan Seva Samiti"
                            },
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = LoginInkMuted
                            ),
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Input 1: Identifier
                        FieldLabel(
                            text = if (isHindi) "युज़रनेम / ईमेल / SSS ID *" else "Username / Email / SSS ID *"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = uiState.identifier,
                            onValueChange = loginViewModel::onIdentifierChange,
                            placeholder = {
                                Text(
                                    text = "Username / Email / SSS ID",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 13.5.sp,
                                        color = LoginInkMuted.copy(alpha = 0.55f)
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = LoginBtnEnd
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Next
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = loginFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_identifier_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Input 2: Password
                        FieldLabel(
                            text = if (isHindi) "पासवर्ड *" else "Password *"
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = uiState.password,
                            onValueChange = loginViewModel::onPasswordChange,
                            placeholder = {
                                Text(
                                    text = "••••••••",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontSize = 14.sp,
                                        color = LoginInkMuted.copy(alpha = 0.55f)
                                    )
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = LoginBtnEnd
                                )
                            },
                            trailingIcon = {
                                TextButton(
                                    onClick = loginViewModel::onTogglePasswordVisibility,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("login_password_toggle")
                                ) {
                                    Text(
                                        text = if (uiState.isPasswordVisible) "Hide" else "Show",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            color = LoginBtnStart
                                        )
                                    )
                                }
                            },
                            visualTransformation = if (uiState.isPasswordVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    loginViewModel.submitLogin(language) { msg, seed ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                        onLoginSuccess(language, seed)
                                    }
                                }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = loginFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_password_input")
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Middle Row: Remember checkbox + Forgot Username / Password links
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        loginViewModel.onRememberChange(!uiState.rememberMe)
                                    }
                                    .padding(end = 6.dp)
                                    .testTag("login_remember_checkbox")
                            ) {
                                Checkbox(
                                    checked = uiState.rememberMe,
                                    onCheckedChange = loginViewModel::onRememberChange,
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = LoginBtnEnd,
                                        uncheckedColor = LoginGoldBorder,
                                        checkmarkColor = Color.White
                                    )
                                )
                                Text(
                                    text = if (isHindi) "याद रखें" else "Remember me",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp,
                                        color = LoginInkDark
                                    )
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (isHindi) "युज़रनेम भूल गए?" else "Forgot Username?",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = LoginBtnStart
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            loginViewModel.clearForgetUsernameState()
                                            showForgetUsernameDialog = true
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("forgot_username_button")
                                )
                                Text(
                                    text = if (isHindi) "पासवर्ड भूल गए?" else "Forgot Password?",
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        color = LoginCrimsonTitle
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            loginViewModel.clearForgetPasswordState()
                                            showForgetPasswordDialog = true
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                        .testTag("forgot_password_button")
                                )
                            }
                        }

                        if (!uiState.errorMessage.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(LoginErrorBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Text(
                                    text = uiState.errorMessage.orEmpty(),
                                    style = TextStyle(
                                        fontFamily = PoppinsFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.5.sp,
                                        color = LoginErrorText
                                    ),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Glossy Kesariya-Golden Login Button
                        Button(
                            onClick = {
                                focusManager.clearFocus()
                                loginViewModel.submitLogin(language) { msg, seed ->
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    onLoginSuccess(language, seed)
                                }
                            },
                            enabled = !uiState.isLoading,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                disabledContainerColor = Color.Transparent
                            ),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .shadow(
                                    elevation = 10.dp,
                                    shape = RoundedCornerShape(50),
                                    ambientColor = LoginBtnEnd,
                                    spotColor = LoginBtnStart
                                )
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(LoginBtnStart, LoginBtnMid, LoginBtnEnd)
                                    )
                                )
                                .testTag("login_submit_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (uiState.isLoading) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 2.4.dp,
                                        modifier = Modifier.size(20.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (isHindi) "प्रवेश करें (Login)" else "Enter Portal (Login)",
                                        style = TextStyle(
                                            fontFamily = PoppinsFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            letterSpacing = 0.5.sp,
                                            color = Color.White
                                        )
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Footer: New Account Divider + Registration Card + Copyright
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(LoginGoldBorder)
                    )
                    Text(
                        text = if (isHindi) "नया खाता बनाएं" else "Create New Account",
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = LoginInkMuted
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(1.dp)
                            .background(LoginGoldBorder)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    onClick = onRegisterClick,
                    shape = RoundedCornerShape(18.dp),
                    color = LoginCardBg,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.2.dp, LoginGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .testTag("login_register_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isHindi) "नया पंजीकरण करें" else "New Registration",
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    color = LoginCrimsonTitle
                                )
                            )
                            Text(
                                text = if (isHindi) {
                                    "श्री सनातनम् एवं सनातन सेवा समिति से जुड़ें"
                                } else {
                                    "Join Shri Sanatanam & Sanatan Seva Samiti"
                                },
                                style = TextStyle(
                                    fontFamily = PoppinsFontFamily,
                                    fontSize = 11.5.sp,
                                    color = LoginInkMuted
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(LoginBtnStart, LoginBtnMid))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "© 2026 Shri Sanatanam • Sanatan Seva Samiti",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontSize = 11.5.sp,
                        color = LoginInkMuted.copy(alpha = 0.85f)
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showForgetUsernameDialog) {
        RecoveryModalDialog(
            title = if (isHindi) "युज़रनेम भूल गए?" else "Forgot Username?",
            label = if (isHindi) "पंजीकृत ईमेल या मोबाइल दर्ज करें" else "Enter registered Email or Mobile",
            placeholder = if (isHindi) "ईमेल या मोबाइल नंबर" else "Email or Mobile number",
            submitText = if (isHindi) "युज़रनेम प्राप्त करें" else "Recover Username",
            cancelText = if (isHindi) "बंद करें" else "Close",
            isLoading = uiState.forgetUsernameLoading,
            resultMessage = uiState.forgetUsernameResult,
            isSuccess = uiState.forgetUsernameSuccess,
            onDismiss = { showForgetUsernameDialog = false },
            onSubmit = { contact -> loginViewModel.submitForgetUsername(contact, language) }
        )
    }

    if (showForgetPasswordDialog) {
        RecoveryModalDialog(
            title = if (isHindi) "पासवर्ड भूल गए?" else "Forgot Password?",
            label = if (isHindi) "Username / Email / SSS ID दर्ज करें" else "Enter Username / Email / SSS ID",
            placeholder = "Username / Email / SSS ID",
            submitText = if (isHindi) "रीसेट लिंक भेजें" else "Send Reset Request",
            cancelText = if (isHindi) "बंद करें" else "Close",
            isLoading = uiState.forgetPasswordLoading,
            resultMessage = uiState.forgetPasswordResult,
            isSuccess = uiState.forgetPasswordSuccess,
            onDismiss = { showForgetPasswordDialog = false },
            onSubmit = { id -> loginViewModel.submitForgetPassword(id, language) }
        )
    }
    if (showAccountSwitcher && onSwitchExistingAccount != null) {
        AccountSwitcherDialog(
            accounts = savedAccounts,
            activeAccountKey = activeAccountKey,
            isHindi = isHindi,
            onDismiss = { showAccountSwitcher = false },
            onSelectAccount = { target ->
                showAccountSwitcher = false
                if (onSwitchAccountRequest != null) {
                    onSwitchAccountRequest(target)
                } else {
                    val switched = AccountVault.switchToAccount(context, target.accountKey)
                    savedAccounts = AccountVault.getSavedAccounts(context)
                    activeAccountKey = AccountVault.getActiveAccountKey(context)
                    if (switched != null) {
                        onSwitchExistingAccount(switched)
                    }
                }
            },
            onLogoutAccount = { target ->
                AccountVault.removeAccountByKey(context, target.accountKey)
                savedAccounts = AccountVault.getSavedAccounts(context)
                activeAccountKey = AccountVault.getActiveAccountKey(context)
                if (savedAccounts.isEmpty()) showAccountSwitcher = false
            },
            onAddAccountLogin = { showAccountSwitcher = false },
            onAddAccountRegister = {
                showAccountSwitcher = false
                AccountVault.snapshotActiveSession(context)
                onRegisterClick()
            }
        )
    }
}

@Composable
private fun LoginCreamSunburstBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "login_sunburst")
    val raysRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "login_rays_rot"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LoginBgTop)
            .drawBehind {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(LoginBgTop, LoginBgMid, LoginBgBottom)
                    )
                )

                val center = Offset(size.width / 2f, size.height * 0.22f)
                val maxRadius = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
                val rayCount = 18
                val stepAngle = 360f / rayCount
                rotate(degrees = raysRotation, pivot = center) {
                    for (i in 0 until rayCount) {
                        val startDeg = i * stepAngle
                        val endDeg = startDeg + 10f
                        val startRad = Math.toRadians(startDeg.toDouble())
                        val endRad = Math.toRadians(endDeg.toDouble())
                        val path = Path().apply {
                            moveTo(center.x, center.y)
                            lineTo(
                                center.x + (maxRadius * cos(startRad)).toFloat(),
                                center.y + (maxRadius * sin(startRad)).toFloat()
                            )
                            lineTo(
                                center.x + (maxRadius * cos(endRad)).toFloat(),
                                center.y + (maxRadius * sin(endRad)).toFloat()
                            )
                            close()
                        }
                        drawPath(
                            path = path,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    LoginSunburstAmber.copy(alpha = 0.14f),
                                    LoginBgTop.copy(alpha = 0.0f)
                                ),
                                center = center,
                                radius = maxRadius * 0.65f
                            )
                        )
                    }
                }
            }
    ) {
        content()

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
        ) {
            drawRoundRect(
                color = LoginGoldBorder,
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                style = Stroke(width = 1.4.dp.toPx())
            )
        }
    }
}

@Composable
private fun LoginTopBar(
    language: AppLanguage,
    onBackClick: () -> Unit,
    onToggleLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            onClick = onBackClick,
            shape = CircleShape,
            color = LoginCardBg,
            border = BorderStroke(1.2.dp, LoginGoldBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("login_back_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = LoginCrimsonTitle,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Center 3 indicator dots (middle active kesariya-golden pill)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(LoginGoldBorder)
            )
            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(26.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.horizontalGradient(listOf(LoginBtnStart, LoginSunburstAmber, LoginBtnEnd))
                    )
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(LoginGoldBorder)
            )
        }

        Surface(
            onClick = onToggleLanguage,
            shape = RoundedCornerShape(22.dp),
            color = LoginCardBg,
            border = BorderStroke(1.2.dp, LoginGoldBorder),
            shadowElevation = 3.dp,
            modifier = Modifier
                .defaultMinSize(minWidth = 66.dp, minHeight = 48.dp)
                .testTag("login_language_toggle")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.HI) "हिंदी" else "English",
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = LoginCrimsonTitle
                    )
                )
            }
        }
    }
}

@Composable
private fun LoginCrestHeader(isHindi: Boolean) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            CrestLogoCircle(
                url = PortalUrls.SAMITI_LOGO,
                contentDescription = stringResource(R.string.cd_samiti_image)
            )

            // Golden diamond line between both logos
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .width(72.dp)
                    .padding(horizontal = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.5.dp)
                        .background(LoginSunburstAmber)
                )
                Canvas(modifier = Modifier.size(10.dp)) {
                    val half = size.width / 2f
                    val diamond = Path().apply {
                        moveTo(half, 0f)
                        lineTo(size.width, half)
                        lineTo(half, size.height)
                        lineTo(0f, half)
                        close()
                    }
                    drawPath(path = diamond, color = LoginBtnEnd)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(1.5.dp)
                        .background(LoginSunburstAmber)
                )
            }

            CrestLogoCircle(
                url = PortalUrls.OFFICIAL_LOGO,
                contentDescription = stringResource(R.string.cd_sanatanam_logo),
                fallbackRes = R.drawable.shri_sanatanam_logo
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "SHRI SANATANAM",
            style = TextStyle(
                fontFamily = CinzelDecorativeFontFamily,
                fontWeight = FontWeight.Black,
                fontSize = 22.sp,
                letterSpacing = 1.6.sp,
                color = LoginCrimsonTitle
            ),
            textAlign = TextAlign.Center
        )

        Text(
            text = "SANATAN SEVA SAMITI",
            style = TextStyle(
                fontFamily = PoppinsFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.5.sp,
                letterSpacing = 2.4.sp,
                color = LoginBtnStart
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(LoginBgMid)
                .border(1.dp, LoginGoldBorder, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (isHindi) {
                    "धर्म • संस्कृति • संस्कार • समाजसेवा"
                } else {
                    "Dharma • Culture • Sanskar • Social Service"
                },
                style = TextStyle(
                    fontFamily = PoppinsFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp,
                    color = LoginInkDark
                )
            )
        }
    }
}

@Composable
private fun CrestLogoCircle(
    url: String,
    contentDescription: String,
    fallbackRes: Int? = null
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .shadow(6.dp, CircleShape)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(LoginSunburstAmber, LoginBtnEnd))
            )
            .padding(2.5.dp)
            .clip(CircleShape)
            .background(Color.White)
    ) {
        RemoteCircleImage(
            url = url,
            contentDescription = contentDescription,
            fallbackRes = fallbackRes,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = TextStyle(
            fontFamily = PoppinsFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = LoginInkDark
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun loginFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LoginBtnEnd,
    unfocusedBorderColor = LoginGoldBorder,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    focusedTextColor = LoginInkDark,
    unfocusedTextColor = LoginInkDark,
    cursorColor = LoginBtnStart
)

@Composable
private fun RecoveryModalDialog(
    title: String,
    label: String,
    placeholder: String,
    submitText: String,
    cancelText: String,
    isLoading: Boolean,
    resultMessage: String?,
    isSuccess: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LoginCardBg,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = LoginCrimsonTitle
                    )
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = LoginInkMuted
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = label,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = LoginInkDark
                    )
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(
                            text = placeholder,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontSize = 13.sp,
                                color = LoginInkMuted.copy(alpha = 0.55f)
                            )
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = loginFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (!resultMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSuccess) LoginSuccessBg else LoginErrorBg)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = resultMessage,
                            style = TextStyle(
                                fontFamily = PoppinsFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = if (isSuccess) LoginSuccessText else LoginErrorText
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(input) },
                enabled = !isLoading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = LoginBtnEnd,
                    contentColor = Color.White
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Text(
                        text = submitText,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = cancelText,
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = LoginInkMuted
                    )
                )
            }
        }
    )
}
