package com.example.data

data class AppUpdateConfig(
    val latestVersionCode: Int = 0,
    val latestVersionName: String = "",
    val minVersionCode: Int = 0,
    val forceUpdate: Boolean = false,
    val updateUrl: String = PortalUrls.APP_DOWNLOAD,
    val titleHi: String = "",
    val titleEn: String = "",
    val messageHi: String = "",
    val messageEn: String = "",
    val checkedAtMillis: Long = 0L
) {
    fun resolvedTitle(isHi: Boolean): String {
        return if (isHi) {
            titleHi.ifBlank { titleEn.ifBlank { "नया अपडेट उपलब्ध है" } }
        } else {
            titleEn.ifBlank { titleHi.ifBlank { "New Update Available" } }
        }
    }

    fun resolvedMessage(isHi: Boolean): String {
        return if (isHi) {
            messageHi.ifBlank {
                messageEn.ifBlank {
                    "बेहतर सुरक्षा, तेज़ गति और नए फ़ीचर्स के लिए कृपया श्री सनातनम् ऐप को अपडेट करें।"
                }
            }
        } else {
            messageEn.ifBlank {
                messageHi.ifBlank {
                    "Please update Shri Sanatanam app for improved security, speed, and new features."
                }
            }
        }
    }
}

sealed interface AppUpdateStatus {
    data object UpToDate : AppUpdateStatus

    data class OptionalUpdate(
        val config: AppUpdateConfig,
        val currentVersionCode: Int,
        val currentVersionName: String
    ) : AppUpdateStatus

    data class ForceUpdateRequired(
        val config: AppUpdateConfig,
        val currentVersionCode: Int,
        val currentVersionName: String
    ) : AppUpdateStatus
}
