package com.hanzicanvas.app.ui

import androidx.lifecycle.ViewModel
import com.hanzicanvas.app.model.AppScreen
import com.hanzicanvas.app.model.GridStyle
import com.hanzicanvas.app.model.PracticeItem
import com.hanzicanvas.app.model.PracticeUiState
import com.hanzicanvas.app.model.ReviewStatus
import com.hanzicanvas.app.model.SpeechDialect
import com.hanzicanvas.app.model.StrokePath
import com.hanzicanvas.app.util.ChineseTextParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PracticeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(PracticeUiState())
    val uiState: StateFlow<PracticeUiState> = _uiState.asStateFlow()

    private fun clearAllStrokes(items: List<PracticeItem>): List<PracticeItem> =
        items.map { if (it.strokes.isEmpty()) it else it.copy(strokes = emptyList()) }

    fun updateInputText(text: String) {
        _uiState.update { it.copy(rawInputText = text) }
    }

    fun loadSampleParagraph() {
        val sample = "学而时习之，不亦说乎？有朋自远方来，不亦乐乎？今天天气很好，我们在公园里散步、喝茶，聊聊最近读过的书。"
        _uiState.update { it.copy(rawInputText = sample) }
    }

    fun setSpeechDialect(dialect: SpeechDialect) {
        _uiState.update { it.copy(speechDialect = dialect) }
    }

    fun setTtsStatusMessage(message: String?) {
        _uiState.update { it.copy(ttsStatusMessage = message) }
    }

    fun startPractice() {
        val raw = _uiState.value.rawInputText
        val (tokens, items) = ChineseTextParser.parse(raw)
        if (items.isEmpty()) return

        _uiState.update {
            it.copy(
                screen = AppScreen.PRACTICE,
                tokens = tokens,
                allItems = items,
                activeQueueIds = items.map { item -> item.id },
                currentQueueIndex = 0,
                isReviewRound = false,
                isSessionComplete = false,
                isFlipped = false,
                showReferenceOverlay = false
            )
        }
    }

    fun returnToInput() {
        _uiState.update {
            it.copy(
                screen = AppScreen.INPUT,
                isFlipped = false,
                showReferenceOverlay = false,
                isSessionComplete = false
            )
        }
    }

    fun addStroke(stroke: StrokePath) {
        val currentId = _uiState.value.currentItem?.id ?: return
        _uiState.update { state ->
            state.copy(
                allItems = state.allItems.map { item ->
                    if (item.id == currentId) item.copy(strokes = item.strokes + stroke) else item
                }
            )
        }
    }

    fun undoStroke() {
        val currentId = _uiState.value.currentItem?.id ?: return
        _uiState.update { state ->
            state.copy(
                allItems = state.allItems.map { item ->
                    if (item.id == currentId && item.strokes.isNotEmpty()) {
                        item.copy(strokes = item.strokes.dropLast(1))
                    } else item
                }
            )
        }
    }

    fun clearCanvas() {
        val currentId = _uiState.value.currentItem?.id ?: return
        _uiState.update { state ->
            state.copy(
                allItems = state.allItems.map { item ->
                    if (item.id == currentId) item.copy(strokes = emptyList()) else item
                }
            )
        }
    }

    fun toggleFlip() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun toggleReferenceOverlay() {
        _uiState.update { it.copy(showReferenceOverlay = !it.showReferenceOverlay) }
    }

    fun toggleContext() {
        _uiState.update { it.copy(showContext = !it.showContext) }
    }

    fun togglePinyin() {
        _uiState.update { it.copy(showPinyin = !it.showPinyin) }
    }

    fun toggleStylusOnly() {
        _uiState.update { it.copy(stylusOnly = !it.stylusOnly) }
    }

    fun toggleAutoSpeak() {
        _uiState.update { it.copy(autoSpeak = !it.autoSpeak) }
    }

    fun cycleGridStyle() {
        _uiState.update { state ->
            val next = when (state.gridStyle) {
                GridStyle.MI -> GridStyle.TIAN
                GridStyle.TIAN -> GridStyle.NONE
                GridStyle.NONE -> GridStyle.MI
            }
            state.copy(gridStyle = next)
        }
    }

    fun goNext() {
        _uiState.update { state ->
            val clearedItems = clearAllStrokes(state.allItems)
            if (state.currentQueueIndex + 1 < state.activeQueueIds.size) {
                state.copy(
                    allItems = clearedItems,
                    currentQueueIndex = state.currentQueueIndex + 1,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            } else {
                state.copy(
                    allItems = clearedItems,
                    isSessionComplete = true,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            }
        }
    }

    fun goPrevious() {
        _uiState.update { state ->
            val clearedItems = clearAllStrokes(state.allItems)
            if (state.isSessionComplete) {
                state.copy(
                    allItems = clearedItems,
                    isSessionComplete = false,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            } else if (state.currentQueueIndex > 0) {
                state.copy(
                    allItems = clearedItems,
                    currentQueueIndex = state.currentQueueIndex - 1,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            } else state
        }
    }

    fun jumpToToken(tokenIndex: Int) {
        _uiState.update { state ->
            val targetItem = state.allItems.firstOrNull { it.tokenIndex == tokenIndex }
                ?: return@update state
            val targetQueueIndex = state.activeQueueIds.indexOf(targetItem.id)
            if (targetQueueIndex == -1) return@update state

            state.copy(
                allItems = clearAllStrokes(state.allItems),
                currentQueueIndex = targetQueueIndex,
                isSessionComplete = false,
                isFlipped = false,
                showReferenceOverlay = false
            )
        }
    }

    fun markCurrentAndAdvance(status: ReviewStatus) {
        val currentId = _uiState.value.currentItem?.id ?: return
        _uiState.update { state ->
            val updatedItems = state.allItems.map { item ->
                if (item.id == currentId) {
                    item.copy(status = status, strokes = emptyList())
                } else if (item.strokes.isNotEmpty()) {
                    item.copy(strokes = emptyList())
                } else {
                    item
                }
            }
            val nextIndex = state.currentQueueIndex + 1
            if (nextIndex < state.activeQueueIds.size) {
                state.copy(
                    allItems = updatedItems,
                    currentQueueIndex = nextIndex,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            } else {
                state.copy(
                    allItems = updatedItems,
                    isSessionComplete = true,
                    isFlipped = false,
                    showReferenceOverlay = false
                )
            }
        }
    }

    fun startRetryRound() {
        _uiState.update { state ->
            val retryIds = state.allItems
                .filter { it.status == ReviewStatus.RETRY }
                .map { it.id }
            if (retryIds.isEmpty()) return@update state

            val clearedItems = state.allItems.map { item ->
                if (item.id in retryIds) item.copy(strokes = emptyList(), status = ReviewStatus.UNGRADED)
                else item.copy(strokes = emptyList())
            }
            state.copy(
                allItems = clearedItems,
                activeQueueIds = retryIds,
                currentQueueIndex = 0,
                isReviewRound = true,
                isSessionComplete = false,
                isFlipped = false,
                showReferenceOverlay = false
            )
        }
    }

    fun restartFullParagraph() {
        _uiState.update { state ->
            val resetItems = state.allItems.map {
                it.copy(strokes = emptyList(), status = ReviewStatus.UNGRADED)
            }
            state.copy(
                allItems = resetItems,
                activeQueueIds = resetItems.map { it.id },
                currentQueueIndex = 0,
                isReviewRound = false,
                isSessionComplete = false,
                isFlipped = false,
                showReferenceOverlay = false
            )
        }
    }
}