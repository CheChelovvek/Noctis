package com.example

import com.example.domain.AppLanguage
import com.example.domain.TorchPatternEngine
import com.example.localization.LocaleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun sosSequence_followsMorsePatternAndSafeTiming() {
        val seq = TorchPatternEngine.sosSequence
        val onSteps = seq.filter { it.torchOn }
        assertEquals("SOS must have 9 light pulses (3 dots, 3 dashes, 3 dots)", 9, onSteps.size)
        // Verify first 3 are short dots, middle 3 are long dashes, last 3 are short dots
        assertEquals(onSteps[0].durationMs, onSteps[1].durationMs)
        assertEquals(onSteps[1].durationMs, onSteps[2].durationMs)
        assertTrue(onSteps[3].durationMs > onSteps[0].durationMs)
        assertEquals(onSteps[3].durationMs, onSteps[4].durationMs)
        assertEquals(onSteps[4].durationMs, onSteps[5].durationMs)
        assertEquals(onSteps[0].durationMs, onSteps[6].durationMs)
        // Safety: minimum pulse/off duration >= 180ms (never rapid strobe hazard)
        assertTrue(seq.all { it.durationMs >= 180L })
    }

    @Test
    fun beaconSequence_clampsUnsafeIntervals() {
        val tooFast = TorchPatternEngine.beaconSequence(50L)
        assertEquals(600L, tooFast[1].durationMs)
        val tooSlow = TorchPatternEngine.beaconSequence(99999L)
        assertEquals(4000L, tooSlow[1].durationMs)
        val normal = TorchPatternEngine.beaconSequence(1500L)
        assertTrue(normal[0].torchOn)
        assertEquals(1500L, normal[1].durationMs)
    }

    @Test
    fun formatRemainingTime_formatsMinutesAndHours() {
        assertEquals("00:00", TorchPatternEngine.formatRemainingTime(0L))
        assertEquals("00:05", TorchPatternEngine.formatRemainingTime(4500L))
        assertEquals("05:00", TorchPatternEngine.formatRemainingTime(300_000L))
        assertEquals("1:05:00", TorchPatternEngine.formatRemainingTime(3_900_000L))
    }

    @Test
    fun kelvinToArgb_warmIsRedderThanCool() {
        val warm = TorchPatternEngine.kelvinToArgb(2600)
        val cool = TorchPatternEngine.kelvinToArgb(8000)
        val warmRed = (warm shr 16) and 0xFF
        val warmBlue = warm and 0xFF
        val coolRed = (cool shr 16) and 0xFF
        val coolBlue = cool and 0xFF
        assertTrue("Warm light should have higher red than blue", warmRed > warmBlue)
        assertTrue("Cool light should have higher blue than warm light", coolBlue > warmBlue)
        assertTrue("Cool light should have lower red than warm light", coolRed < warmRed)
    }

    @Test
    fun localeHelper_resolvesExplicitLanguages() {
        assertEquals("ru", LocaleHelper.resolveLanguageTag(AppLanguage.RUSSIAN))
        assertEquals("en", LocaleHelper.resolveLanguageTag(AppLanguage.ENGLISH))
        assertEquals("pl", LocaleHelper.resolveLanguageTag(AppLanguage.POLISH))
        assertEquals("de", LocaleHelper.resolveLanguageTag(AppLanguage.GERMAN))
        assertEquals("fr", LocaleHelper.resolveLanguageTag(AppLanguage.FRENCH))
        assertEquals("es", LocaleHelper.resolveLanguageTag(AppLanguage.SPANISH))
        assertEquals("uk", LocaleHelper.resolveLanguageTag(AppLanguage.UKRAINIAN))
    }
}
