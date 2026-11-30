package com.hanzicanvas.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hanzicanvas.app.model.PracticeUiState
import com.hanzicanvas.app.model.SpeechDialect
import com.hanzicanvas.app.ui.components.TtsStatusBanner
import com.hanzicanvas.app.util.ChineseTextParser
import kotlinx.coroutines.launch

@Composable
fun InputScreen(
    uiState: PracticeUiState,
    onTextChange: (String) -> Unit,
    onLoadSample: () -> Unit,
    onDialectChange: (SpeechDialect) -> Unit,
    onRetryTts: () -> Unit,
    onInstallTtsVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onStartPractice: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val charCount = remember(uiState.rawInputText) {
        ChineseTextParser.countChineseCharacters(uiState.rawInputText)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader(Charsets.UTF_8)
                    ?.use { it.readText() }
                    .orEmpty()
                if (content.isNotBlank()) {
                    onTextChange(content)
                } else {
                    scope.launch { snackbarHostState.showSnackbar("Selected file is empty.") }
                }
            } catch (e: Exception) {
                scope.launch { snackbarHostState.showSnackbar("Could not read file: ${e.message}") }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 32.dp, vertical = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "HanziCanvas",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Upload or paste a Chinese paragraph to practice writing character by character with your stylus.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Practice Paragraph",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = onLoadSample) {
                                    Icon(Icons.Rounded.Edit, contentDescription = null)
                                    Spacer(Modifier.widthIn(min = 6.dp))
                                    Text("Load Sample")
                                }
                                OutlinedButton(
                                    onClick = { filePickerLauncher.launch(arrayOf("text/plain")) }
                                ) {
                                    Icon(Icons.Rounded.UploadFile, contentDescription = null)
                                    Spacer(Modifier.widthIn(min = 6.dp))
                                    Text("Upload .txt")
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.rawInputText,
                            onValueChange = onTextChange,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                            placeholder = {
                                Text("Paste Simplified or Traditional Chinese text here…")
                            },
                            textStyle = MaterialTheme.typography.bodyLarge,
                            shape = RoundedCornerShape(14.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (charCount == 1) "1 Chinese character detected"
                                else "$charCount Chinese characters detected",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (charCount > 0) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "TTS Voice:",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                SpeechDialect.entries.forEach { dialect ->
                                    FilterChip(
                                        selected = uiState.speechDialect == dialect,
                                        onClick = { onDialectChange(dialect) },
                                        label = { Text(dialect.label) }
                                    )
                                }
                            }
                        }

                        if (uiState.ttsStatusMessage != null) {
                            TtsStatusBanner(
                                message = uiState.ttsStatusMessage,
                                onRetryTts = onRetryTts,
                                onInstallTtsVoice = onInstallTtsVoice,
                                onOpenTtsSettings = onOpenTtsSettings
                            )
                        }
                    }
                }

                Button(
                    onClick = onStartPractice,
                    enabled = charCount > 0,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.widthIn(min = 8.dp))
                    Text(
                        text = if (charCount > 0) "Start Practice ($charCount characters)"
                        else "Enter or Upload Chinese Text to Start",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}
