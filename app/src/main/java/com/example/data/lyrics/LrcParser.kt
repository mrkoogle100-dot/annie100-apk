package com.example.data.lyrics

import com.example.model.LyricLine

object LrcParser {
    private val TIMESTAMP_REGEX = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(raw: String): Pair<List<LyricLine>, Boolean> {
        if (raw.isBlank()) return emptyList<LyricLine>() to false
        val lines = mutableListOf<LyricLine>()
        var hasTimestamps = false

        raw.lines().forEach { line ->
            val matches = TIMESTAMP_REGEX.findAll(line).toList()
            if (matches.isNotEmpty()) {
                hasTimestamps = true
                val text = TIMESTAMP_REGEX.replace(line, "").trim()
                if (text.isNotEmpty()) {
                    matches.forEach { m ->
                        val min = m.groupValues[1].toLongOrNull() ?: 0L
                        val sec = m.groupValues[2].toLongOrNull() ?: 0L
                        val fracStr = m.groupValues[3]
                        val ms = when (fracStr.length) {
                            1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                            2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                            3 -> fracStr.toLongOrNull() ?: 0L
                            else -> 0L
                        }
                        val totalMs = (min * 60_000L) + (sec * 1_000L) + ms
                        lines.add(LyricLine(timestampMs = totalMs, text = text))
                    }
                }
            } else {
                val trimmed = line.trim()
                // Skip LRC metadata tags like [ar:...], [ti:...], [al:...], [by:...]
                val isTag = trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.contains(":")
                if (trimmed.isNotEmpty() && !isTag) {
                    lines.add(LyricLine(timestampMs = null, text = trimmed))
                }
            }
        }

        val sorted = if (hasTimestamps) {
            lines.sortedBy { it.timestampMs ?: Long.MAX_VALUE }
        } else {
            lines
        }
        return sorted to hasTimestamps
    }

    fun findActiveLineIndex(lines: List<LyricLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var active = -1
        for (i in lines.indices) {
            val ts = lines[i].timestampMs ?: continue
            if (ts <= positionMs + 150L) {
                active = i
            } else {
                break
            }
        }
        return active
    }
}
