package org.yuani.kinring.kit

import org.yuani.kinring.kit.KitException.Reason
import org.yuani.kinring.voice.VoiceNote
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class KitContentCodecTest {
    private val content = KitContent(
        ownerName = "游安翊",
        updatedAtEpochSeconds = 1_795_000_000L,
        entries = listOf(
            KitEntry(KitCategory.DEVICE_UNLOCK, "Phone passcode", "2580"),
            KitEntry(KitCategory.PHOTOS_AND_FILES, "照片", "外接硬碟在書桌左邊抽屜 📷"),
            KitEntry(KitCategory.LETTER, "給媽媽", "謝謝妳。", recipient = "媽媽"),
        ),
    )

    private fun reasonFor(bytes: ByteArray): Reason =
        assertFailsWith<KitException> { KitContentCodec.decode(bytes) }.reason

    @Test
    fun roundTripsTextInAnyLanguage() {
        assertEquals(content, KitContentCodec.decode(KitContentCodec.encode(content)))
    }

    @Test
    fun roundTripsAnEmptyKit() {
        val empty = KitContent("", 0, emptyList())
        assertEquals(empty, KitContentCodec.decode(KitContentCodec.encode(empty)))
    }

    @Test
    fun anUnknownCategoryIsKeptAsOther() {
        val bytes = KitContentCodec.encode(KitContent("a", 1, listOf(KitEntry(KitCategory.EMAIL, "t", "b"))))
        // The category code follows version (1), name (4 + 1), time (8) and count (4).
        bytes[18] = 200.toByte()
        assertEquals(KitCategory.OTHER, KitContentCodec.decode(bytes).entries.single().category)
    }

    @Test
    fun categoryCodesAreStableAndUnique() {
        val codes = KitCategory.entries.associate { it.name to it.code }
        assertEquals(
            mapOf(
                "OTHER" to 0, "DEVICE_UNLOCK" to 1, "EMAIL" to 2, "ACCOUNTS" to 3,
                "PHOTOS_AND_FILES" to 4, "SUBSCRIPTIONS" to 5, "FINANCES" to 6, "LETTER" to 7,
            ),
            codes,
        )
    }

    @Test
    fun everyTruncationIsRejected() {
        val bytes = KitContentCodec.encode(content)
        for (length in 0 until bytes.size) {
            assertEquals(Reason.CORRUPT_CONTENT, reasonFor(bytes.copyOf(length)), "length $length")
        }
    }

    @Test
    fun trailingBytesAreRejected() {
        assertEquals(Reason.CORRUPT_CONTENT, reasonFor(KitContentCodec.encode(content) + 0))
    }

    @Test
    fun anImpossibleEntryCountIsRejectedWithoutAllocating() {
        val bytes = KitContentCodec.encode(KitContent("", 0, emptyList()))
        // The count is the last four bytes; claim two billion entries.
        bytes[bytes.size - 4] = 0x7F
        assertEquals(Reason.CORRUPT_CONTENT, reasonFor(bytes))
    }

    @Test
    fun invalidUtf8IsRejected() {
        val bytes = KitContentCodec.encode(KitContent("ab", 0, emptyList()))
        bytes[5] = 0xFF.toByte()
        assertEquals(Reason.CORRUPT_CONTENT, reasonFor(bytes))
    }

    @Test
    fun aNewerContentVersionIsReported() {
        val bytes = KitContentCodec.encode(content)
        bytes[0] = 3
        assertEquals(Reason.UNSUPPORTED_VERSION, reasonFor(bytes))
    }

    @Test
    fun versionOneContentWithoutAVoiceBlockIsStillRead() {
        val current = KitContentCodec.encode(content)
        // Version 1 is the same layout without the trailing voice flag.
        val versionOne = current.copyOf(current.size - 1)
        versionOne[0] = 1
        assertEquals(content, KitContentCodec.decode(versionOne))
    }

    @Test
    fun aVoiceBlockSurvivesTheRoundTrip() {
        val voice = VoiceNote.of(ShortArray(301) { (it * 97).toShort() })
        val withVoice = content.copy(voice = voice)
        assertEquals(withVoice, KitContentCodec.decode(KitContentCodec.encode(withVoice)))
    }

    @Test
    fun aDamagedVoiceBlockIsRejected() {
        val voice = VoiceNote.of(ShortArray(300))
        val bytes = KitContentCodec.encode(content.copy(voice = voice))
        assertEquals(Reason.CORRUPT_CONTENT, reasonFor(bytes.copyOf(bytes.size - 1)))
        val badFlag = KitContentCodec.encode(content)
        badFlag[badFlag.size - 1] = 2
        assertEquals(Reason.CORRUPT_CONTENT, reasonFor(badFlag))
    }
}
