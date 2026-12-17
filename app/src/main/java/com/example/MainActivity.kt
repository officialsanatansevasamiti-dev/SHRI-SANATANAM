package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdMobBanner
import com.example.ads.AdMobInterstitialManager
import com.example.ads.AdMobManager
import com.example.ads.findHostActivity
import com.example.data.BookPinLaunchTarget
import com.example.data.DashboardProfile
import com.example.data.GranthalayPinStore
import com.example.data.PortalUrls
import com.example.data.RegistrationReceiptData
import com.example.data.SanatanamNetworkClient
import com.example.ui.components.ImperialDharmaShell
import com.example.ui.components.ImperialNavTab
import com.example.ui.components.RemoteCircleImage
import com.example.ui.components.SanatanamComingSoonDialog
import com.example.ui.dashboard.DashBgCream
import com.example.ui.dashboard.DashDarkBhagwa
import com.example.ui.dashboard.DashGold
import com.example.ui.dashboard.DashInkMuted
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.granthalay.GranthalayPortalScreen
import com.example.ui.login.LoginScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.registration.RegistrationPortalScreen
import com.example.ui.registration.RegistrationReceiptScreen
import com.example.ui.registration.SamitiRegistrationScreen
import com.example.ui.registration.SanatanamRegistrationScreen
import com.example.ui.sangam.SangamPortalScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.ShriSanatanamTheme
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.ui.wallet.InrWalletScreen
import com.example.ui.welcome.WelcomeScreen
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val deepLinkTargetFlow = MutableStateFlow<BookPinLaunchTarget?>(null)
    private val appHomeDeepLinkFlow = MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        AdMobManager.initializeOnce(applicationContext)
        AdMobInterstitialManager.preload(applicationContext)
        setContent {
            ShriSanatanamTheme {
                val deepLinkTarget by deepLinkTargetFlow.collectAsStateWithLifecycle()
                val appHomeDeepLink by appHomeDeepLinkFlow.collectAsStateWithLifecycle()
                ShriSanatanamAppFlow(
                    deepLinkBookTarget = deepLinkTarget,
                    onConsumeDeepLinkBookTarget = { deepLinkTargetFlow.value = null },
                    appHomeDeepLink = appHomeDeepLink,
                    onConsumeAppHomeDeepLink = { appHomeDeepLinkFlow.value = false }
                )
            }
        }
    }

    override fun onDestroy() {
        AdMobInterstitialManager.onActivityDestroyed(this)
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val target = GranthalayPinStore.extractBookTargetFromIntent(intent)
        if (target != null) {
            deepLinkTargetFlow.value = target
            return
        }
        if (GranthalayPinStore.extractAppHomeDeepLink(intent)) {
            appHomeDeepLinkFlow.value = true
        }
    }
}

private enum class AppStage {
    SPLASH,
    WELCOME,
    LOGIN,
    REGISTER_HUB,
    REGISTER_SAMITI,
    REGISTER_SANATANAM,
    REGISTER_RECEIPT,
    HOME,
    DASHBOARD,
    INR_WALLET,
    GRANTHALAY,
    SANGAM
}

@Composable
fun ShriSanatanamAppFlow(
    deepLinkBookTarget: BookPinLaunchTarget? = null,
    onConsumeDeepLinkBookTarget: () -> Unit = {},
    appHomeDeepLink: Boolean = false,
    onConsumeAppHomeDeepLink: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }
    var stage by rememberSaveable { mutableStateOf(AppStage.SPLASH) }
    var inrWalletReturnStage by rememberSaveable { mutableStateOf(AppStage.DASHBOARD) }
    var granthalayWalletReturnTick by rememberSaveable { mutableStateOf(0) }
    var pendingGranthalayUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var returnToGranthalayAfterLogin by rememberSaveable { mutableStateOf(false) }
    var lastOpenedGranthalayTargetUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var activeLanguage by rememberSaveable { mutableStateOf(AppLanguage.HI) }
    var seedProfile by remember { mutableStateOf<DashboardProfile?>(null) }
    var headerProfile by remember {
        mutableStateOf(SanatanamNetworkClient.loadCachedProfile(context) ?: DashboardProfile())
    }
    var activeReceipt by remember { mutableStateOf<RegistrationReceiptData?>(null) }
    var showEditProfileComingSoon by remember { mutableStateOf(false) }

    LaunchedEffect(deepLinkBookTarget, appHomeDeepLink, stage) {
        if (deepLinkBookTarget != null && stage != AppStage.SPLASH) {
            pendingGranthalayUrl = deepLinkBookTarget.url
            lastOpenedGranthalayTargetUrl = deepLinkBookTarget.url
            stage = AppStage.GRANTHALAY
            onConsumeDeepLinkBookTarget()
        } else if (appHomeDeepLink && stage != AppStage.SPLASH) {
            stage = if (SanatanamNetworkClient.isLoggedIn(context)) AppStage.HOME else AppStage.WELCOME
            onConsumeAppHomeDeepLink()
        }
    }

    if (showEditProfileComingSoon) {
        SanatanamComingSoonDialog(
            featureTitle = if (activeLanguage == AppLanguage.HI) "प्रोफ़ाइल संपादन (Edit Profile)" else "Edit Profile",
            isHindi = activeLanguage == AppLanguage.HI,
            onDismiss = { showEditProfileComingSoon = false }
        )
    }

    val isAuthenticatedStage = stage == AppStage.HOME || stage == AppStage.DASHBOARD || stage == AppStage.INR_WALLET

    if (isAuthenticatedStage) {
        val syncedProfile = seedProfile ?: headerProfile
        BackHandler(enabled = stage == AppStage.DASHBOARD || stage == AppStage.INR_WALLET) {
            if (stage == AppStage.INR_WALLET) {
                if (inrWalletReturnStage == AppStage.GRANTHALAY) {
                    granthalayWalletReturnTick++
                }
                stage = inrWalletReturnStage
            } else {
                AdMobInterstitialManager.showIfEligible(hostActivity) {
                    stage = AppStage.HOME
                }
            }
        }
        ImperialDharmaShell(
            profile = syncedProfile,
            language = activeLanguage,
            activeTab = ImperialNavTab.HOME,
            onHomeClick = {
                if (stage == AppStage.DASHBOARD) {
                    AdMobInterstitialManager.showIfEligible(hostActivity) {
                        stage = AppStage.HOME
                    }
                } else {
                    stage = AppStage.HOME
                }
            },
            onProfileClick = {
                if (stage == AppStage.HOME) {
                    AdMobInterstitialManager.showIfEligible(hostActivity) {
                        stage = AppStage.DASHBOARD
                    }
                } else if (stage != AppStage.DASHBOARD) {
                    stage = AppStage.DASHBOARD
                } else {
                    showEditProfileComingSoon = true
                }
            },
            onOpenGranthalay = {
                if (stage != AppStage.INR_WALLET) {
                    AdMobInterstitialManager.showIfEligible(hostActivity) {
                        stage = AppStage.GRANTHALAY
                    }
                } else {
                    stage = AppStage.GRANTHALAY
                }
            },
            onOpenSangam = {
                AdMobInterstitialManager.showIfEligible(hostActivity) {
                    stage = AppStage.SANGAM
                }
            },
            modifier = modifier.fillMaxSize()
        ) {
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(animationSpec = tween(durationMillis = 180)) togetherWith
                        fadeOut(animationSpec = tween(durationMillis = 140))
                },
                label = "auth_stage_transition",
                modifier = Modifier.fillMaxSize()
            ) { authStage ->
                when (authStage) {
                    AppStage.HOME -> {
                        EmptySanatanamHomeCanvas(language = activeLanguage)
                    }

                    AppStage.DASHBOARD -> {
                        DashboardScreen(
                            seedProfile = seedProfile,
                            onOpenInrWallet = {
                                inrWalletReturnStage = AppStage.DASHBOARD
                                stage = AppStage.INR_WALLET
                            },
                            onOpenGranthalay = {
                                AdMobInterstitialManager.showIfEligible(hostActivity) {
                                    pendingGranthalayUrl = null
                                    stage = AppStage.GRANTHALAY
                                }
                            },
                            onOpenGranthalayUrl = { url ->
                                AdMobInterstitialManager.showIfEligible(hostActivity) {
                                    pendingGranthalayUrl = url
                                    stage = AppStage.GRANTHALAY
                                }
                            },
                            onOpenSangam = {
                                AdMobInterstitialManager.showIfEligible(hostActivity) {
                                    stage = AppStage.SANGAM
                                }
                            },
                            onProfileSynced = { synced ->
                                headerProfile = synced
                                seedProfile = synced
                                when (synced.preferredLanguage.trim().lowercase()) {
                                    "hi" -> activeLanguage = AppLanguage.HI
                                    "en" -> activeLanguage = AppLanguage.EN
                                }
                            },
                            onLoggedOut = {
                                seedProfile = null
                                headerProfile = DashboardProfile()
                                stage = AppStage.LOGIN
                            }
                        )
                    }

                    AppStage.INR_WALLET -> {
                        InrWalletScreen(
                            language = activeLanguage,
                            seedBalance = syncedProfile.inrWallet.ifBlank { "0.00" },
                            onBalanceUpdated = { newBalance ->
                                seedProfile = (seedProfile ?: headerProfile).copy(inrWallet = newBalance)
                                headerProfile = headerProfile.copy(inrWallet = newBalance)
                            },
                            onBackClick = {
                                if (inrWalletReturnStage == AppStage.GRANTHALAY) {
                                    granthalayWalletReturnTick++
                                }
                                stage = inrWalletReturnStage
                            }
                        )
                    }

                    else -> Unit
                }
            }
        }
    } else {
        AnimatedContent(
            targetState = stage,
            transitionSpec = {
                fadeIn(animationSpec = tween(durationMillis = 200)) togetherWith
                    fadeOut(animationSpec = tween(durationMillis = 160))
            },
            label = "app_stage_transition",
            modifier = modifier.fillMaxSize()
        ) { currentStage ->
            when (currentStage) {
                AppStage.SPLASH -> {
                    SplashScreen(
                        onSplashFinished = {
                            if (SanatanamNetworkClient.isLoggedIn(context)) {
                                val cached = SanatanamNetworkClient.loadCachedProfile(context)
                                if (cached != null) {
                                    seedProfile = cached
                                    headerProfile = cached
                                    when (cached.preferredLanguage.trim().lowercase()) {
                                        "hi" -> activeLanguage = AppLanguage.HI
                                        "en" -> activeLanguage = AppLanguage.EN
                                    }
                                }
                                if (deepLinkBookTarget != null) {
                                    pendingGranthalayUrl = deepLinkBookTarget.url
                                    lastOpenedGranthalayTargetUrl = deepLinkBookTarget.url
                                    onConsumeDeepLinkBookTarget()
                                    stage = AppStage.GRANTHALAY
                                } else {
                                    if (appHomeDeepLink) onConsumeAppHomeDeepLink()
                                    stage = AppStage.HOME
                                }
                            } else if (deepLinkBookTarget != null) {
                                // Allow opening public books from Home Screen shortcut/widget even before login;
                                // private/paid books retain backend auth/purchase enforcement.
                                pendingGranthalayUrl = deepLinkBookTarget.url
                                lastOpenedGranthalayTargetUrl = deepLinkBookTarget.url
                                onConsumeDeepLinkBookTarget()
                                stage = AppStage.GRANTHALAY
                            } else {
                                if (appHomeDeepLink) onConsumeAppHomeDeepLink()
                                stage = AppStage.WELCOME
                            }
                        }
                    )
                }

                AppStage.WELCOME -> {
                    WelcomeScreen(
                        onProceedToLogin = { selectedLang ->
                            activeLanguage = selectedLang
                            stage = AppStage.LOGIN
                        }
                    )
                }

                AppStage.LOGIN -> {
                    LoginScreen(
                        initialLanguage = activeLanguage,
                        onBackClick = {
                            if (returnToGranthalayAfterLogin) {
                                returnToGranthalayAfterLogin = false
                                stage = AppStage.GRANTHALAY
                            } else {
                                stage = AppStage.WELCOME
                            }
                        },
                        onLoginSuccess = { lang, profile ->
                            activeLanguage = when (profile?.preferredLanguage?.trim()?.lowercase()) {
                                "hi" -> AppLanguage.HI
                                "en" -> AppLanguage.EN
                                else -> lang
                            }
                            seedProfile = profile
                            if (profile != null) {
                                headerProfile = profile
                            }
                            if (returnToGranthalayAfterLogin) {
                                returnToGranthalayAfterLogin = false
                                if (pendingGranthalayUrl.isNullOrBlank() && !lastOpenedGranthalayTargetUrl.isNullOrBlank()) {
                                    pendingGranthalayUrl = lastOpenedGranthalayTargetUrl
                                }
                                stage = AppStage.GRANTHALAY
                            } else {
                                stage = AppStage.HOME
                            }
                        },
                        onRegisterClick = {
                            stage = AppStage.REGISTER_HUB
                        }
                    )
                }

                AppStage.REGISTER_HUB -> {
                    RegistrationPortalScreen(
                        initialLanguage = activeLanguage,
                        onLanguageChange = { activeLanguage = it },
                        onOpenSamitiRegistration = {
                            stage = AppStage.REGISTER_SAMITI
                        },
                        onOpenSanatanamRegistration = {
                            stage = AppStage.REGISTER_SANATANAM
                        },
                        onBackClick = {
                            stage = AppStage.LOGIN
                        }
                    )
                }

                AppStage.REGISTER_SAMITI -> {
                    SamitiRegistrationScreen(
                        initialLanguage = activeLanguage,
                        onBackToHub = {
                            stage = AppStage.REGISTER_HUB
                        },
                        onRegistrationSuccess = { receipt ->
                            activeReceipt = receipt
                            stage = AppStage.REGISTER_RECEIPT
                        }
                    )
                }

                AppStage.REGISTER_SANATANAM -> {
                    SanatanamRegistrationScreen(
                        initialLanguage = activeLanguage,
                        onBackToHub = {
                            stage = AppStage.REGISTER_HUB
                        },
                        onRegistrationSuccess = { receipt ->
                            activeReceipt = receipt
                            stage = AppStage.REGISTER_RECEIPT
                        }
                    )
                }

                AppStage.REGISTER_RECEIPT -> {
                    val receipt = activeReceipt
                    if (receipt != null) {
                        RegistrationReceiptScreen(
                            receipt = receipt,
                            onGoToPortal = {
                                if (receipt.registrationType == com.example.data.RegistrationType.SANATANAM) {
                                    val newProfile = DashboardProfile(
                                        naamHindi = receipt.fullName,
                                        nameEnglish = receipt.fullName,
                                        username = receipt.username,
                                        email = receipt.email,
                                        profilePhoto1x1 = PortalUrls.resolveAssetUrl(
                                            receipt.profilePhotoPathOrUrl,
                                            PortalUrls.FALLBACK_LOGO
                                        ),
                                        preferredLanguage = if (activeLanguage == AppLanguage.HI) "hi" else "en"
                                    )
                                    seedProfile = newProfile
                                    headerProfile = newProfile
                                    SanatanamNetworkClient.saveCachedProfile(context, newProfile)
                                    SanatanamNetworkClient.setLoggedIn(
                                        context = context,
                                        identifier = receipt.username.ifBlank { receipt.email },
                                        password = receipt.password
                                    )
                                    stage = AppStage.HOME
                                } else {
                                    stage = AppStage.LOGIN
                                }
                            }
                        )
                    } else {
                        stage = AppStage.LOGIN
                    }
                }

                AppStage.GRANTHALAY -> {
                    GranthalayPortalScreen(
                        walletReturnRefreshTick = granthalayWalletReturnTick,
                        initialOpenUrl = pendingGranthalayUrl,
                        onInitialUrlConsumed = { pendingGranthalayUrl = null },
                        onWalletUpdated = { newBalance ->
                            seedProfile = (seedProfile ?: headerProfile).copy(inrWallet = newBalance)
                            headerProfile = headerProfile.copy(inrWallet = newBalance)
                        },
                        onRequireLogin = {
                            returnToGranthalayAfterLogin = true
                            stage = AppStage.LOGIN
                        },
                        onOpenSanatanamPortal = {
                            AdMobInterstitialManager.showIfEligible(hostActivity) {
                                stage = if (SanatanamNetworkClient.isLoggedIn(context)) {
                                    AppStage.HOME
                                } else {
                                    AppStage.WELCOME
                                }
                            }
                        },
                        onOpenInrWallet = {
                            if (SanatanamNetworkClient.isLoggedIn(context)) {
                                inrWalletReturnStage = AppStage.GRANTHALAY
                                stage = AppStage.INR_WALLET
                            } else {
                                returnToGranthalayAfterLogin = true
                                stage = AppStage.LOGIN
                            }
                        }
                    )
                }

                AppStage.SANGAM -> {
                    SangamPortalScreen(
                        onOpenSanatanamHome = {
                            AdMobInterstitialManager.showIfEligible(hostActivity) {
                                stage = if (SanatanamNetworkClient.isLoggedIn(context)) {
                                    AppStage.HOME
                                } else {
                                    AppStage.WELCOME
                                }
                            }
                        },
                        onOpenDashboard = {
                            if (SanatanamNetworkClient.isLoggedIn(context)) {
                                AdMobInterstitialManager.showIfEligible(hostActivity) {
                                    stage = AppStage.DASHBOARD
                                }
                            } else {
                                stage = AppStage.LOGIN
                            }
                        },
                        onOpenLogin = {
                            stage = AppStage.LOGIN
                        }
                    )
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun EmptySanatanamHomeCanvas(language: AppLanguage) {
    val isHi = language == AppLanguage.HI
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DashBgCream)
            .testTag("empty_home_canvas")
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(DashGold)
                        .padding(2.5.dp)
                        .clip(CircleShape)
                ) {
                    RemoteCircleImage(
                        url = PortalUrls.OFFICIAL_LOGO,
                        contentDescription = "Shri Sanatanam",
                        fallbackRes = R.drawable.shri_sanatanam_logo,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "॥ श्री सनातनम् ॥",
                    style = TextStyle(
                        fontFamily = TiroDevanagariFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp,
                        lineHeight = 30.sp,
                        color = DashDarkBhagwa
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isHi) {
                        "मुख्य होम पृष्ठ जल्द ही आ रहा है"
                    } else {
                        "Main Home Page — Coming Soon"
                    },
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = DashInkMuted
                    ),
                    textAlign = TextAlign.Center
                )
            }
        }
        AdMobBanner(
            backgroundColor = DashBgCream,
            testTag = "home_ad_banner"
        )
    }
}
