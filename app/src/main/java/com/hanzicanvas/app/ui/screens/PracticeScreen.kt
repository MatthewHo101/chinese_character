package com.hanzicanvas.app.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
    onRestartFull: () -> Unit,
    clickableTokenIndices: Set<Int>? = null,
    onJumpToToken: (Int) -> Unit = {}
) {
    val currentItem = uiState.currentItem

    LaunchedEffect(currentItem?.id, uiState.autoSpeak, uiState.isSessionComplete) {
        if (uiState.autoSpeak && !uiState.isSessionComplete && currentItem != null) {
            onSpeakCharacter(currentItem.character)
        }
    }

    // Never retain strokes when switching to another character
    LaunchedEffect(currentItem?.id) {
        if (currentItem != null && currentItem.strokes.isNotEmpty()) {
            onClear()
        }
    }

    val handleNext: () -> Unit = {
        if (currentItem?.strokes?.isNotEmpty() == true) {
            onClear()
        }
        onNext()
    }

    val handlePrevious: () -> Unit = {
        if (currentItem?.strokes?.isNotEmpty() == true) {
            onClear()
        }
        onPrevious()
    }

    val handleGrade: (ReviewStatus) -> Unit = { status ->
        if (currentItem?.strokes?.isNotEmpty() == true) {
            onClear()
        }
        onGrade(status)
    }

    val handleJumpToToken: (Int) -> Unit = { tokenIndex ->
        if (tokenIndex != currentItem?.tokenIndex) {
            if (currentItem?.strokes?.isNotEmpty() == true) {
                onClear()
            }
            onJumpToToken(tokenIndex)
        }
    }

    val total = uiState.activeQueueIds.size.coerceAtLeast(1)
    val progress = if (uiState.isSessionComplete) 1f else (uiState.currentQueueIndex + 1).toFloat() / total
    val isLastItem = uiState.currentQueueIndex + 1 == uiState.activeQueueIds.size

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
                        val roundLabel = if (uiState.isReviewRound) "Review" else "Practice"
                        val counterText = if (uiState.isSessionComplete) {
                            "$roundLabel Complete"
                        } else {
                            "$roundLabel · ${uiState.currentQueueIndex + 1} / $total"
                        }
                        Text(
                            text = counterText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    },
                    actions = {
                        FilterChip(
                            selected = uiState.stylusOnly,
                            onClick = onToggleStylusOnly,
                            label = { Text(if (uiState.stylusOnly) "Stylus" else "Touch") },
                            leadingIcon = {
                                Icon(Icons.Rounded.Draw, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        FilterChip(
                            selected = uiState.gridStyle.name != "NONE",
                            onClick = onCycleGrid,
                            label = { Text(uiState.gridStyle.label) },
                            leadingIcon = {
                                Icon(Icons.Rounded.GridOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                        Spacer(Modifier.width(8.dp))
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

        // Single-screen layout sized for compact 3:2 tablets (e.g. OPPO Pad Mini) with zero page scrolling.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            val isLandscape = maxWidth > maxHeight && maxWidth >= 640.dp

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left pane: expandable cue/audio card + bottom grade/nav bar
                    Column(
                        modifier = Modifier
                            .weight(0.40f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CueAndAudioCard(
                            tokens = uiState.tokens,
                            item = currentItem,
                            showContext = uiState.showContext,
                            showPinyin = uiState.showPinyin,
                            autoSpeak = uiState.autoSpeak,
                            ttsStatusMessage = uiState.ttsStatusMessage,
                            isLandscape = true,
                            clickableTokenIndices = clickableTokenIndices,
                            onJumpToToken = handleJumpToToken,
                            onToggleContext = onToggleContext,
                            onTogglePinyin = onTogglePinyin,
                            onToggleAutoSpeak = onToggleAutoSpeak,
                            onSpeakCharacter = { onSpeakCharacter(currentItem.character) },
                            onSpeakContext = { onSpeakContext(currentItem.contextSentence) },
                            onRetryTts = onRetryTts,
                            onInstallTtsVoice = onInstallTtsVoice,
                            onOpenTtsSettings = onOpenTtsSettings,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(Modifier.height(10.dp))

                        CompactBottomBar(
                            isFlipped = uiState.isFlipped,
                            canGoPrevious = uiState.currentQueueIndex > 0,
                            isLastItem = isLastItem,
                            onPrevious = handlePrevious,
                            onNext = handleNext,
                            onGrade = handleGrade
                        )
                    }

                    // Right pane: square writing canvas + vertical action rail (with Next Word) right beside it
                    Row(
                        modifier = Modifier
                            .weight(0.60f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlippableCanvasArea(
                            uiState = uiState,
                            item = currentItem,
                            onAddStroke = onAddStroke,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        WritingSideRail(
                            canUndo = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            canClear = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            isFlipped = uiState.isFlipped,
                            showOverlay = uiState.showReferenceOverlay,
                            isLastItem = isLastItem,
                            onUndo = onUndo,
                            onClear = onClear,
                            onToggleOverlay = onToggleOverlay,
                            onToggleFlip = onToggleFlip,
                            onNext = handleNext
                        )
                    }
                }
            } else {
                // Portrait compact tablet layout: fits 100% on screen with scrollable context box
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CueAndAudioCard(
                        tokens = uiState.tokens,
                        item = currentItem,
                        showContext = uiState.showContext,
                        showPinyin = uiState.showPinyin,
                        autoSpeak = uiState.autoSpeak,
                        ttsStatusMessage = uiState.ttsStatusMessage,
                        isLandscape = false,
                        clickableTokenIndices = clickableTokenIndices,
                        onJumpToToken = handleJumpToToken,
                        onToggleContext = onToggleContext,
                        onTogglePinyin = onTogglePinyin,
                        onToggleAutoSpeak = onToggleAutoSpeak,
                        onSpeakCharacter = { onSpeakCharacter(currentItem.character) },
                        onSpeakContext = { onSpeakContext(currentItem.contextSentence) },
                        onRetryTts = onRetryTts,
                        onInstallTtsVoice = onInstallTtsVoice,
                        onOpenTtsSettings = onOpenTtsSettings
                    )

                    // Writing canvas fills remaining height (scaled slightly smaller inside FlippableCanvasArea)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FlippableCanvasArea(
                            uiState = uiState,
                            item = currentItem,
                            onAddStroke = onAddStroke,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        WritingSideRail(
                            canUndo = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            canClear = currentItem.strokes.isNotEmpty() && !uiState.isFlipped,
                            isFlipped = uiState.isFlipped,
                            showOverlay = uiState.showReferenceOverlay,
                            isLastItem = isLastItem,
                            onUndo = onUndo,
                            onClear = onClear,
                            onToggleOverlay = onToggleOverlay,
                            onToggleFlip = onToggleFlip,
                            onNext = handleNext
                        )
                    }

                    CompactBottomBar(
                        isFlipped = uiState.isFlipped,
                        canGoPrevious = uiState.currentQueueIndex > 0,
                        isLastItem = isLastItem,
                        onPrevious = handlePrevious,
                        onNext = handleNext,
                        onGrade = handleGrade
                    )
                }
            }
        }
    }
}

private fun isCjkChar(c: Char): Boolean {
    val code = c.code
    return (code in 0x4E00..0x9FFF) ||
        (code in 0x3400..0x4DBF) ||
        (code in 0xF900..0xFAFF)
}

@Suppress("DEPRECATION")
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CueAndAudioCard(
    tokens: List<ParagraphToken>,
    item: PracticeItem,
    showContext: Boolean,
    showPinyin: Boolean,
    autoSpeak: Boolean,
    ttsStatusMessage: String?,
    isLandscape: Boolean,
    clickableTokenIndices: Set<Int>?,
    onJumpToToken: (Int) -> Unit,
    onToggleContext: () -> Unit,
    onTogglePinyin: () -> Unit,
    onToggleAutoSpeak: () -> Unit,
    onSpeakCharacter: () -> Unit,
    onSpeakContext: () -> Unit,
    onRetryTts: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val highlightBg = MaterialTheme.colorScheme.primaryContainer
    val highlightFg = MaterialTheme.colorScheme.onPrimaryContainer
    val clickableWordColor = MaterialTheme.colorScheme.primary
    val normalTextColor = MaterialTheme.colorScheme.onSurface

    var isContextExpanded by remember { mutableStateOf(false) }
    val contextScrollState = rememberScrollState()
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var currentBlankStartOffset = 0
    val contextAnnotated = if (showContext && tokens.isNotEmpty()) {
        buildAnnotatedString {
            tokens.forEachIndexed { i, token ->
                if (i == item.tokenIndex) {
                    currentBlankStartOffset = length
                    withStyle(
                        SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.Bold
                        )
                    ) {
                        append(" ___ ")
                    }
                } else {
                    val isTargetWord = clickableTokenIndices?.contains(i)
                        ?: token.text.any(::isCjkChar)

                    if (isTargetWord) {
                        pushStringAnnotation(tag = "TOKEN_INDEX", annotation = i.toString())
                        withStyle(
                            SpanStyle(
                                color = clickableWordColor,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(token.text)
                        }
                        pop()
                    } else {
                        withStyle(SpanStyle(color = normalTextColor)) {
                            append(token.text)
                        }
                    }
                }
            }
        }
    } else {
        null
    }

    // Auto-scroll passage so the active word's blank stays visible
    LaunchedEffect(item.tokenIndex, showContext, isContextExpanded, textLayoutResult) {
        val layout = textLayoutResult ?: return@LaunchedEffect
        val textLength = layout.layoutInput.text.length
        if (showContext && textLength > 0) {
            val safeOffset = currentBlankStartOffset.coerceIn(0, textLength - 1)
            val line = layout.getLineForOffset(safeOffset)
            val targetY = (layout.getLineTop(line) - 16f).toInt().coerceAtLeast(0)
            contextScrollState.animateScrollTo(targetY)
        }
    }

    Card(
        modifier = modifier.animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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

            if (contextAnnotated != null) {
                val collapsedMaxHeight = if (isLandscape) 84.dp else 68.dp
                val expandedMaxHeight = if (isLandscape) 300.dp else 210.dp

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isContextExpanded = !isContextExpanded }
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isContextExpanded) "Passage (tap any word)" else "Tap to expand passage",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isContextExpanded) "Collapse" else "Expand",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (isContextExpanded) {
                                        Icons.Rounded.ExpandLess
                                    } else {
                                        Icons.Rounded.ExpandMore
                                    },
                                    contentDescription = if (isContextExpanded) "Collapse passage" else "Expand passage",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = if (isContextExpanded) expandedMaxHeight else collapsedMaxHeight)
                                .verticalScroll(contextScrollState)
                        ) {
                            ClickableText(
                                text = contextAnnotated,
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    lineHeight = 28.sp,
                                    color = normalTextColor
                                ),
                                onTextLayout = { textLayoutResult = it },
                                onClick = { offset ->
                                    contextAnnotated
                                        .getStringAnnotations(
                                            tag = "TOKEN_INDEX",
                                            start = offset,
                                            end = offset
                                        )
                                        .firstOrNull()
                                        ?.item
                                        ?.toIntOrNull()
                                        ?.let(onJumpToToken)
                                }
                            )
                        }
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (showPinyin) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = item.pinyin.ifBlank { "—" },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onSpeakCharacter,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Word")
                }
                if (showContext) {
                    OutlinedButton(
                        onClick = onSpeakContext,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Sentence")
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
        animationSpec = tween(durationMillis = 320),
        label = "cardFlip"
    )
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Slightly smaller square writing space (82% of available bounds)
        val side = minOf(maxWidth, maxHeight) * 0.82f

        Box(
            modifier = Modifier
                .size(side)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * this.density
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
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                // Back: Single clean reference character (no redundant side-by-side comparison)
                val refFontSize = with(density) { (side.toPx() * 0.58f).toSp() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationY = 180f }
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            2.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                            RoundedCornerShape(20.dp)
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.pinyin.isNotBlank()) {
                        Text(
                            text = item.pinyin,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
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

@Composable
private fun WritingSideRail(
    canUndo: Boolean,
    canClear: Boolean,
    isFlipped: Boolean,
    showOverlay: Boolean,
    isLastItem: Boolean,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    onToggleOverlay: () -> Unit,
    onToggleFlip: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier.width(124.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Primary Next Word button right beside the writing canvas
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Text(
                text = if (isLastItem) "Finish" else "Next Word",
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1
            )
            Spacer(Modifier.width(4.dp))
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
        }

        FilledTonalButton(
            onClick = onToggleFlip,
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (isFlipped) "Canvas" else "Answer", maxLines = 1)
        }

        OutlinedButton(
            onClick = onToggleOverlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text(if (showOverlay) "Hide" else "Guide", maxLines = 1)
        }

        OutlinedButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text("Undo", maxLines = 1)
        }

        OutlinedButton(
            onClick = onClear,
            enabled = canClear,
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            contentPadding = PaddingValues(horizontal = 10.dp)
        ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(5.dp))
            Text("Clear", maxLines = 1)
        }
    }
}

@Composable
private fun CompactBottomBar(
    isFlipped: Boolean,
    canGoPrevious: Boolean,
    isLastItem: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onGrade: (ReviewStatus) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrevious,
            enabled = canGoPrevious,
            modifier = Modifier.height(46.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("Prev")
        }

        if (isFlipped) {
            OutlinedButton(
                onClick = { onGrade(ReviewStatus.RETRY) },
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Retry Later", maxLines = 1)
            }
            Button(
                onClick = { onGrade(ReviewStatus.GOT_IT) },
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                ),
                contentPadding = PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Got It", maxLines = 1)
            }
        } else {
            Spacer(Modifier.weight(1f))
            OutlinedButton(
                onClick = { onGrade(ReviewStatus.RETRY) },
                modifier = Modifier.height(46.dp),
                contentPadding = PaddingValues(horizontal = 12.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("Mark Retry", maxLines = 1)
            }
            Button(
                onClick = onNext,
                modifier = Modifier.height(46.dp),
                contentPadding = PaddingValues(horizontal = 14.dp)
            ) {
                Text(if (isLastItem) "Finish" else "Next", maxLines = 1)
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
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
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = if (uiState.isReviewRound) "Review Round Complete!" else "Paragraph Complete!",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Marked Got It: ${uiState.gotItCount}  ·  Marked Retry: ${uiState.retryCount}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(Modifier.height(4.dp))

                if (uiState.retryCount > 0) {
                    Button(
                        onClick = onStartRetryRound,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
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
                        .height(48.dp)
                ) {
                    Text("Restart Full Paragraph")
                }

                FilledTonalButton(
                    onClick = onBackToInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("New Paragraph")
                }
            }
        }
    }
}