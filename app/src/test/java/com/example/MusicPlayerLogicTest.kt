package com.example

import androidx.core.net.toUri
import com.example.data.lyrics.LrcParser
import com.example.model.Song
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicPlayerLogicTest {

    @Test
    fun `lrc parser parses synced timestamps and tracks active line`() {
        val raw = """
            [ar:Test Artist]
            [00:05.00]First line
            [00:12.50]Second line
            [00:25.00]Third line
        """.trimIndent()

        val (lines, isSynced) = LrcParser.parse(raw)
        assertTrue(isSynced)
        assertEquals(3, lines.size)
        assertEquals(5_000L, lines[0].timestampMs)
        assertEquals("First line", lines[0].text)
        assertEquals(0, LrcParser.findActiveLineIndex(lines, 6_000L))
        assertEquals(1, LrcParser.findActiveLineIndex(lines, 13_000L))
        assertEquals(2, LrcParser.findActiveLineIndex(lines, 30_000L))
    }

    @Test
    fun `lrc parser handles plain unsynced lyrics`() {
        val raw = "Line one\nLine two\nLine three"
        val (lines, isSynced) = LrcParser.parse(raw)
        assertFalse(isSynced)
        assertEquals(3, lines.size)
        assertEquals(-1, LrcParser.findActiveLineIndex(lines, 5_000L))
    }

    @Test
    fun `duration and size formatters produce expected strings`() {
        assertEquals("03:43", formatDuration(223_000L))
        assertEquals("1:01:05", formatDuration(3_665_000L))
        assertEquals("5.00 MB", formatFileSize(5L * 1024L * 1024L))
    }
}
