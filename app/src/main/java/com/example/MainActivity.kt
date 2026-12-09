package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.RegistrationReceiptData
import com.example.data.SanatanamNetworkClient
import com.example.ui.components.ImperialDharmaShell
import com.example.ui.components.ImperialNavTab
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.granthalay.GranthalayPortalScreen
import com.example.ui.login.LoginScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.registration.RegistrationPortalScreen
import com.example.ui.registration.RegistrationReceiptScreen
import com.example.ui.registration.SamitiRegistrationScreen
import com.example.ui.registration.SanatanamRegistrationScreen
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.ShriSanatanamTheme
import com.example.ui.wallet.InrWalletScreen
import com.example.ui.welcome.WelcomeScreen
import com.example.util.QrAndCardHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            ShriSanatanamTheme {
                ShriSanatanamAppFlow()
            }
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
    DASHBOARD,
    INR_WALLET,
    GRANTHALAY
}

@Composable
fun ShriSanatanamAppFlow(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var stage by rememberSaveable { mutableStateOf(AppStage.SPLASH) }
    var activeLanguage by rememberSaveable { mutableStateOf(AppLanguage.HI) }
    var seedProfile by remember { mutableStateOf<DashboardProfile?>(null) }
    var headerProfile by remember {
        mutableStateOf(SanatanamNetworkClient.loadCachedProfile(context) ?: DashboardProfile())
    }
    var activeReceipt by remember { mutableStateOf<RegistrationReceiptData?>(null) }

    val isAuthenticatedStage = stage == AppStage.DASHBOARD || stage == AppStage.INR_WALLET

    if (isAuthenticatedStage) {
        val syncedProfile = seedProfile ?: headerProfile
        ImperialDharmaShell(
            profile = syncedProfile,
            language = activeLanguage,
            activeTab = ImperialNavTab.HOME,
            onHomeClick = {
                stage = AppStage.DASHBOARD
            },
            onProfileClick = {
                if (stage != AppStage.DASHBOARD) {
                    stage = AppStage.DASHBOARD
                } else {
                    QrAndCardHelper.openExternalUrl(context, PortalUrls.EDIT_PROFILE)
                }
            },
            onOpenGranthalay = {
                stage = AppStage.GRANTHALAY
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
                    AppStage.DASHBOARD -> {
                        DashboardScreen(
                            seedProfile = seedProfile,
                            onOpenInrWallet = {
                                stage = AppStage.INR_WALLET
                            },
                            onOpenGranthalay = {
                                stage = AppStage.GRANTHALAY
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
                                stage = AppStage.DASHBOARD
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
                                stage = AppStage.DASHBOARD
                            } else {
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
                            stage = AppStage.WELCOME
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
                            stage = AppStage.DASHBOARD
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
                                    stage = AppStage.DASHBOARD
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
                        onOpenSanatanamPortal = {
                            stage = AppStage.DASHBOARD
                        },
                        onOpenInrWallet = {
                            stage = AppStage.INR_WALLET
                        }
                    )
                }

                else -> Unit
            }
        }
    }
}
