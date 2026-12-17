package com.flowra.flowra.data.preferences

import android.content.Context
import android.content.SharedPreferences
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.AppThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages persisted user settings via Android SharedPreferences and migrates
 * legacy FlutterSharedPreferences (`flutter.*` keys) once on first launch.
 */
@Singleton
class SettingsManager @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(AppConstants.SETTINGS_PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateFromFlutterIfNeeded(context)
    }

    private val _settingsFlow = MutableStateFlow(readSnapshot())
    val settingsFlow: StateFlow<AppSettings> = _settingsFlow.asStateFlow()

    val snapshot: AppSettings get() = _settingsFlow.value

    var isOnboardingComplete: Boolean
        get() = prefs.getBoolean(AppConstants.KEY_ONBOARDING_COMPLETE, false)
        set(value) {
            prefs.edit().putBoolean(AppConstants.KEY_ONBOARDING_COMPLETE, value).apply()
            refresh()
        }

    val currencySymbol: String
        get() = prefs.getString(AppConstants.KEY_CURRENCY_SYMBOL, AppConstants.DEFAULT_CURRENCY)
            ?: AppConstants.DEFAULT_CURRENCY

    val currencyCode: String
        get() = prefs.getString(AppConstants.KEY_CURRENCY_CODE, AppConstants.DEFAULT_CURRENCY_CODE)
            ?: AppConstants.DEFAULT_CURRENCY_CODE

    fun setCurrency(code: String, symbol: String) {
        prefs.edit()
            .putString(AppConstants.KEY_CURRENCY_CODE, code)
            .putString(AppConstants.KEY_CURRENCY_SYMBOL, symbol)
            .apply()
        refresh()
    }

    var monthlyBudget: Double
        get() = readDouble(prefs, AppConstants.KEY_MONTHLY_BUDGET, AppConstants.DEFAULT_MONTHLY_BUDGET)
        set(value) {
            prefs.edit()
                .putLong(AppConstants.KEY_MONTHLY_BUDGET, java.lang.Double.doubleToRawLongBits(value))
                .apply()
            refresh()
        }

    var themeMode: AppThemeMode
        get() = AppThemeMode.fromKey(prefs.getString(AppConstants.KEY_THEME_MODE, "system"))
        set(mode) {
            prefs.edit().putString(AppConstants.KEY_THEME_MODE, mode.storageKey).apply()
            refresh()
        }

    var astryxPresetKey: String
        get() = prefs.getString(AppConstants.KEY_ASTRYX_THEME, "indigo") ?: "indigo"
        set(value) {
            prefs.edit().putString(AppConstants.KEY_ASTRYX_THEME, value).apply()
            refresh()
        }

    var preAlertEnabled: Boolean
        get() = prefs.getBoolean(AppConstants.KEY_PRE_ALERT_ENABLED, false)
        set(value) {
            prefs.edit().putBoolean(AppConstants.KEY_PRE_ALERT_ENABLED, value).apply()
            refresh()
        }

    var preAlertMinutes: Int
        get() = prefs.getInt(AppConstants.KEY_PRE_ALERT_MINUTES, AppConstants.DEFAULT_PRE_ALERT_MINUTES)
        set(value) {
            prefs.edit().putInt(AppConstants.KEY_PRE_ALERT_MINUTES, value).apply()
            refresh()
        }

    var showNextTaskNotification: Boolean
        get() = prefs.getBoolean(AppConstants.KEY_SHOW_NEXT_TASK_NOTIFICATION, false)
        set(value) {
            prefs.edit().putBoolean(AppConstants.KEY_SHOW_NEXT_TASK_NOTIFICATION, value).apply()
            refresh()
        }

    var userName: String
        get() = prefs.getString(AppConstants.KEY_USER_NAME, "") ?: ""
        set(value) {
            prefs.edit().putString(AppConstants.KEY_USER_NAME, value).apply()
            refresh()
        }

    var userRole: String
        get() = prefs.getString(AppConstants.KEY_USER_ROLE, AppConstants.ROLE_STUDENT)
            ?: AppConstants.ROLE_STUDENT
        set(value) {
            prefs.edit().putString(AppConstants.KEY_USER_ROLE, value).apply()
            refresh()
        }

    var studyLockMasterEnabled: Boolean
        get() = prefs.getBoolean(AppConstants.KEY_STUDY_LOCK_MASTER_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(AppConstants.KEY_STUDY_LOCK_MASTER_ENABLED, value).apply()
            refresh()
        }

    fun updateOnboardingSetup(
        currencyCode: String,
        currencySymbol: String,
        monthlyBudget: Double?,
        userName: String?,
        userRole: String,
    ) {
        prefs.edit().apply {
            putString(AppConstants.KEY_CURRENCY_CODE, currencyCode)
            putString(AppConstants.KEY_CURRENCY_SYMBOL, currencySymbol)
            if (monthlyBudget != null && monthlyBudget > 0.0) {
                putLong(AppConstants.KEY_MONTHLY_BUDGET, java.lang.Double.doubleToRawLongBits(monthlyBudget))
            }
            if (!userName.isNullOrBlank()) {
                putString(AppConstants.KEY_USER_NAME, userName.trim())
            }
            putString(AppConstants.KEY_USER_ROLE, userRole)
            putBoolean(AppConstants.KEY_ONBOARDING_COMPLETE, true)
        }.apply()
        refresh()
    }

    fun refresh() {
        _settingsFlow.value = readSnapshot()
    }

    private fun readSnapshot(): AppSettings = AppSettings(
        isOnboardingComplete = isOnboardingComplete,
        currencySymbol = currencySymbol,
        currencyCode = currencyCode,
        monthlyBudget = monthlyBudget,
        themeMode = themeMode,
        astryxPresetKey = astryxPresetKey,
        preAlertEnabled = preAlertEnabled,
        preAlertMinutes = preAlertMinutes,
        showNextTaskNotification = showNextTaskNotification,
        userName = userName,
        userRole = userRole,
        studyLockMasterEnabled = studyLockMasterEnabled,
    )

    private fun migrateFromFlutterIfNeeded(context: Context) {
        if (prefs.getBoolean(KEY_FLUTTER_MIGRATED, false)) return

        val flutterPrefs = context.getSharedPreferences(AppConstants.FLUTTER_PREFS_NAME, Context.MODE_PRIVATE)
        val allFlutter = flutterPrefs.all
        val editor = prefs.edit()

        if (allFlutter.isNotEmpty()) {
            copyBoolean(allFlutter, editor, AppConstants.KEY_ONBOARDING_COMPLETE)
            copyString(allFlutter, editor, AppConstants.KEY_CURRENCY_SYMBOL)
            copyString(allFlutter, editor, AppConstants.KEY_CURRENCY_CODE)
            copyDouble(allFlutter, editor, AppConstants.KEY_MONTHLY_BUDGET)
            copyString(allFlutter, editor, AppConstants.KEY_THEME_MODE)
            copyString(allFlutter, editor, AppConstants.KEY_ASTRYX_THEME)
            copyBoolean(allFlutter, editor, AppConstants.KEY_PRE_ALERT_ENABLED)
            copyInt(allFlutter, editor, AppConstants.KEY_PRE_ALERT_MINUTES)
            copyBoolean(allFlutter, editor, AppConstants.KEY_SHOW_NEXT_TASK_NOTIFICATION)
            copyString(allFlutter, editor, AppConstants.KEY_USER_NAME)
            copyString(allFlutter, editor, AppConstants.KEY_USER_ROLE)
            copyBoolean(allFlutter, editor, AppConstants.KEY_STUDY_LOCK_MASTER_ENABLED)
        }

        editor.putBoolean(KEY_FLUTTER_MIGRATED, true).apply()
    }

    private fun copyBoolean(src: Map<String, *>, editor: SharedPreferences.Editor, key: String) {
        if (prefs.contains(key)) return
        val value = src["$FLUTTER_PREFIX$key"] as? Boolean ?: return
        editor.putBoolean(key, value)
    }

    private fun copyString(src: Map<String, *>, editor: SharedPreferences.Editor, key: String) {
        if (prefs.contains(key)) return
        val value = src["$FLUTTER_PREFIX$key"] as? String ?: return
        editor.putString(key, value)
    }

    private fun copyInt(src: Map<String, *>, editor: SharedPreferences.Editor, key: String) {
        if (prefs.contains(key)) return
        val raw = src["$FLUTTER_PREFIX$key"]
        val parsed = when (raw) {
            is Number -> raw.toInt()
            is String -> raw.toIntOrNull()
            else -> null
        } ?: return
        editor.putInt(key, parsed)
    }

    private fun copyDouble(src: Map<String, *>, editor: SharedPreferences.Editor, key: String) {
        if (prefs.contains(key)) return
        val raw = src["$FLUTTER_PREFIX$key"] ?: return
        val parsed = decodeFlutterDouble(raw) ?: return
        editor.putLong(key, java.lang.Double.doubleToRawLongBits(parsed))
    }

    companion object {
        private const val FLUTTER_PREFIX = "flutter."
        private const val FLUTTER_DOUBLE_PREFIX_NO_PAD = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS4"
        private const val FLUTTER_DOUBLE_PREFIX_PADDED = "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS4="
        private const val KEY_FLUTTER_MIGRATED = "__flutter_prefs_migrated_v1"

        fun decodeFlutterDouble(raw: Any?): Double? = when (raw) {
            is Double -> raw
            is Float -> raw.toDouble()
            is Number -> raw.toDouble()
            is String -> {
                val stripped = when {
                    raw.startsWith(FLUTTER_DOUBLE_PREFIX_PADDED) ->
                        raw.removePrefix(FLUTTER_DOUBLE_PREFIX_PADDED)

                    raw.startsWith(FLUTTER_DOUBLE_PREFIX_NO_PAD) ->
                        raw.removePrefix(FLUTTER_DOUBLE_PREFIX_NO_PAD)

                    else -> raw
                }
                stripped.toDoubleOrNull()
            }

            else -> null
        }

        private fun readDouble(prefs: SharedPreferences, key: String, default: Double): Double {
            if (!prefs.contains(key)) return default
            val raw = prefs.all[key]
            return when (raw) {
                is Long -> java.lang.Double.longBitsToDouble(raw)
                is Float -> raw.toDouble()
                is Double -> raw
                is String -> decodeFlutterDouble(raw) ?: default
                else -> default
            }
        }
    }
}
