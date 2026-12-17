package com.nanerbs25.vimusicrevamped.utils

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class SynchronizedLyrics(val rawText: String, private val positionProvider: () -> Long) {
    data class Word(val timestamp: Long, val text: String)
    data class Sentence(val timestamp: Long, val text: String, val words: List<Word> = emptyList())

    val sentences: List<Sentence> = parse(rawText)

    var index by mutableStateOf(currentIndex)
        private set

    private val currentIndex: Int
        get() {
            val pos = positionProvider()
            var index = -1
            for ((i, item) in sentences.withIndex()) {
                if (item.timestamp > pos) break
                index = i
            }
            return index
        }

    fun update(): Boolean {
        val newIndex = currentIndex
        return if (newIndex != index) {
            index = newIndex
            true
        } else {
            false
        }
    }

    companion object {
        private fun parse(raw: String): List<Sentence> {
            val result = mutableListOf<Sentence>()
            for (line in raw.trim().lines()) {
                val trimmed = line.trim()
                if (trimmed.startsWith("[ti:") ||
                    trimmed.startsWith("[ar:") ||
                    trimmed.startsWith("[al:") ||
                    trimmed.startsWith("[by:") ||
                    trimmed.startsWith("[offset:") ||
                    trimmed.startsWith("[re:") ||
                    trimmed.startsWith("[ve:") ||
                    trimmed.startsWith("[length:") ||
                    trimmed.startsWith("[hash:")
                ) {
                    continue
                }

                try {
                    val timestampEnd = trimmed.indexOf(']')
                    if (timestampEnd in 1..11) {
                        val timeStr = trimmed.substring(1, timestampEnd)
                        val position = parseTimestamp(timeStr) ?: continue
                        val rawText = trimmed.substring(timestampEnd + 1).trim()

                        val wordRegex = Regex("<(\\d{2}:)?(\\d{2}[.:,]\\d{2,3})>([^<]+)")
                        val words = mutableListOf<Word>()
                        var matchResult = wordRegex.find(rawText)
                        while (matchResult != null) {
                            val timePart = matchResult.groupValues[1] + matchResult.groupValues[2]
                            val wordText = matchResult.groupValues[3]
                            parseTimestamp(timePart)?.let { words.add(Word(it, wordText)) }
                            matchResult = matchResult.next()
                        }

                        val cleanText = rawText.replace(Regex("<[0-9:.,]+>"), "").trim()
                        result.add(Sentence(position, cleanText, words))
                    }
                } catch (_: Throwable) {
                }
            }
            return result.sortedBy { it.timestamp }
        }

        private fun parseTimestamp(timeStr: String): Long? {
            val parts = timeStr.split(':', '.', ',')
            return when (parts.size) {
                3 -> {
                    val min = parts[0].toLongOrNull() ?: return null
                    val sec = parts[1].toLongOrNull() ?: return null
                    val msStr = parts[2]
                    val ms = when (msStr.length) {
                        1 -> (msStr.toLongOrNull() ?: return null) * 100L
                        2 -> (msStr.toLongOrNull() ?: return null) * 10L
                        3 -> msStr.toLongOrNull() ?: return null
                        else -> (msStr.take(3).toLongOrNull() ?: return null)
                    }
                    min * 60000L + sec * 1000L + ms
                }
                2 -> {
                    val min = parts[0].toLongOrNull() ?: return null
                    val sec = parts[1].toLongOrNull() ?: return null
                    min * 60000L + sec * 1000L
                }
                1 -> parts[0].toLongOrNull()
                else -> null
            }
        }
    }
}
