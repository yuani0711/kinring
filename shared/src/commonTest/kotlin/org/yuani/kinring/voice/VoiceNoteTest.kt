package org.yuani.kinring.voice

import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.testing.CountingRandom
import org.yuani.kinring.testing.FakeCipher
import org.yuani.kinring.testing.runSuspend
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class VoiceNoteTest {
    private val note = VoiceNote.of(ShortArray(16_000 * 2) { ((it % 160) * 200 - 16_000).toShort() })

    @Test
    fun durationAndSizeFollowTheSampleCount() {
        assertEquals(2.0, note.durationSeconds)
        assertEquals(16_000, note.encoded.size)
    }

    @Test
    fun peaksAreScaledSoTheLoudestIsOne() {
        val quietThenLoud = VoiceNote.of(ShortArray(1000) { if (it < 500) 100 else 10_000 })
        val peaks = quietThenLoud.peaks(10)
        assertEquals(10, peaks.size)
        assertTrue(peaks.take(4).all { it < 0.2f })
        assertEquals(1f, peaks.max())
        assertTrue(VoiceNote.of(ShortArray(100)).peaks(5).all { it == 0f })
    }

    @Test
    fun aMismatchedSizeIsRejected() {
        assertFailsWith<IllegalArgumentException> { VoiceNote(16_000, 10, ByteArray(4)) }
        assertFailsWith<IllegalArgumentException> { VoiceNote(100, 0, ByteArray(0)) }
    }

    @Test
    fun aVoiceNoteTravelsInsideAKit() = runSuspend {
        val vault = KitVault(FakeCipher(), CountingRandom())
        val content = KitContent("Mei", 1_700_000_000, emptyList(), note)
        val kit = vault.create(content, threshold = 2, shareCount = 3, withSealedShare = false)
        val opened = vault.open(kit.kitFile, kit.shares.take(2))
        assertEquals(content, opened)
        assertEquals(note, opened.voice)
    }
}
