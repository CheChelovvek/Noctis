package com.example.domain

/**
 * Pure timing definitions for flashing patterns.
 * Kept strictly within safe frequencies (no rapid strobe/seizure hazards).
 */
object TorchPatternEngine {
    data class Step(val torchOn: Boolean, val durationMs: Long)

    // International Morse SOS: · · ·   − − −   · · ·
    // Unit duration = 220ms keeps pulses crisp yet comfortable and safe.
    private const val UNIT = 220L

    val sosSequence: List<Step> = listOf(
        // S (···)
        Step(true, UNIT),
        Step(false, UNIT),
        Step(true, UNIT),
        Step(false, UNIT),
        Step(true, UNIT),
        Step(false, UNIT * 3),
        // O (−−−)
        Step(true, UNIT * 3),
        Step(false, UNIT),
        Step(true, UNIT * 3),
        Step(false, UNIT),
        Step(true, UNIT * 3),
        Step(false, UNIT * 3),
        // S (···)
        Step(true, UNIT),
        Step(false, UNIT),
        Step(true, UNIT),
        Step(false, UNIT),
        Step(true, UNIT),
        // Pause between SOS cycles
        Step(false, UNIT * 7)
    )

    fun beaconSequence(intervalMs: Long): List<Step> {
        val safeInterval = intervalMs.coerceIn(600L, 4000L)
        return listOf(
            Step(true, 180L),
            Step(false, safeInterval)
        )
    }

    fun formatRemainingTime(remainingMillis: Long): String {
        val totalSeconds = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Converts a color temperature in Kelvin (2200K–9000K) to an approximate RGB Color int (0xFFRRGGBB).
     * Based on Tanner Helland's algorithm tuned for pleasant display illumination.
     */
    fun kelvinToArgb(kelvin: Int): Int {
        val temp = kelvin.coerceIn(2200, 9000) / 100.0
        val red: Double
        val green: Double
        val blue: Double

        if (temp <= 66.0) {
            red = 255.0
            green = (99.4708025861 * kotlin.math.ln(temp) - 161.1195681661).coerceIn(0.0, 255.0)
            blue = if (temp <= 19.0) {
                0.0
            } else {
                (138.5177312231 * kotlin.math.ln(temp - 10.0) - 305.0447927307).coerceIn(0.0, 255.0)
            }
        } else {
            red = (329.698727446 * Math.pow(temp - 60.0, -0.1332047592)).coerceIn(0.0, 255.0)
            green = (288.1221695283 * Math.pow(temp - 60.0, -0.0755148492)).coerceIn(0.0, 255.0)
            blue = 255.0
        }

        val r = red.toInt().coerceIn(0, 255)
        val g = green.toInt().coerceIn(0, 255)
        val b = blue.toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }
}
