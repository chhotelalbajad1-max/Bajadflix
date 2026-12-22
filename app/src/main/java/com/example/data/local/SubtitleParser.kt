package com.example.data.local

import com.example.data.model.SubtitleCue

/**
 * Real SRT-to-WebVTT converter and timed cue parser used for both bundled
 * sample subtitle tracks and external .srt / .vtt files loaded from disk or server.
 */
object SubtitleParser {

    private val srtTimestampRegex =
        Regex("""(\d{2}):(\d{2}):(\d{2}),(\d{3})\s*-->\s*(\d{2}):(\d{2}):(\d{2}),(\d{3})""")

    private val vttTimestampRegex =
        Regex("""(?:(\d{2}):)?(\d{2}):(\d{2})\.(\d{3})\s*-->\s*(?:(\d{2}):)?(\d{2}):(\d{2})\.(\d{3})""")

    fun srtToVtt(srtContent: String): String {
        val normalized = srtContent.replace("\r\n", "\n").replace("\r", "\n").trim()
        val body = srtTimestampRegex.replace(normalized) { m ->
            "${m.groupValues[1]}:${m.groupValues[2]}:${m.groupValues[3]}.${m.groupValues[4]} --> " +
                "${m.groupValues[5]}:${m.groupValues[6]}:${m.groupValues[7]}.${m.groupValues[8]}"
        }
        return if (body.startsWith("WEBVTT")) body else "WEBVTT\n\n$body\n"
    }

    fun parseCues(rawContent: String, format: String = "AUTO"): List<SubtitleCue> {
        val vtt = if (format.equals("SRT", ignoreCase = true) || !rawContent.trimStart().startsWith("WEBVTT")) {
            srtToVtt(rawContent)
        } else {
            rawContent.replace("\r\n", "\n").replace("\r", "\n")
        }

        val cues = mutableListOf<SubtitleCue>()
        val blocks = vtt.split(Regex("""\n{2,}"""))
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty() || lines.first().startsWith("WEBVTT") || lines.first().startsWith("NOTE")) continue

            val timeLineIndex = lines.indexOfFirst { it.contains("-->") }
            if (timeLineIndex == -1) continue

            val match = vttTimestampRegex.find(lines[timeLineIndex]) ?: continue
            val startMs = toMillis(
                match.groupValues[1].ifEmpty { "0" }.toLong(),
                match.groupValues[2].toLong(),
                match.groupValues[3].toLong(),
                match.groupValues[4].toLong()
            )
            val endMs = toMillis(
                match.groupValues[5].ifEmpty { "0" }.toLong(),
                match.groupValues[6].toLong(),
                match.groupValues[7].toLong(),
                match.groupValues[8].toLong()
            )

            val text = lines.drop(timeLineIndex + 1).joinToString("\n")
                .replace(Regex("""<[^>]+>"""), "")
                .trim()

            if (text.isNotEmpty() && endMs > startMs) {
                cues.add(SubtitleCue(startMs = startMs, endMs = endMs, text = text))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun findActiveCue(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }
    }

    private fun toMillis(h: Long, m: Long, s: Long, ms: Long): Long =
        (((h * 60L) + m) * 60L + s) * 1000L + ms
}
