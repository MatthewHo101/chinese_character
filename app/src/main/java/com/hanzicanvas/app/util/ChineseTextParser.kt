package com.hanzicanvas.app.util

import com.hanzicanvas.app.model.ParagraphToken
import com.hanzicanvas.app.model.PracticeItem
import net.sourceforge.pinyin4j.PinyinHelper
import net.sourceforge.pinyin4j.format.HanyuPinyinCaseType
import net.sourceforge.pinyin4j.format.HanyuPinyinOutputFormat
import net.sourceforge.pinyin4j.format.HanyuPinyinToneType
import net.sourceforge.pinyin4j.format.HanyuPinyinVCharType

object ChineseTextParser {

    private val pinyinFormat = HanyuPinyinOutputFormat().apply {
        caseType = HanyuPinyinCaseType.LOWERCASE
        toneType = HanyuPinyinToneType.WITH_TONE_MARK
        vCharType = HanyuPinyinVCharType.WITH_U_UNICODE
    }

    private val sentenceDelimiters = setOf('。', '！', '？', '!', '?', '；', ';', '\n')

    fun isChineseCharacter(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x4E00..0x9FFF) ||
            (code in 0x3400..0x4DBF) ||
            (code in 0xF900..0xFAFF)
    }

    fun countChineseCharacters(text: String): Int = text.count(::isChineseCharacter)

    fun toPinyin(ch: Char): String {
        return try {
            val results = PinyinHelper.toHanyuPinyinStringArray(ch, pinyinFormat)
            if (results.isNullOrEmpty()) {
                ""
            } else {
                results.distinct().take(2).joinToString(" / ")
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun parse(text: String): Pair<List<ParagraphToken>, List<PracticeItem>> {
        val tokens = mutableListOf<ParagraphToken>()
        val items = mutableListOf<PracticeItem>()
        var nextId = 0

        text.forEachIndexed { index, ch ->
            if (isChineseCharacter(ch)) {
                val id = nextId++
                tokens.add(ParagraphToken(text = ch.toString(), isChineseChar = true, practiceItemId = id))
                items.add(
                    PracticeItem(
                        id = id,
                        character = ch,
                        tokenIndex = index,
                        pinyin = toPinyin(ch),
                        contextSentence = extractSentenceAround(text, index)
                    )
                )
            } else {
                tokens.add(ParagraphToken(text = ch.toString(), isChineseChar = false))
            }
        }

        return tokens to items
    }

    private fun extractSentenceAround(text: String, charIndex: Int): String {
        var start = charIndex
        while (start > 0 && text[start - 1] !in sentenceDelimiters) {
            start--
        }
        var end = charIndex + 1
        while (end < text.length && text[end] !in sentenceDelimiters) {
            end++
        }
        if (end < text.length && text[end] in sentenceDelimiters && text[end] != '\n') {
            end++
        }
        return text.substring(start, end).trim()
    }
}
