package com.hanzicanvas.app.model

import androidx.compose.ui.geometry.Offset

enum class GridStyle(val label: String) {
    MI("米字格"),
    TIAN("田字格"),
    NONE("Blank")
}

enum class SpeechDialect(val label: String, val languageTag: String) {
    MANDARIN_CN("Simplified (zh-CN)", "zh-CN"),
    MANDARIN_TW("Traditional (zh-TW)", "zh-TW")
}

enum class ReviewStatus {
    UNGRADED,
    GOT_IT,
    RETRY
}

data class StrokePoint(
    val offset: Offset,
    val pressure: Float = 1f
)

data class StrokePath(
    val points: List<StrokePoint>
)

data class ParagraphToken(
    val text: String,
    val isChineseChar: Boolean,
    val practiceItemId: Int? = null
)

data class PracticeItem(
    val id: Int,
    val character: Char,
    val tokenIndex: Int,
    val pinyin: String,
    val contextSentence: String,
    val strokes: List<StrokePath> = emptyList(),
    val status: ReviewStatus = ReviewStatus.UNGRADED
)

enum class AppScreen {
    INPUT,
    PRACTICE
}

data class PracticeUiState(
    val screen: AppScreen = AppScreen.INPUT,
    val rawInputText: String = "",
    val tokens: List<ParagraphToken> = emptyList(),
    val allItems: List<PracticeItem> = emptyList(),
    val activeQueueIds: List<Int> = emptyList(),
    val currentQueueIndex: Int = 0,
    val isReviewRound: Boolean = false,
    val isSessionComplete: Boolean = false,
    val isFlipped: Boolean = false,
    val showReferenceOverlay: Boolean = false,
    val showContext: Boolean = true,
    val showPinyin: Boolean = true,
    val stylusOnly: Boolean = true,
    val autoSpeak: Boolean = false,
    val gridStyle: GridStyle = GridStyle.MI,
    val speechDialect: SpeechDialect = SpeechDialect.MANDARIN_CN,
    val ttsStatusMessage: String? = null
) {
    val currentItem: PracticeItem?
        get() {
            val id = activeQueueIds.getOrNull(currentQueueIndex) ?: return null
            return allItems.firstOrNull { it.id == id }
        }

    val retryCount: Int
        get() = allItems.count { it.status == ReviewStatus.RETRY }

    val gotItCount: Int
        get() = allItems.count { it.status == ReviewStatus.GOT_IT }
}
