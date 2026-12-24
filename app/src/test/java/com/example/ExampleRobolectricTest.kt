package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.domain.AppLanguage
import com.example.domain.TorchState
import com.example.localization.LocaleHelper
import com.example.widgets.NoctisWidgetUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun appName_isNoctis() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("NOCTIS", context.getString(R.string.app_name))
    }

    @Test
    fun allSevenLanguages_loadLocalizedStrings() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val expectedSettingsTitle = mapOf(
            AppLanguage.RUSSIAN to "Настройки",
            AppLanguage.ENGLISH to "Settings",
            AppLanguage.POLISH to "Ustawienia",
            AppLanguage.GERMAN to "Einstellungen",
            AppLanguage.FRENCH to "Réglages",
            AppLanguage.SPANISH to "Ajustes",
            AppLanguage.UKRAINIAN to "Налаштування"
        )
        expectedSettingsTitle.forEach { (lang, expected) ->
            val localized = LocaleHelper.wrapContext(base, lang)
            assertEquals("Mismatch for $lang", expected, localized.getString(R.string.settings_title))
            assertTrue(localized.getString(R.string.state_on).isNotBlank())
            assertTrue(localized.getString(R.string.strobe_warning_title).isNotBlank())
        }
    }

    @Test
    fun widgets_buildRemoteViewsSafely() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val localized = LocaleHelper.wrapContext(base, AppLanguage.RUSSIAN)

        val compactOff = NoctisWidgetUpdater.buildCompactViews(base, localized, TorchState(isFlashAvailable = true, isTorchOn = false))
        val compactOn = NoctisWidgetUpdater.buildCompactViews(base, localized, TorchState(isFlashAvailable = true, isTorchOn = true))
        val wideOff = NoctisWidgetUpdater.buildWideViews(base, localized, TorchState(isFlashAvailable = true, isTorchOn = false), 5)
        val wideNoFlash = NoctisWidgetUpdater.buildWideViews(base, localized, TorchState(isFlashAvailable = false, isTorchOn = false), 10)

        assertNotNull(compactOff)
        assertNotNull(compactOn)
        assertNotNull(wideOff)
        assertNotNull(wideNoFlash)
    }

    @Test
    fun noCameraPermissionDeclaredInManifest() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_PERMISSIONS
        )
        val perms = info.requestedPermissions?.toSet() ?: emptySet()
        assertTrue("CAMERA permission must NOT be requested", "android.permission.CAMERA" !in perms)
        assertTrue("INTERNET permission must NOT be requested", "android.permission.INTERNET" !in perms)
    }
}
