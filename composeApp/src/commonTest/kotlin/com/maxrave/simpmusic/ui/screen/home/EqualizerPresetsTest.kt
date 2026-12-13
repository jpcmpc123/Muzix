package com.maxrave.simpmusic.ui.screen.home

import com.maxrave.domain.data.player.EqualizerConfig
import com.maxrave.domain.data.player.EqualizerEnhancements
import com.maxrave.domain.data.player.PreampMode
import com.maxrave.domain.data.player.computePeakResponseDb
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class EqualizerPresetsTest {
    @Test
    fun allFactoryPresetsHaveTenBandsSafeHeadroomAndUniqueNames() {
        val names = HashSet<String>()
        EQUALIZER_PRESETS.forEach { preset ->
            assertTrue(names.add(preset.name), "Duplicate preset name: ${preset.name}")
            assertEquals(10, preset.bandsDb.size, "Expected 10 bands on ${preset.name}")
            val config =
                EqualizerConfig(
                    enabled = true,
                    bandsDb = preset.bandsDb,
                    manualPreampDb = preset.preampDb,
                    enhancements =
                        EqualizerEnhancements(
                            preampMode = PreampMode.MANUAL,
                            bassBoostDb = preset.bassBoostDb,
                            trebleBoostDb = preset.trebleBoostDb,
                            stereoWidth = preset.stereoWidth,
                            spatialStage = preset.spatialStage,
                            loudnessAmount = preset.loudnessAmount,
                        ),
                )
            val summedPeak = computePeakResponseDb(config, 48_000.0)
            assertTrue(
                summedPeak + preset.preampDb <= 0.1f,
                "Preset ${preset.name} peak ($summedPeak dB) exceeds manual preamp (${preset.preampDb} dB)",
            )
            assertEquals(preset.name, equalizerPresetFor(preset.bandsDb)?.name)
        }
        assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Hi-Fi / Harman" })
        val openStage = assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Open Stage" })
        assertTrue(openStage.spatialStage > 0f && openStage.stereoWidth >= 1.25f)
        assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Clean Bass" })
    }

    @Test
    fun equalizerPresetForValidatesDspExtrasWhenEnhancementsProvided() {
        val harman = assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Hi-Fi / Harman" })
        val openStage = assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Open Stage" })
        val cleanBass = assertNotNull(EQUALIZER_PRESETS.firstOrNull { it.name == "Clean Bass" })

        fun extrasFor(preset: EqualizerPreset) =
            EqualizerEnhancements(
                bassBoostDb = preset.bassBoostDb,
                trebleBoostDb = preset.trebleBoostDb,
                stereoWidth = preset.stereoWidth,
                spatialStage = preset.spatialStage,
                loudnessAmount = preset.loudnessAmount,
            )

        assertEquals("Hi-Fi / Harman", equalizerPresetFor(harman.bandsDb, extrasFor(harman))?.name)
        assertEquals("Open Stage", equalizerPresetFor(openStage.bandsDb, extrasFor(openStage))?.name)
        assertEquals("Clean Bass", equalizerPresetFor(cleanBass.bandsDb, extrasFor(cleanBass))?.name)

        // Modifying any DSP extra drops preset match to null (Custom)
        assertNull(equalizerPresetFor(harman.bandsDb, extrasFor(harman).copy(bassBoostDb = harman.bassBoostDb + 1.5f)))
        assertNull(equalizerPresetFor(harman.bandsDb, extrasFor(harman).copy(stereoWidth = 1.4f)))
        assertNull(equalizerPresetFor(openStage.bandsDb, extrasFor(openStage).copy(spatialStage = 0f)))
        assertNull(equalizerPresetFor(cleanBass.bandsDb, extrasFor(cleanBass).copy(loudnessAmount = cleanBass.loudnessAmount + 0.25f)))
    }
}
