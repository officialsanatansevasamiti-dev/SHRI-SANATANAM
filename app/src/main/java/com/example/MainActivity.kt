package com.example

import android.content.Intent
import android.graphics.Color
import android.net.Uri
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.ui.onboarding.AppLanguage
import com.example.ui.onboarding.OnboardingAssets
import com.example.ui.splash.SplashScreen
import com.example.ui.theme.ShriSanatanamTheme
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
                ShriSanatanamEntryFlow(
                    onProceedToLogin = { _ ->
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(OnboardingAssets.LOGIN_REDIRECT_URL)
                            )
                            startActivity(intent)
                        }
                    }
                )
            }
        }
    }
}

private enum class EntryStage {
    SPLASH,
    WELCOME
}

@Composable
fun ShriSanatanamEntryFlow(
    onProceedToLogin: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    var stage by rememberSaveable { mutableStateOf(EntryStage.SPLASH) }

    AnimatedContent(
        targetState = stage,
        transitionSpec = {
            fadeIn(animationSpec = tween(durationMillis = 550)) togetherWith
                fadeOut(animationSpec = tween(durationMillis = 450))
        },
        label = "splash_to_welcome_fade",
        modifier = modifier.fillMaxSize()
    ) { currentStage ->
        when (currentStage) {
            EntryStage.SPLASH -> {
                SplashScreen(
                    onSplashFinished = {
                        stage = EntryStage.WELCOME
                    }
                )
            }

            EntryStage.WELCOME -> {
                WelcomeScreen(
                    onProceedToLogin = onProceedToLogin
                )
            }
        }
    }
}
