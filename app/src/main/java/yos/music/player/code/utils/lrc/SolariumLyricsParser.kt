package com.lyricsflow.player.code.utils.lrc

/**
 * Enhanced Lyric Payload supporting Synced (TTML/QRC/ELRC/LRC)
 * and Static (Unsynced plain text) lyrics.
 * Ported from yourLyrics `src/renderer/lyrics/parsers.js`.
 */
data class UnifiedLyricWord(
    val text: String,
    val time: Float,
    val end: Float
)

data class UnifiedLyricLine(
    val time: Float,
    val end: Float?,
    val text: String,
    val words: List<UnifiedLyricWord> = emptyList(),
    val backgroundText: String? = null,
    val backgroundWords: List<UnifiedLyricWord> = emptyList(),
    val backgroundBefore: Boolean = false,
    val isBackground: Boolean = false,
    val voice: String? = null,
    val leadEnd: Float? = null
)

data class UnifiedLyricCredits(
    val writers: List<String> = emptyList(),
    val syncers: List<String> = emptyList()
)

data class UnifiedLyricDocument(
    val lines: List<UnifiedLyricLine>,
    val credits: UnifiedLyricCredits = UnifiedLyricCredits(),
    val isStatic: Boolean = false
) {
    /**
     * Converts to existing [LyricsflowParsedLyricData] so it seamlessly binds to
     * existing player models and UI without breaking backward compatibility.
     */
    fun toParsedLyricData(): LyricsflowParsedLyricData {
        if (lines.isEmpty()) {
            return LyricsflowParsedLyricData(
                entries = emptyList(),
                endTimes = emptyList(),
                otherSideForLines = emptyList(),
                transliterations = emptyList(),
                subtitles = emptyList(),
                isTtml = false,
                syllablesForLines = emptyList(),
                backgroundLines = emptyList(),
                songwriters = credits.writers
            )
        }

        val entriesList = mutableListOf<List<Pair<Float, String>>>()
        val endTimesList = mutableListOf<Float>()
        val syllablesList = mutableListOf<List<AmlSyllable>>()
        val bgLinesList = mutableListOf<AmlBackgroundLine?>()
        val emptyTranslit = mutableListOf<String?>()
        val subtitlesList = mutableListOf<String?>()

        lines.forEachIndexed { idx, line ->
            val startTimeMs = line.time * 1000f
            val endTimeMs = (line.end ?: (line.time + (if (isStatic) 4f else 3f))) * 1000f

            if (line.words.isNotEmpty()) {
                val pairs = mutableListOf<Pair<Float, String>>()
                pairs.add(startTimeMs to "")
                line.words.forEach { w ->
                    pairs.add((w.time * 1000f) to w.text)
                }
                pairs.add(endTimeMs to "")
                entriesList.add(pairs)

                val syls = line.words.mapIndexed { wIdx, w ->
                    AmlSyllable(
                        text = w.text,
                        startTimeMs = w.time * 1000f,
                        endTimeMs = w.end * 1000f,
                        isPartOfWord = wIdx < line.words.lastIndex && !w.text.endsWith(" ")
                    )
                }
                syllablesList.add(syls)
            } else {
                entriesList.add(
                    listOf(
                        startTimeMs to "",
                        startTimeMs to line.text,
                        endTimeMs to ""
                    )
                )
                syllablesList.add(emptyList())
            }

            endTimesList.add(endTimeMs)
            emptyTranslit.add(null)
            subtitlesList.add(line.backgroundText)

            if (line.backgroundWords.isNotEmpty() || !line.backgroundText.isNullOrBlank()) {
                val bgSyls = if (line.backgroundWords.isNotEmpty()) {
                    line.backgroundWords.mapIndexed { bIdx, w ->
                        AmlSyllable(
                            text = w.text,
                            startTimeMs = w.time * 1000f,
                            endTimeMs = w.end * 1000f,
                            isPartOfWord = bIdx < line.backgroundWords.lastIndex && !w.text.endsWith(" ")
                        )
                    }
                } else {
                    listOf(
                        AmlSyllable(
                            text = line.backgroundText ?: "",
                            startTimeMs = startTimeMs,
                            endTimeMs = endTimeMs,
                            isPartOfWord = false
                        )
                    )
                }
                bgLinesList.add(
                    AmlBackgroundLine(
                        startTimeMs = bgSyls.firstOrNull()?.startTimeMs ?: startTimeMs,
                        endTimeMs = bgSyls.lastOrNull()?.endTimeMs ?: endTimeMs,
                        syllables = bgSyls,
                        placeAbove = line.backgroundBefore
                    )
                )
            } else {
                bgLinesList.add(null)
            }
        }

        return LyricsflowParsedLyricData(
            entries = entriesList,
            endTimes = endTimesList,
            otherSideForLines = List(lines.size) { false },
            transliterations = emptyTranslit,
            subtitles = subtitlesList,
            isTtml = !isStatic,
            syllablesForLines = syllablesList,
            backgroundLines = bgLinesList,
            songwriters = credits.writers
        )
    }
}

object SolariumLyricsParser {

    /**
     * Parse any lyrics input (TTML, QRC, LRC, or plain static unsynced text).
     * Implements full yourLyrics parser pipeline (`temp/yourlyrics/src/renderer/lyrics/parsers.js`).
     */
    fun parse(rawText: String, fileName: String = ""): UnifiedLyricDocument {
        val clean = rawText.trim().removePrefix("\uFEFF")
        if (clean.isEmpty()) {
            return UnifiedLyricDocument(emptyList(), isStatic = true)
        }

        val lowerName = fileName.lowercase()
        val isTtml = lowerName.endsWith(".ttml") || lowerName.endsWith(".xml") ||
                clean.startsWith("<tt", ignoreCase = true) || clean.contains("<tt ", ignoreCase = true)

        if (isTtml) {
            val ttmlData = LyricsflowTtmlFactory().formatTtmlEntries(clean)
            if (ttmlData != null && ttmlData.entries.isNotEmpty()) {
                val unifiedLines = ttmlData.entries.mapIndexed { idx, entry ->
                    val text = entry.filter { it.second.isNotBlank() }.joinToString("") { it.second }
                    val sTime = (entry.firstOrNull()?.first ?: 0f) / 1000f
                    val eTime = (ttmlData.endTimes.getOrNull(idx) ?: (sTime * 1000f + 3000f)) / 1000f
                    val syllables = ttmlData.syllablesForLines.getOrNull(idx).orEmpty()
                    val words = syllables.map {
                        UnifiedLyricWord(
                            text = it.text,
                            time = it.startTimeMs / 1000f,
                            end = it.endTimeMs / 1000f
                        )
                    }
                    val bgLine = ttmlData.backgroundLines.getOrNull(idx)
                    val bgWords = bgLine?.syllables.orEmpty().map {
                        UnifiedLyricWord(it.text, it.startTimeMs / 1000f, it.endTimeMs / 1000f)
                    }
                    val bgText = bgLine?.syllables?.joinToString("") { it.text } ?: ttmlData.subtitles.getOrNull(idx)
                    UnifiedLyricLine(
                        time = sTime,
                        end = eTime,
                        text = text,
                        words = words,
                        backgroundText = bgText,
                        backgroundWords = bgWords,
                        backgroundBefore = bgLine?.placeAbove ?: false,
                        voice = null
                    )
                }
                return UnifiedLyricDocument(
                    lines = unifiedLines,
                    credits = UnifiedLyricCredits(writers = ttmlData.songwriters),
                    isStatic = false
                )
            }
        }

        // Try LRC / QRC
        val lrcLines = parseLrc(clean)
        if (lrcLines.isNotEmpty()) {
            return UnifiedLyricDocument(lines = lrcLines, isStatic = false)
        }

        // Static Unsynced Lyrics: cleanly parse multi-line lyrics
        val plainLines = clean.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("[offset:") }

        val staticLines = plainLines.mapIndexed { index, lineText ->
            val simulatedTime = index * 4.0f // 4-second virtual spacing
            UnifiedLyricLine(
                time = simulatedTime,
                end = simulatedTime + 3.8f,
                text = lineText,
                words = emptyList()
            )
        }

        return UnifiedLyricDocument(
            lines = staticLines,
            credits = UnifiedLyricCredits(),
            isStatic = true
        )
    }

    private fun parseLrc(text: String): List<UnifiedLyricLine> {
        val lines = mutableListOf<UnifiedLyricLine>()
        val lrcRegex = Regex("\\[(\\d+):(\\d+(?:\\.\\d+)?)\\]")
        val rawLines = text.lines()

        for (raw in rawLines) {
            val trimmed = raw.trim()
            if (!trimmed.startsWith("[")) continue

            val match = lrcRegex.find(trimmed) ?: continue
            val min = match.groupValues[1].toIntOrNull() ?: continue
            val sec = match.groupValues[2].toFloatOrNull() ?: continue
            val timeSec = min * 60f + sec

            val lyric = trimmed.substring(match.range.last + 1).replace(Regex("<[^>]*>"), "").trim()
            if (lyric.isBlank()) continue

            lines.add(
                UnifiedLyricLine(
                    time = timeSec,
                    end = null,
                    text = lyric
                )
            )
        }

        if (lines.isEmpty()) return emptyList()

        lines.sortBy { it.time }

        // Infer ends
        return lines.mapIndexed { idx, line ->
            val nextTime = lines.getOrNull(idx + 1)?.time
            val endSec = nextTime?.coerceAtLeast(line.time + 0.5f) ?: (line.time + 4f)
            line.copy(end = endSec)
        }
    }
}
