package com.example.util

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics

object FirebaseAnalyticsHelper {
    @Volatile
    private var analytics: FirebaseAnalytics? = null

    fun init(context: Context) {
        val appContext = context.applicationContext
        if (analytics != null) return
        synchronized(this) {
            if (analytics != null) return
            runCatching {
                if (FirebaseApp.getApps(appContext).isEmpty()) {
                    FirebaseApp.initializeApp(appContext)
                }
                analytics = FirebaseAnalytics.getInstance(appContext)
            }
        }
    }

    fun logScreenView(context: Context, screenName: String) {
        runCatching {
            val instance = analytics ?: run {
                init(context)
                analytics
            } ?: return
            val bundle = Bundle().apply {
                putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
                putString(FirebaseAnalytics.Param.SCREEN_CLASS, "MainActivity")
            }
            instance.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
        }
    }

    fun logEvent(context: Context, name: String, params: Bundle? = null) {
        runCatching {
            val instance = analytics ?: run {
                init(context)
                analytics
            } ?: return
            instance.logEvent(name, params)
        }
    }
}
