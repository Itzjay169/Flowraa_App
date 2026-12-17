package com.flowra.flowra

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.domain.model.AppThemeMode
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class SettingsMigrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(AppConstants.SETTINGS_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppConstants.FLUTTER_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        context.getSharedPreferences(AppConstants.SETTINGS_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
        context.getSharedPreferences(AppConstants.FLUTTER_PREFS_NAME, Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun migratesLegacyFlutterSharedPreferencesAndDoublePrefixOnFirstLaunch() {
        val flutterPrefs = context.getSharedPreferences(AppConstants.FLUTTER_PREFS_NAME, Context.MODE_PRIVATE)
        flutterPrefs.edit()
            .putBoolean("flutter.${AppConstants.KEY_ONBOARDING_COMPLETE}", true)
            .putString("flutter.${AppConstants.KEY_CURRENCY_CODE}", "USD")
            .putString("flutter.${AppConstants.KEY_CURRENCY_SYMBOL}", "$")
            .putString(
                "flutter.${AppConstants.KEY_MONTHLY_BUDGET}",
                "VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS46500.5",
            )
            .putString("flutter.${AppConstants.KEY_THEME_MODE}", "dark")
            .putString("flutter.${AppConstants.KEY_ASTRYX_THEME}", "indigo")
            .putBoolean("flutter.${AppConstants.KEY_PRE_ALERT_ENABLED}", true)
            .putLong("flutter.${AppConstants.KEY_PRE_ALERT_MINUTES}", 15L)
            .putBoolean("flutter.${AppConstants.KEY_SHOW_NEXT_TASK_NOTIFICATION}", true)
            .putString("flutter.${AppConstants.KEY_USER_NAME}", "Jay")
            .putString("flutter.${AppConstants.KEY_USER_ROLE}", AppConstants.ROLE_PROFESSIONAL)
            .putBoolean("flutter.${AppConstants.KEY_STUDY_LOCK_MASTER_ENABLED}", false)
            .commit()

        val manager = SettingsManager(context)
        val settings = manager.settingsFlow.value

        assertTrue(settings.isOnboardingComplete)
        assertEquals("USD", settings.currencyCode)
        assertEquals("$", settings.currencySymbol)
        assertEquals(6500.5, settings.monthlyBudget, 0.001)
        assertEquals(AppThemeMode.DARK, settings.themeMode)
        assertEquals("indigo", settings.astryxPresetKey)
        assertTrue(settings.preAlertEnabled)
        assertEquals(15, settings.preAlertMinutes)
        assertTrue(settings.showNextTaskNotification)
        assertEquals("Jay", settings.userName)
        assertEquals(AppConstants.ROLE_PROFESSIONAL, settings.userRole)
        assertFalse(settings.studyLockMasterEnabled)

        // Verify mutations update snapshot and reactive flow cleanly
        manager.monthlyBudget = 9000.75
        manager.setCurrency("EUR", "€")
        assertEquals(9000.75, manager.settingsFlow.value.monthlyBudget, 0.001)
        assertEquals("EUR", manager.settingsFlow.value.currencyCode)
        assertEquals("€", manager.settingsFlow.value.currencySymbol)
    }

    @Test
    fun decodesBothPaddedAndUnpaddedFlutterDoublePrefixes() {
        assertEquals(
            1234.5,
            SettingsManager.decodeFlutterDouble("VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS41234.5")!!,
            0.001,
        )
        assertEquals(
            999.25,
            SettingsManager.decodeFlutterDouble("VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS4=999.25")!!,
            0.001,
        )
    }
}
