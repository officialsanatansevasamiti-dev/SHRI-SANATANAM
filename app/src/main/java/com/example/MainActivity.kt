package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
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
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ads.AdPlacement
import com.example.ads.BannerContainerStyle
import com.example.ads.InterstitialTransitionSource
import com.example.ads.SanatanamAdConfig
import com.example.ads.SanatanamAdSdk
import com.example.ads.SanatanamAppOpenManager
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamInterstitialManager
import com.example.ads.SanatanamNativePool
import com.example.ads.findHostActivity
import com.example.data.AccountVault
import com.example.data.AppUpdateRepository
import com.example.data.AppUpdateStatus
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.RegisterDeepLinkForm
import com.example.data.RegistrationReceiptData
import com.example.data.SanatanamDeepLinkRouter
import com.example.data.SanatanamDeepLinkTarget
import com.example.data.SanatanamNetworkClient
import com.example.data.SangamDestination
import com.example.ui.components.ForceUpdateBlockingScreen
import com.example.ui.components.ImperialDharmaShell
import com.example.ui.components.ImperialNavTab
import com.example.ui.components.OptionalUpdateDialog
import com.example.ui.components.RemoteCircleImage
import com.example.ui.components.SanatanamComingSoonDialog
import com.example.ui.dashboard.DashBgCream
import com.example.ui.dashboard.DashDarkBhagwa
import com.example.ui.dashboard.DashGold
import com.example.ui.dashboard.DashInkMuted
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.dashboard.DeleteAccountScreen
import com.example.ui.dashboard.EditProfileScreen
import com.example.ui.granthalay.GranthalayPortalScreen
import com.example.ui.login.LoginScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.registration.RegistrationPortalScreen
import com.example.ui.registration.RegistrationReceiptScreen
import com.example.ui.registration.SamitiRegistrationScreen
import com.example.ui.registration.SanatanamRegistrationScreen
import com.example.ui.adcenter.AdCenterScreen
import com.example.ui.astrology.VedicAstrologyScreen
import com.example.ui.samiti.SamitiScreen
import com.example.ui.sangam.SangamPortalScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.ShriSanatanamTheme
import com.example.ui.theme.TiroDevanagariFontFamily
import com.example.ui.wallet.InrWalletScreen
import com.example.ui.welcome.WelcomeScreen
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import com.example.data.SavedAccountSession
import com.example.data.SanatanamRepository
import com.example.ui.components.AccountSwitchOverlay
import com.example.ui.components.AccountSwitchUiPayload
import com.example.util.FirebaseAnalyticsHelper
import com.example.util.NetworkBandwidthHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MainActivity : ComponentActivity() {
    private val deepLinkTargetFlow = MutableStateFlow<SanatanamDeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        FirebaseAnalyticsHelper.init(applicationContext)
        handleIncomingIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            LaunchedEffect(Unit) {
                withContext(Dispatchers.Default) {
                    SanatanamAdSdk.initializeOnce(applicationContext)
                }
                // Preload only App Open ad lazily on startup when Data Saver is off (saves 4G bandwidth)
                if (NetworkBandwidthHelper.shouldPreloadBackgroundAds(applicationContext)) {
                    SanatanamAppOpenManager.preload(applicationContext)
                }
            }
            ShriSanatanamTheme {
                val pendingDeepLink by deepLinkTargetFlow.collectAsStateWithLifecycle()
                ShriSanatanamAppFlow(
                    pendingDeepLink = pendingDeepLink,
                    onConsumeDeepLink = { deepLinkTargetFlow.value = null }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        SanatanamInterstitialManager.onActivityStarted(applicationContext)
        SanatanamAppOpenManager.onActivityStarted(this)
    }

    override fun onDestroy() {
        if (isFinishing) {
            SanatanamAppOpenManager.release()
            SanatanamInterstitialManager.release()
            SanatanamNativePool.releaseAll()
        }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        val parsed = SanatanamDeepLinkRouter.parseIntent(intent)
        if (parsed != null) {
            deepLinkTargetFlow.value = parsed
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
    SANGAM,
    VEDIC_ASTROLOGY,
    SAMITI,
    AD_CENTER,
    DELETE_ACCOUNT,
    EDIT_PROFILE
}

@Composable
fun ShriSanatanamAppFlow(
    pendingDeepLink: SanatanamDeepLinkTarget? = null,
    onConsumeDeepLink: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }
    var stage by rememberSaveable { mutableStateOf(AppStage.SPLASH) }
    var inrWalletReturnStage by rememberSaveable { mutableStateOf(AppStage.DASHBOARD) }
    var astrologyReturnStage by rememberSaveable { mutableStateOf(AppStage.HOME) }
    var granthalayWalletReturnTick by rememberSaveable { mutableStateOf(0) }
    var pendingGranthalayUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var returnToGranthalayAfterLogin by rememberSaveable { mutableStateOf(false) }
    var returnToDashboardAfterLogin by rememberSaveable { mutableStateOf(false) }
    var returnToDashboardOnAddAccount by rememberSaveable { mutableStateOf(false) }
    var lastOpenedGranthalayTargetUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingSangamDestination by remember { mutableStateOf<SangamDestination?>(null) }
    var pendingSangamPostTarget by remember { mutableStateOf<SanatanamDeepLinkTarget.SangamPostOrUser?>(null) }
    var pendingSangamProfileUsername by remember { mutableStateOf<String?>(null) }
    var pendingReferralCode by rememberSaveable { mutableStateOf("") }
    var activeLanguage by rememberSaveable { mutableStateOf(AppLanguage.HI) }
    var seedProfile by remember { mutableStateOf<DashboardProfile?>(null) }
    var headerProfile by remember {
        mutableStateOf(SanatanamNetworkClient.loadCachedProfile(context) ?: DashboardProfile())
    }
    var activeReceipt by remember { mutableStateOf<RegistrationReceiptData?>(null) }
    var showEditProfileComingSoon by remember { mutableStateOf(false) }
    var activeSessionKey by remember { mutableStateOf(AccountVault.getActiveAccountKey(context)) }
    var accountSwitchOverlay by remember { mutableStateOf<AccountSwitchUiPayload?>(null) }

    val coroutineScope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var lastUpdateCheckElapsedMs by remember { mutableLongStateOf(0L) }
    var dismissedOptionalInSession by remember { mutableStateOf(false) }
    var updateStatus by remember {
        mutableStateOf<AppUpdateStatus>(
            AppUpdateRepository.loadCachedConfig(context)?.let { cached ->
                val evaluated = AppUpdateRepository.evaluateUpdateStatus(
                    config = cached,
                    currentVersionCode = BuildConfig.VERSION_CODE,
                    currentVersionName = BuildConfig.VERSION_NAME
                )
                if (evaluated is AppUpdateStatus.ForceUpdateRequired) evaluated else AppUpdateStatus.UpToDate
            } ?: AppUpdateStatus.UpToDate
        )
    }

    fun performLiveUpdateCheck(force: Boolean = false) {
        if (isCheckingUpdate) return
        val nowElapsed = SystemClock.elapsedRealtime()
        if (!force && lastUpdateCheckElapsedMs > 0L &&
            (nowElapsed - lastUpdateCheckElapsedMs) < NetworkBandwidthHelper.UPDATE_CHECK_COOLDOWN_MS
        ) {
            return
        }
        if (!NetworkBandwidthHelper.isOnline(context)) return
        isCheckingUpdate = true
        lastUpdateCheckElapsedMs = nowElapsed
        coroutineScope.launch {
            val latest = AppUpdateRepository.checkForUpdate(
                context = context,
                currentVersionCode = BuildConfig.VERSION_CODE,
                currentVersionName = BuildConfig.VERSION_NAME
            )
            updateStatus = latest
            isCheckingUpdate = false
        }
    }

    fun performAnimatedAccountSwitch(target: SavedAccountSession, navigateToDashboard: Boolean = false) {
        if (accountSwitchOverlay != null) return
        val currentProfile = seedProfile ?: headerProfile
        val fromName = currentProfile.displayName.ifBlank { currentProfile.username.ifBlank { "Account" } }
        val fromHandle = currentProfile.username.ifBlank { currentProfile.identity }
        val fromPhoto = currentProfile.profilePhoto1x1.ifBlank { PortalUrls.FALLBACK_LOGO }
        val toName = target.displayName.ifBlank { target.username.ifBlank { target.accountKey } }
        val toHandle = target.username.ifBlank { target.accountKey }
        val toPhoto = target.photoUrl.ifBlank { PortalUrls.FALLBACK_LOGO }

        accountSwitchOverlay = AccountSwitchUiPayload(
            fromName = fromName,
            fromHandle = fromHandle,
            fromPhotoUrl = fromPhoto,
            toName = toName,
            toHandle = toHandle,
            toPhotoUrl = toPhoto,
            statusText = if (activeLanguage == AppLanguage.HI) {
                "सेशन, कुकीज़ और वॉलेट सुरक्षित रूप से बदले जा रहे हैं..."
            } else {
                "Securely switching session, cookies & wallet..."
            }
        )

        coroutineScope.launch {
            val startMs = SystemClock.elapsedRealtime()
            val switched = withContext(Dispatchers.IO) {
                AccountVault.switchToAccount(context, target.accountKey)
            }
            if (switched != null) {
                activeSessionKey = target.accountKey
                seedProfile = switched
                headerProfile = switched
                when (switched.preferredLanguage.trim().lowercase()) {
                    "hi" -> activeLanguage = AppLanguage.HI
                    "en" -> activeLanguage = AppLanguage.EN
                }
                if (navigateToDashboard) {
                    returnToDashboardOnAddAccount = false
                    returnToDashboardAfterLogin = false
                    stage = AppStage.DASHBOARD
                }

                // Quick live sync under timeout so slow 4G phones never stall
                val freshEpoch = SanatanamNetworkClient.activeSessionEpoch.get()
                val liveSynced = withTimeoutOrNull(1400L) {
                    SanatanamRepository(context).fetchDashboard(
                        expectedEpoch = freshEpoch,
                        expectedAccountKey = target.accountKey
                    ).getOrNull()
                }
                if (liveSynced != null &&
                    SanatanamNetworkClient.activeSessionEpoch.get() == freshEpoch &&
                    AccountVault.getActiveAccountKey(context).equals(target.accountKey, ignoreCase = true)
                ) {
                    seedProfile = liveSynced
                    headerProfile = liveSynced
                }
            }

            // Ensure the Chakra animation plays smoothly for at least ~1.05s
            val elapsed = SystemClock.elapsedRealtime() - startMs
            if (elapsed < 1050L) {
                delay(1050L - elapsed)
            }
            accountSwitchOverlay = null
            if (switched != null) {
                Toast.makeText(
                    context,
                    if (activeLanguage == AppLanguage.HI) {
                        "अब @${switched.username.ifBlank { switched.displayName }} सक्रिय है"
                    } else {
                        "Now active: @${switched.username.ifBlank { switched.displayName }}"
                    },
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        performLiveUpdateCheck(force = true)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                performLiveUpdateCheck(force = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(stage, updateStatus) {
        FirebaseAnalyticsHelper.logScreenView(context, stage.name.lowercase())
        val isForceBlocked = updateStatus is AppUpdateStatus.ForceUpdateRequired
        val allowAppOpen = !isForceBlocked && stage in setOf(
            AppStage.WELCOME,
            AppStage.HOME,
            AppStage.DASHBOARD,
            AppStage.GRANTHALAY,
            AppStage.SANGAM,
            AppStage.VEDIC_ASTROLOGY,
            AppStage.AD_CENTER
        )
        SanatanamAppOpenManager.setCurrentScreenAllowed(allowAppOpen)
    }

    val currentForceStatus = updateStatus as? AppUpdateStatus.ForceUpdateRequired
    if (currentForceStatus != null) {
        ForceUpdateBlockingScreen(
            status = currentForceStatus,
            isHi = activeLanguage == AppLanguage.HI,
            isChecking = isCheckingUpdate,
            onUpdateClick = {
                AppUpdateRepository.openUpdatePage(context, currentForceStatus.config.updateUrl)
            },
            onRecheckClick = { performLiveUpdateCheck(force = true) },
            modifier = modifier
        )
        return
    }

    val currentOptionalStatus = updateStatus as? AppUpdateStatus.OptionalUpdate
    if (currentOptionalStatus != null &&
        !dismissedOptionalInSession &&
        !AppUpdateRepository.isOptionalUpdateDismissed(context, currentOptionalStatus.config.latestVersionCode)
    ) {
        OptionalUpdateDialog(
            status = currentOptionalStatus,
            isHi = activeLanguage == AppLanguage.HI,
            onUpdateClick = {
                AppUpdateRepository.openUpdatePage(context, currentOptionalStatus.config.updateUrl)
            },
            onDismissClick = {
                dismissedOptionalInSession = true
                AppUpdateRepository.dismissOptionalUpdateForVersion(
                    context,
                    currentOptionalStatus.config.latestVersionCode
                )
            }
        )
    }

    fun applyDeepLinkTarget(target: SanatanamDeepLinkTarget, isLoggedIn: Boolean) {
        when (target) {
            is SanatanamDeepLinkTarget.Home -> {
                stage = if (isLoggedIn) AppStage.HOME else AppStage.WELCOME
            }
            is SanatanamDeepLinkTarget.SangamHome -> {
                pendingSangamPostTarget = null
                pendingSangamDestination = SangamDestination.HOME
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.Feed -> {
                pendingSangamPostTarget = null
                pendingSangamDestination = SangamDestination.FEED
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.Drishyam -> {
                pendingSangamPostTarget = null
                pendingSangamDestination = SangamDestination.DRISHYAM
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.Shruti -> {
                pendingSangamPostTarget = null
                pendingSangamDestination = SangamDestination.SHRUTI
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.Search -> {
                pendingSangamPostTarget = null
                pendingSangamDestination = SangamDestination.SEARCH
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.SangamPostOrUser -> {
                pendingSangamDestination = SangamDestination.FEED
                pendingSangamPostTarget = target
                stage = AppStage.SANGAM
            }
            is SanatanamDeepLinkTarget.Login -> {
                returnToGranthalayAfterLogin = false
                returnToDashboardAfterLogin = false
                stage = AppStage.LOGIN
            }
            is SanatanamDeepLinkTarget.Register -> {
                pendingReferralCode = target.referralCode
                stage = when (target.form) {
                    RegisterDeepLinkForm.HUB -> AppStage.REGISTER_HUB
                    RegisterDeepLinkForm.SANATANAM -> AppStage.REGISTER_SANATANAM
                    RegisterDeepLinkForm.SAMITI -> AppStage.REGISTER_SAMITI
                }
            }
            is SanatanamDeepLinkTarget.Dashboard -> {
                if (isLoggedIn) {
                    returnToDashboardAfterLogin = false
                    stage = AppStage.DASHBOARD
                } else {
                    returnToDashboardAfterLogin = true
                    stage = AppStage.LOGIN
                }
            }
            is SanatanamDeepLinkTarget.Granthalay -> {
                pendingGranthalayUrl = target.bookTarget.url
                lastOpenedGranthalayTargetUrl = target.bookTarget.url
                stage = AppStage.GRANTHALAY
            }
            is SanatanamDeepLinkTarget.VedicAstrology -> {
                astrologyReturnStage = if (isLoggedIn) AppStage.HOME else AppStage.WELCOME
                stage = AppStage.VEDIC_ASTROLOGY
            }
        }
    }

    LaunchedEffect(pendingDeepLink, stage) {
        if (pendingDeepLink != null && stage != AppStage.SPLASH) {
            applyDeepLinkTarget(pendingDeepLink, SanatanamNetworkClient.isLoggedIn(context))
            onConsumeDeepLink()
        }
    }

    if (showEditProfileComingSoon) {
        SanatanamComingSoonDialog(
            featureTitle = if (activeLanguage == AppLanguage.HI) "प्रोफ़ाइल संपादन (Edit Profile)" else "Edit Profile",
            isHindi = activeLanguage == AppLanguage.HI,
            onDismiss = { showEditProfileComingSoon = false }
        )
    }

    val isAuthenticatedStage = stage == AppStage.HOME ||
        stage == AppStage.DASHBOARD ||
        stage == AppStage.INR_WALLET ||
        stage == AppStage.SAMITI

    LaunchedEffect(isAuthenticatedStage) {
        if (isAuthenticatedStage && NetworkBandwidthHelper.shouldPreloadBackgroundAds(context)) {
            SanatanamInterstitialManager.preload(context)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    if (isAuthenticatedStage) {
        val syncedProfile = seedProfile ?: headerProfile
        BackHandler(enabled = stage == AppStage.DASHBOARD || stage == AppStage.INR_WALLET || stage == AppStage.SAMITI) {
            if (stage == AppStage.INR_WALLET) {
                if (inrWalletReturnStage == AppStage.GRANTHALAY) {
                    granthalayWalletReturnTick++
                }
                stage = inrWalletReturnStage
            } else {
                stage = AppStage.HOME
            }
        }
        ImperialDharmaShell(
            profile = syncedProfile,
            language = activeLanguage,
            activeTab = if (stage == AppStage.SAMITI) ImperialNavTab.SAMITI else ImperialNavTab.HOME,
            onHomeClick = {
                if (stage == AppStage.DASHBOARD) {
                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_HOME) {
                        stage = AppStage.HOME
                    }
                } else {
                    stage = AppStage.HOME
                }
            },
            onProfileClick = {
                if (stage == AppStage.HOME) {
                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_DASHBOARD) {
                        stage = AppStage.DASHBOARD
                    }
                } else if (stage != AppStage.DASHBOARD) {
                    stage = AppStage.DASHBOARD
                } else {
                    stage = AppStage.EDIT_PROFILE
                }
            },
            onOpenGranthalay = {
                if (stage != AppStage.INR_WALLET) {
                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_GRANTHALAY) {
                        stage = AppStage.GRANTHALAY
                    }
                } else {
                    stage = AppStage.GRANTHALAY
                }
            },
            onOpenSangam = {
                SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_SANGAM) {
                    stage = AppStage.SANGAM
                }
            },
            onOpenAstrology = {
                astrologyReturnStage = stage
                SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_ASTROLOGY) {
                    stage = AppStage.VEDIC_ASTROLOGY
                }
            },
            onOpenSamiti = {
                stage = AppStage.SAMITI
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
                        key(activeSessionKey) {
                            DashboardScreen(
                                seedProfile = seedProfile,
                                onOpenInrWallet = {
                                    inrWalletReturnStage = AppStage.DASHBOARD
                                    stage = AppStage.INR_WALLET
                                },
                                onOpenGranthalay = {
                                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_GRANTHALAY) {
                                        pendingGranthalayUrl = null
                                        stage = AppStage.GRANTHALAY
                                    }
                                },
                                onOpenGranthalayUrl = { url ->
                                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_GRANTHALAY) {
                                        pendingGranthalayUrl = url
                                        stage = AppStage.GRANTHALAY
                                    }
                                },
                                onOpenSangam = {
                                    SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_SANGAM) {
                                        stage = AppStage.SANGAM
                                    }
                                },
                                onOpenAdCenter = {
                                    stage = AppStage.AD_CENTER
                                },
                                onOpenDeleteAccount = {
                                    stage = AppStage.DELETE_ACCOUNT
                                },
                                onOpenEditProfile = {
                                    stage = AppStage.EDIT_PROFILE
                                },
                                onAccountSwitched = { next ->
                                    activeSessionKey = AccountVault.getActiveAccountKey(context)
                                    seedProfile = next
                                    headerProfile = next
                                    when (next.preferredLanguage.trim().lowercase()) {
                                        "hi" -> activeLanguage = AppLanguage.HI
                                        "en" -> activeLanguage = AppLanguage.EN
                                    }
                                },
                                onSwitchAccountRequest = { target ->
                                    performAnimatedAccountSwitch(target, navigateToDashboard = false)
                                },
                                onAddAccountLogin = {
                                    returnToDashboardAfterLogin = true
                                    returnToDashboardOnAddAccount = true
                                    stage = AppStage.LOGIN
                                },
                                onAddAccountRegister = {
                                    AccountVault.snapshotActiveSession(context)
                                    returnToDashboardOnAddAccount = true
                                    stage = AppStage.REGISTER_HUB
                                },
                                onProfileSynced = { synced ->
                                    if (AccountVault.isMatchingActiveAccount(context, synced)) {
                                        headerProfile = synced
                                        seedProfile = synced
                                        when (synced.preferredLanguage.trim().lowercase()) {
                                            "hi" -> activeLanguage = AppLanguage.HI
                                            "en" -> activeLanguage = AppLanguage.EN
                                        }
                                    }
                                },
                                onLoggedOut = {
                                    activeSessionKey = ""
                                    seedProfile = null
                                    headerProfile = DashboardProfile()
                                    returnToDashboardOnAddAccount = false
                                    stage = AppStage.LOGIN
                                }
                            )
                        }
                    }

                    AppStage.INR_WALLET -> {
                        key(activeSessionKey) {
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
                    }

                    AppStage.SAMITI -> {
                        SamitiScreen(
                            onBackClick = {
                                stage = AppStage.HOME
                            },
                            onOpenOrgProfile = { orgUsername ->
                                pendingSangamProfileUsername = orgUsername
                                stage = AppStage.SANGAM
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
                            val isLoggedIn = SanatanamNetworkClient.isLoggedIn(context)
                            if (isLoggedIn) {
                                val cached = SanatanamNetworkClient.loadCachedProfile(context)
                                if (cached != null) {
                                    seedProfile = cached
                                    headerProfile = cached
                                    when (cached.preferredLanguage.trim().lowercase()) {
                                        "hi" -> activeLanguage = AppLanguage.HI
                                        "en" -> activeLanguage = AppLanguage.EN
                                    }
                                }
                            }
                            if (pendingDeepLink != null) {
                                applyDeepLinkTarget(pendingDeepLink, isLoggedIn)
                                onConsumeDeepLink()
                            } else {
                                stage = if (isLoggedIn) AppStage.HOME else AppStage.WELCOME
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
                            if (returnToDashboardOnAddAccount && SanatanamNetworkClient.isLoggedIn(context)) {
                                returnToDashboardOnAddAccount = false
                                returnToDashboardAfterLogin = false
                                stage = AppStage.DASHBOARD
                            } else if (returnToGranthalayAfterLogin) {
                                returnToGranthalayAfterLogin = false
                                stage = AppStage.GRANTHALAY
                            } else {
                                returnToDashboardAfterLogin = false
                                stage = AppStage.WELCOME
                            }
                        },
                        onSwitchExistingAccount = { switched ->
                            activeSessionKey = AccountVault.getActiveAccountKey(context)
                            returnToDashboardOnAddAccount = false
                            returnToDashboardAfterLogin = false
                            seedProfile = switched
                            headerProfile = switched
                            when (switched.preferredLanguage.trim().lowercase()) {
                                "hi" -> activeLanguage = AppLanguage.HI
                                "en" -> activeLanguage = AppLanguage.EN
                            }
                            stage = AppStage.DASHBOARD
                        },
                        onSwitchAccountRequest = { target ->
                            performAnimatedAccountSwitch(target, navigateToDashboard = true)
                        },
                        onLoginSuccess = { lang, profile ->
                            activeSessionKey = AccountVault.getActiveAccountKey(context)
                            returnToDashboardOnAddAccount = false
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
                            } else if (returnToDashboardAfterLogin) {
                                returnToDashboardAfterLogin = false
                                stage = AppStage.DASHBOARD
                            } else {
                                stage = AppStage.HOME
                            }
                        },
                        onRegisterClick = {
                            AccountVault.snapshotActiveSession(context)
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
                            if (returnToDashboardOnAddAccount && SanatanamNetworkClient.isLoggedIn(context)) {
                                returnToDashboardOnAddAccount = false
                                stage = AppStage.DASHBOARD
                            } else {
                                stage = AppStage.LOGIN
                            }
                        }
                    )
                }

                AppStage.REGISTER_SAMITI -> {
                    SamitiRegistrationScreen(
                        initialLanguage = activeLanguage,
                        initialReferralCode = pendingReferralCode,
                        onBackToHub = {
                            stage = AppStage.REGISTER_HUB
                        },
                        onRegistrationSuccess = { receipt ->
                            pendingReferralCode = ""
                            activeReceipt = receipt
                            stage = AppStage.REGISTER_RECEIPT
                        }
                    )
                }

                AppStage.REGISTER_SANATANAM -> {
                    SanatanamRegistrationScreen(
                        initialLanguage = activeLanguage,
                        initialReferralCode = pendingReferralCode,
                        onBackToHub = {
                            stage = AppStage.REGISTER_HUB
                        },
                        onRegistrationSuccess = { receipt ->
                            pendingReferralCode = ""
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
                                    AccountVault.snapshotActiveSession(context)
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
                                    val identifier = receipt.username.ifBlank { receipt.email }
                                    val saveResult = AccountVault.upsertAndActivate(
                                        context = context,
                                        profile = newProfile,
                                        authIdentifier = identifier,
                                        authPassword = receipt.password,
                                        cookies = null
                                    )
                                    returnToDashboardOnAddAccount = false
                                    if (saveResult.limitReached) {
                                        Toast.makeText(
                                            context,
                                            "अधिकतम ${AccountVault.MAX_SAVED_ACCOUNTS} खाते पहले से जुड़े हैं। नए खाते के लिए पहले किसी एक को लॉगआउट करें।",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        stage = AppStage.LOGIN
                                    } else {
                                        activeSessionKey = AccountVault.getActiveAccountKey(context)
                                        seedProfile = newProfile
                                        headerProfile = newProfile
                                        stage = AppStage.HOME
                                    }
                                } else {
                                    returnToDashboardOnAddAccount = false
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
                            SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_HOME) {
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
                            SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_HOME) {
                                stage = if (SanatanamNetworkClient.isLoggedIn(context)) {
                                    AppStage.HOME
                                } else {
                                    AppStage.WELCOME
                                }
                            }
                        },
                        onOpenDashboard = {
                            if (SanatanamNetworkClient.isLoggedIn(context)) {
                                SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_DASHBOARD) {
                                    stage = AppStage.DASHBOARD
                                }
                            } else {
                                returnToDashboardAfterLogin = true
                                stage = AppStage.LOGIN
                            }
                        },
                        onOpenLogin = {
                            stage = AppStage.LOGIN
                        },
                        initialDestination = pendingSangamDestination,
                        initialPostTarget = pendingSangamPostTarget,
                        initialProfileUsername = pendingSangamProfileUsername,
                        onDeepLinkConsumed = {
                            pendingSangamDestination = null
                            pendingSangamPostTarget = null
                            pendingSangamProfileUsername = null
                        }
                    )
                }

                AppStage.VEDIC_ASTROLOGY -> {
                    VedicAstrologyScreen(
                        initialLanguage = activeLanguage,
                        onLanguageChange = { activeLanguage = it },
                        onBackClick = {
                            stage = if (astrologyReturnStage == AppStage.VEDIC_ASTROLOGY) {
                                if (SanatanamNetworkClient.isLoggedIn(context)) AppStage.HOME else AppStage.WELCOME
                            } else {
                                astrologyReturnStage
                            }
                        },
                        onOpenAppHome = {
                            SanatanamInterstitialManager.showOnNaturalTransition(hostActivity, InterstitialTransitionSource.NAV_HOME) {
                                stage = if (SanatanamNetworkClient.isLoggedIn(context)) {
                                    AppStage.HOME
                                } else {
                                    AppStage.WELCOME
                                }
                            }
                        }
                    )
                }

                AppStage.AD_CENTER -> {
                    AdCenterScreen(
                        onBackClick = {
                            stage = AppStage.DASHBOARD
                        }
                    )
                }

                AppStage.DELETE_ACCOUNT -> {
                    DeleteAccountScreen(
                        profile = seedProfile ?: headerProfile,
                        onBackClick = {
                            stage = AppStage.DASHBOARD
                        },
                        onAccountDeleted = {
                            val nextProfile = if (SanatanamNetworkClient.isLoggedIn(context)) {
                                SanatanamNetworkClient.loadCachedProfile(context)
                            } else null
                            returnToDashboardAfterLogin = false
                            returnToGranthalayAfterLogin = false
                            returnToDashboardOnAddAccount = false
                            if (nextProfile != null) {
                                seedProfile = nextProfile
                                headerProfile = nextProfile
                                stage = AppStage.DASHBOARD
                            } else {
                                seedProfile = null
                                headerProfile = DashboardProfile()
                                stage = AppStage.LOGIN
                            }
                        }
                    )
                }

                AppStage.EDIT_PROFILE -> {
                    EditProfileScreen(
                        profile = seedProfile ?: headerProfile,
                        onBackClick = {
                            stage = AppStage.DASHBOARD
                        },
                        onProfileSaved = { updated ->
                            seedProfile = updated
                            headerProfile = updated
                        },
                        onForgotPasswordClick = {
                            stage = AppStage.LOGIN
                        },
                        onSessionExpired = {
                            seedProfile = null
                            headerProfile = DashboardProfile()
                            stage = AppStage.LOGIN
                        }
                    )
                }

                else -> Unit
            }
        }
    }

    AnimatedVisibility(
        visible = accountSwitchOverlay != null,
        enter = fadeIn(animationSpec = tween(durationMillis = 160)),
        exit = fadeOut(animationSpec = tween(durationMillis = 220))
    ) {
        accountSwitchOverlay?.let { payload ->
            AccountSwitchOverlay(
                payload = payload,
                isHindi = activeLanguage == AppLanguage.HI
            )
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
        SanatanamBannerAd(
            adUnitId = SanatanamAdConfig.BANNER_HOME_AD_UNIT_ID,
            placement = AdPlacement.HOME_MAIN,
            style = BannerContainerStyle.COMPACT_BAR,
            sizeMode = com.example.ads.BannerSizeMode.COMPACT_BANNER,
            backgroundColor = DashBgCream,
            testTag = "home_official_banner_ad",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 2.dp)
        )
    }
}
