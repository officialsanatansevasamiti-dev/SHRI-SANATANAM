package com.example.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import java.util.Locale

object DynamicAppIconManager {

    private val aliasMap = mapOf(
        "" to "com.example.MainActivityDefault",
        "DEFAULT" to "com.example.MainActivityDefault",
        "NONE" to "com.example.MainActivityDefault",
        "KRISHNA" to "com.example.MainActivityKrishna",
        "RADHA" to "com.example.MainActivityRadha",
        "RAM" to "com.example.MainActivityRam",
        "SHIV" to "com.example.MainActivityShiv",
        "DURGA" to "com.example.MainActivityDurga",
        "KALI" to "com.example.MainActivityKali",
        "GANESH" to "com.example.MainActivityGanesh",
        "HANUMAN" to "com.example.MainActivityHanuman"
    )

    fun applyIcon(context: Context, deityCode: String) {
        val appContext = context.applicationContext
        val pm = appContext.packageManager
        val pkg = appContext.packageName

        val normalized = deityCode.trim().uppercase(Locale.ROOT)
        val targetAliasClass = aliasMap[normalized] ?: "com.example.MainActivityDefault"

        for ((_, aliasClassName) in aliasMap) {
            val componentName = ComponentName(pkg, aliasClassName)
            val newState = if (aliasClassName == targetAliasClass) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            runCatching {
                pm.setComponentEnabledSetting(
                    componentName,
                    newState,
                    PackageManager.DONT_KILL_APP
                )
            }
        }
    }
}
