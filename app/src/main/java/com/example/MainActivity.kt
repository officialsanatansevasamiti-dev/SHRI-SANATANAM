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
import com.example.data.DashboardProfile
import com.example.ui.dashboard.DashboardScreen
import com.example.ui.login.LoginScreen
import com.example.ui.onboarding.AppLanguage
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.ShriSanatanamTheme
import com.example.ui.wallet.InrWalletScreen
import com.example.ui.welcome.WelcomeScreen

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
    DASHBOARD,
    INR_WALLET
}

@Composable
fun ShriSanatanamAppFlow(
    modifier: Modifier = Modifier
) {
    var stage by rememberSaveable { mutableStateOf(AppStage.SPLASH) }
    var activeLanguage by rememberSaveable { mutableStateOf(AppLanguage.HI) }
    var seedProfile by remember { mutableStateOf<DashboardProfile?>(null) }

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
                        stage = AppStage.WELCOME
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
                        stage = AppStage.DASHBOARD
                    }
                )
            }

            AppStage.DASHBOARD -> {
                DashboardScreen(
                    seedProfile = seedProfile,
                    onOpenInrWallet = {
                        stage = AppStage.INR_WALLET
                    },
                    onLoggedOut = {
                        seedProfile = null
                        stage = AppStage.LOGIN
                    }
                )
            }

            AppStage.INR_WALLET -> {
                InrWalletScreen(
                    language = activeLanguage,
                    seedBalance = seedProfile?.inrWallet ?: "0.00",
                    onBalanceUpdated = { newBalance ->
                        seedProfile = seedProfile?.copy(inrWallet = newBalance)
                    },
                    onBackClick = {
                        stage = AppStage.DASHBOARD
                    }
                )
            }
        }
    }
}
