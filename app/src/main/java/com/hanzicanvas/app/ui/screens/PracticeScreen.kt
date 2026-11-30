package com.hanzicanvas.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hanzicanvas.app.model.ParagraphToken
import com.hanzicanvas.app.model.PracticeItem
import com.hanzicanvas.app.model.PracticeUiState
import com.hanzicanvas.app.model.ReviewStatus
import com.hanzicanvas.app.model.StrokePath
import com.hanzicanvas.app.ui.components.StylusCanvas
import com.hanzicanvas.app.ui.components.TtsStatusBanner

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeScreen(
    uiState: PracticeUiState,
    onBackToInput: () -> Unit,
    onAddStroke: (StrokePath) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleFlip: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleContext: () -> Unit,
    onTogglePinyin: () -> Unit,
    onToggleStylusOnly: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onCycleGrid: () -> Unit,
    onSpeakCharacter: (Char) -> Unit,
    onSpeakContext: (String) -> Unit,
    onRetryTts: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onGrade: (ReviewStatus) -> Unit,
    onStartRetryRound: () -> Unit,
    onRestartFull: () -> Unit
) {
    val currentItem = uiState.currentItem

    // Optional auto-speak when advancing to a new character
    LaunchedEffect(currentItem?.id, uiState.autoSpeak, uiState.isSessionComplete) {
        if (uiState.autoSpeak && !uiState.isSessionComplete && currentItem != null) {
            onSpeakCharacter(currentItem.character)
        }
    }

    val total = uiState.activeQueueIds.size.coerceAtLeast(1)
    val progress = if (uiState.isSessionComplete) 1f else (uiState.currentQueueIndex + 1).toFloat() / total

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBackToInput) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to paragraph")
                        }
                    },
                    title = {
                        val roundLabel = if (uiState.isReviewRound) "Review Round" else "Practice"
                        val counterText = if (uiState.isSessionComplete) {
                            "$roundLabel Complete"
                        } else {
                            "$roundLabel · Character ${uiState.currentQueueIndex + 1} / $total"
                        }
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    actions = {
                        FilterChip(
                            selected = uiState.stylusOnly,
                            onClick = onToggleStylusOnly,
                            label = { Text(if (uiState.stylusOnly) "Stylus Only" else "Stylus + Touch") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        FilterChip(
                            selected = uiState.gridStyle.name != "NONE",
                            onClick = onCycleGrid,
                            label = { Text(uiState.gridStyle.label) },
                            leadingIcon = {
                                Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        )
                        Spacer(Modifier.width(12.dp))
                    }
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { innerPadding ->
        if (uiState.isSessionComplete || currentItem == null) {
            SessionCompleteView(
                uiState = uiState,
                onStartRetryRound = onStartRetryRound,
                onRestartFull = onRestartFull,
                onBackToInput = onBackToInput,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 700.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left pane: Context, Pinyin, TTS, Flip & Self-Assessment
                    Column(
                        modifier = Modifier
                            .weight(0.46f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        CueAndAudioCard(
                            tokens = uiState.tokens,
                            item = currentItem,
                            showContext = uiState.showContext,
                            showPinyin = uiState.showPinyin,
                            autoSpeak = uiState.autoSpeak,
                            ttsStatusMessage = uiState.ttsStatusMessage,
                            onToggleContext = onToggleContext,
                            onTogglePinyin = onTogglePinyin,
                            onToggleAutoSpeak = onToggleAutoSpeak,
                            onSpeakCharacter = { onSpeakCharacter(currentItem.character) },
                            onSpeakContext = { onSpeakContext(currentItem.contextSentence) },
                            onRetryTts = onRetryTts,
                            onInstallTtsVoice = onInstallTtsVoice,
                            onOpenTtsSettings = onOpenTtsSettings
                        )

                        FlipAndGradeCard(
                            uiState = uiState,
                            onToggleFlip = onToggleFlip,
                            onToggleOverlay = onToggleOverlay,
                            onGrade = onGrade,
                            onPrevious = onPrevious,
                            onNext = onNext
                        )
                    }

                    // Right pane: Writing Canvas / Flip Check Surface + Canvas Toolbar
                    Column(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        FlippableCanvasArea(
                            uiState = uiState,
                            item = currentItem,
                            onAddStroke = onAddStroke,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        CanvasToolbar(
                            canUndo = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            canClear = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            isFlipped = uiState.isFlipped,
                            showOverlay = uiState.showReferenceOverlay,
                            onUndo = onUndo,
                            onClear = onClear,
                            onToggleOverlay = onToggleOverlay,
                            onToggleFlip = onToggleFlip
                        )
                    }
                }
            } else {
                // Portrait tablet layout
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CueAndAudioCard(
                        tokens = uiState.tokens,
                        item = currentItem,
                        showContext = uiState.showContext,
                        showPinyin = uiState.showPinyin,
                        autoSpeak = uiState.autoSpeak,
                        ttsStatusMessage = uiState.ttsStatusMessage,
                        onToggleContext = onToggleContext,
                        onTogglePinyin = onTogglePinyin,
                        onToggleAutoSpeak = onToggleAutoSpeak,
                        onSpeakCharacter = { onSpeakCharacter(currentItem.character) },
                        onSpeakContext = { onSpeakContext(currentItem.contextSentence) },
                        onRetryTts = onRetryTts,
                        onInstallTtsVoice = onInstallTtsVoice,
                        onOpenTtsSettings = onOpenTtsSettings
                    )

                    FlippableCanvasArea(
                        uiState = uiState,
                        item = currentItem,
                        onAddStroke = onAddStroke,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                    )

                    CanvasToolbar(
                        canUndo = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                        canClear = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                        isFlipped = uiState.isFlipped,
                        showOverlay = uiState.showReferenceOverlay,
                        onUndo = onUndo,
                        onClear = onClear,
                        onToggleOverlay = onToggleOverlay,
                        onToggleFlip = onToggleFlip
                    )

                    FlipAndGradeCard(
                        uiState = uiState,
                        onToggleFlip = onToggleFlip,
                        onToggleOverlay = onToggleOverlay,
                        onGrade = onGrade,
                        onPrevious = onPrevious,
                        onNext = onNext
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CueAndAudioCard(
    tokens: List<ParagraphToken>,
    item: PracticeItem,
    showContext: Boolean,
    showPinyin: Boolean,
    autoSpeak: Boolean,
    ttsStatusMessage: String?,
    onToggleContext: () -> Unit,
    onTogglePinyin: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onSpeakCharacter: () -> Unit,
    onSpeakContext: () -> Unit,
    onRetryTts: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit
) {
    val highlightBg = MaterialTheme.colorScheme.primaryContainer
    val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer

    val contextAnnotated = if (showContext) {
        // Build a focused window of tokens around the target character
        val windowStart = (item.tokenIndex - 14).coerceAtLeast(0)
        val windowEnd = (item.tokenIndex + 15).coerceAtMost(tokens.size)
        buildAnnotatedString {
            if (windowStart > 0) append("…")
            for (i in windowStart until windowEnd) {
                val token = tokens[i]
                if (i == item.tokenIndex) {
                    withStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append("  ___  ")
                    }
                } else {
                    append(token.text)
                }
            }
            if (windowEnd < tokens.size) append("…")
        }
    } else {
        null
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (showContext) "Paragraph Context" else "Audio Cue",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = showContext,
                        onClick = onToggleContext,
                        label = { Text("Context") },
                        leadingIcon = {
                            Icon(
                                if (showContext) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = showPinyin,
                        onClick = onTogglePinyin,
                        label = { Text("Pinyin") },
                        leadingIcon = {
                            Icon(
                                if (showPinyin) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                    FilterChip(
                        selected = autoSpeak,
                        onClick = onToggleAutoSpeak,
                        label = { Text("Auto-TTS") }
                    )
                }
            }

            if (contextAnnotated != null) {
                Text(
                    text = contextAnnotated,
                    style = MaterialTheme.typography.titleLarge.copy(lineHeight = 34.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (showPinyin) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (item.pinyin.isNotBlank()) "Pinyin: ${item.pinyin}" else "Pinyin unavailable",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(onClick = onSpeakCharacter) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Speak Character")
                }
                if (showContext) {
                    OutlinedButton(onClick = onSpeakContext) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Speak Sentence")
                    }
                }
            }

            if (ttsStatusMessage != null) {
                TtsStatusBanner(
                    message = ttsStatusMessage,
                    onRetryTts = onRetryTts,
                    onInstallTtsVoice = onInstallTtsVoice,
                    onOpenTtsSettings = onOpenTtsSettings
                )
            }
        }
    }
}

@Composable
private fun FlippableCanvasArea(
    uiState: PracticeUiState,
    item: PracticeItem,
    onAddStroke: (StrokePath) -> Unit,
    modifier: Modifier = Modifier
) {
    val rotation by animateFloatAsState(
        targetValue = if (uiState.isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "cardFlip"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 14f * density
            },
        contentAlignment = Alignment.Center
    ) {
        if (rotation <= 90f) {
            // Front: Live stylus drawing canvas
            StylusCanvas(
                strokes = item.strokes,
                gridStyle = uiState.gridStyle,
                stylusOnly = uiState.stylusOnly,
                interactive = true,
                overlayReferenceChar = if (uiState.showReferenceOverlay) item.character else null,
                onStrokeCompleted = onAddStroke,
                modifier = Modifier.widthIn(max = 520.dp)
            )
        } else {
            // Back: Manual flip-to-check comparison view (un-mirrored)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { rotationY = 180f },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "Compare Your Writing",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // User's strokes
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Your Writing",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            StylusCanvas(
                                strokes = item.strokes,
                                gridStyle = uiState.gridStyle,
                                stylusOnly = true,
                                interactive = false,
                                overlayReferenceChar = if (uiState.showReferenceOverlay) item.character else null,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        // Reference Character
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Reference (${item.pinyin})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            BoxWithConstraints(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .border(
                                        2.dp,
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        RoundedCornerShape(20.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                val refFontSize = with(androidx.compose.ui.platform.LocalDensity.current) {
                                    (maxWidth.toPx() * 0.68f).toSp()
                                }
                                Text(
                                    text = item.character.toString(),
                                    fontSize = refFontSize,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasToolbar(
    canUndo: Boolean,
    canClear: Boolean,
    isFlipped: Boolean,
    showOverlay: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleFlip: () -> Unit
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedButton(onClick = onUndo, enabled = canUndo) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Undo")
        }
        OutlinedButton(onClick = onClear, enabled = canClear) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Clear")
        }
        FilterChip(
            selected = showOverlay,
            onClick = onToggleOverlay,
            label = { Text("Overlay Guide") },
            leadingIcon = {
                Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        )
        Button(onClick = onToggleFlip) {
            Icon(Icons.Rounded.Flip, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text(if (isFlipped) "Back to Canvas" else "Flip & Check")
        }
    }
}

@Composable
private fun FlipAndGradeCard(
    uiState: PracticeUiState,
    onToggleFlip: () -> Unit,
    onToggleOverlay: () -> Unit,
    onGrade: (ReviewStatus) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (uiState.isFlipped) "How did you do?" else "Check & Navigate",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (uiState.isFlipped) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onGrade(ReviewStatus.RETRY) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Practice Again")
                    }
                    Button(
                        onClick = { onGrade(ReviewStatus.GOT_IT) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Got It")
                    }
                }
            } else {
                Button(
                    onClick = onToggleFlip,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.Flip, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Flip Page to Check Answer")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = uiState.currentQueueIndex > 0
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Previous")
                }

                OutlinedButton(onClick = onToggleOverlay) {
                    Icon(Icons.Rounded.Layers, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (uiState.showReferenceOverlay) "Hide Overlay" else "Peek Overlay")
                }

                OutlinedButton(onClick = onNext) {
                    Text(
                        if (uiState.currentQueueIndex + 1 == uiState.activeQueueIds.size) "Finish"
                        else "Skip / Next"
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
private fun SessionCompleteView(
    uiState: PracticeUiState,
    onStartRetryRound: () -> Unit,
    onRestartFull: () -> Unit,
    onBackToInput: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 540.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(64.dp)
                )
                Text(
                    text = if (uiState.isReviewRound) "Review Round Complete!" else "Paragraph Complete!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Marked Got It: ${uiState.gotItCount}  ·  Marked Practice Again: ${uiState.retryCount}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(8.dp))

                if (uiState.retryCount > 0) {
                    Button(
                        onClick = onStartRetryRound,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Practice Missed Characters (${uiState.retryCount})")
                    }
                }

                OutlinedButton(
                    onClick = onRestartFull,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Restart Full Paragraph")
                }

                FilledTonalButton(
                    onClick = onBackToInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("New Paragraph")
                }
            }
        }
    }
}
