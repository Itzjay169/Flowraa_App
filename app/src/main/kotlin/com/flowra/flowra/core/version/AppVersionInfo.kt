package com.flowra.flowra.core.version

import com.flowra.flowra.BuildConfig
import com.flowra.flowra.core.constants.AppConstants

/**
 * Exposes application build metadata sourced strictly from BuildConfig.
 */
object AppVersionInfo {
    val appName: String = AppConstants.APP_NAME
    val packageName: String get() = BuildConfig.APPLICATION_ID
    val versionName: String get() = BuildConfig.VERSION_NAME
    val versionCode: Int get() = BuildConfig.VERSION_CODE
    val buildNumber: String get() = BuildConfig.VERSION_CODE.toString()

    val formattedVersion: String
        get() = "v$versionName ($versionCode)"
}
