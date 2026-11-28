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
            return if (index == -1) 0 else index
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
                try {
                    val timestampEnd = line.indexOf(']')
                    if (timestampEnd in 1..11) {
                        val timeStr = line.substring(1, timestampEnd)
                        val position = parseTimestamp(timeStr) ?: continue
                        val rawText = line.substring(timestampEnd + 1).trim()

                        val wordRegex = Regex("<(\\d{2}:)?(\\d{2}\\.\\d{2,3})>([^<]+)")
                        val words = mutableListOf<Word>()
                        var matchResult = wordRegex.find(rawText)
                        while (matchResult != null) {
                            val timePart = matchResult.groupValues[1] + matchResult.groupValues[2]
                            val wordText = matchResult.groupValues[3]
                            parseTimestamp(timePart)?.let { words.add(Word(it, wordText)) }
                            matchResult = matchResult.next()
                        }

                        val cleanText = rawText.replace(Regex("<[0-9:.]+>"), "").trim()
                        if (cleanText.isNotEmpty()) {
                            result.add(Sentence(position, cleanText, words))
                        }
                    }
                } catch (_: Throwable) {
                }
            }
            return result.sortedBy { it.timestamp }
        }

        private fun parseTimestamp(timeStr: String): Long? {
            val parts = timeStr.split(':', '.')
            return when (parts.size) {
                3 -> {
                    val min = parts[0].toLongOrNull() ?: 0L
                    val sec = parts[1].toLongOrNull() ?: 0L
                    val msStr = parts[2]
                    val ms = when (msStr.length) {
                        1 -> (msStr.toLongOrNull() ?: 0L) * 100L
                        2 -> (msStr.toLongOrNull() ?: 0L) * 10L
                        3 -> msStr.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    min * 60000L + sec * 1000L + ms
                }
                2 -> {
                    val min = parts[0].toLongOrNull() ?: 0L
                    val sec = parts[1].toLongOrNull() ?: 0L
                    min * 60000L + sec * 1000L
                }
                else -> null
            }
        }
    }
}
