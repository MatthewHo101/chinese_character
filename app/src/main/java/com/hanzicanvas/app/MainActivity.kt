package com.hanzicanvas.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hanzicanvas.app.model.AppScreen
import com.hanzicanvas.app.ui.PracticeViewModel
import com.hanzicanvas.app.ui.screens.InputScreen
import com.hanzicanvas.app.ui.screens.PracticeScreen
import com.hanzicanvas.app.ui.theme.HanziCanvasTheme
import com.hanzicanvas.app.util.TtsManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HanziCanvasTheme {
                HanziCanvasApp()
            }
        }
    }
}

@Composable
fun HanziCanvasApp(viewModel: PracticeViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    val ttsManager = remember {
        TtsManager(context) { statusMessage ->
            viewModel.setTtsStatusMessage(statusMessage)
        }
    }

    LaunchedEffect(uiState.speechDialect) {
        ttsManager.setDialect(uiState.speechDialect)
    }

    DisposableEffect(context, ttsManager) {
        val lifecycle = (context as? LifecycleOwner)?.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ttsManager.refreshIfNeeded()
            }
        }
        lifecycle?.addObserver(observer)
        onDispose {
            lifecycle?.removeObserver(observer)
            ttsManager.shutdown()
        }
    }

    when (uiState.screen) {
        AppScreen.INPUT -> InputScreen(
            uiState = uiState,
            onTextChange = viewModel::updateInputText,
            onLoadSample = viewModel::loadSampleParagraph,
            onDialectChange = viewModel::setSpeechDialect,
            onRetryTts = ttsManager::retry,
            onInstallTtsVoice = ttsManager::installVoiceData,
            onOpenTtsSettings = ttsManager::openTtsSettings,
            onStartPractice = viewModel::startPractice
        )

        AppScreen.PRACTICE -> PracticeScreen(
            uiState = uiState,
            onBackToInput = viewModel::returnToInput,
            onAddStroke = viewModel::addStroke,
            onUndo = viewModel::undoStroke,
            onClear = viewModel::clearCanvas,
            onToggleFlip = viewModel::toggleFlip,
            onToggleOverlay = viewModel::toggleReferenceOverlay,
            onToggleContext = viewModel::toggleContext,
            onTogglePinyin = viewModel::togglePinyin,
            onToggleStylusOnly = viewModel::toggleStylusOnly,
            onToggleAutoSpeak = viewModel::toggleAutoSpeak,
            onCycleGrid = viewModel::cycleGridStyle,
            onSpeakCharacter = { ch -> ttsManager.speak(ch.toString(), speechRate = 0.78f) },
            onSpeakContext = { sentence -> ttsManager.speak(sentence, speechRate = 0.90f) },
            onRetryTts = ttsManager::retry,
            onInstallTtsVoice = ttsManager::installVoiceData,
            onOpenTtsSettings = ttsManager::openTtsSettings,
            onNext = viewModel::goNext,
            onPrevious = viewModel::goPrevious,
            onGrade = viewModel::markCurrentAndAdvance,
            onStartRetryRound = viewModel::startRetryRound,
            onRestartFull = viewModel::restartFullParagraph,
            onJumpToToken = viewModel::jumpToToken
        )
    }
}