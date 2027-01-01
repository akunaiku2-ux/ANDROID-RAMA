/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Sheet cepat 'Tanya AI' yang langsung muncul di atas alat riset aktif lengkap sama badge peringatan kalau payload masih pakai data contoh sintetis.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.ai.AiChatMessage
import id.ac.unimal.unimalone.ai.AiChatRole
import id.ac.unimal.unimalone.ai.AiContextPayload
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.AiToolBridge
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantBottomSheet(
    payload: AiContextPayload,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val aiService = remember { AiToolBridge.createService() }

    val messages = remember(payload.toolId) { mutableStateListOf<AiChatMessage>() }
    var input by rememberSaveable { mutableStateOf("") }
    var isLoading by rememberSaveable { mutableStateOf(false) }
    var includeRawText by rememberSaveable { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(AiMode.GENERAL) }

    fun sendQuestion(question: String) {
        val q = question.trim()
        if (q.isEmpty() || isLoading) return
        messages.add(AiChatMessage(role = AiChatRole.USER, displayText = q))
        input = ""
        isLoading = true
        scope.launch {
            val result = AiToolBridge.ask(
                service = aiService,
                payload = payload,
                userQuestion = q,
                includeRawText = includeRawText,
                history = messages.toList().dropLast(1),
                mode = selectedMode
            )
            messages.add(
                AiChatMessage(
                    role = AiChatRole.ASSISTANT,
                    displayText = result.text,
                    sources = result.sources,
                    mode = selectedMode
                )
            )
            isLoading = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Forum, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                    Column {
                        Text(stringResource(R.string.ai_sheet_title, payload.toolTitle), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        Text(stringResource(R.string.ai_sheet_disclaimer), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (payload.isSampleData) {
                            Text(
                                text = stringResource(R.string.sample_ai_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = semantic.warning
                            )
                        }
                    }
                }
                IconButton(
                    onClick = { messages.clear() },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.ai_sheet_clear))
                }
            }

            if (!payload.rawTextSnippet.isNullOrBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.ai_sheet_include_raw), style = MaterialTheme.typography.labelLarge)
                            Text(stringResource(R.string.ai_sheet_include_raw_desc), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = includeRawText, onCheckedChange = { includeRawText = it })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(AiMode.GENERAL, AiMode.FAST_LITE, AiMode.SEARCH_GROUNDING).forEach { mode ->
                    MinimalFilterPill(
                        label = mode.modelLabel,
                        selected = selectedMode == mode,
                        onClick = { selectedMode = mode }
                    )
                }
            }

            if (payload.suggestedActions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberSaveableScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    payload.suggestedActions.forEach { action ->
                        Surface(
                            onClick = { sendQuestion(action) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, semantic.hairline),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(action, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = semantic.hairline)

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 300.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (messages.isEmpty()) {
                    item(key = "ai_empty") {
                        Text(
                            stringResource(R.string.ai_sheet_empty, payload.toolTitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == AiChatRole.USER
                    Surface(
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = UnimalRadii.dense,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    stringResource(if (isUser) R.string.ai_sheet_user else R.string.ai_sheet_assistant),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!isUser) {
                                    val copiedMsg = stringResource(R.string.ai_sheet_copied)
                                    IconButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("AI", msg.displayText))
                                            onShowMessage(copiedMsg)
                                        },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = stringResource(R.string.ai_sheet_copy), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Text(msg.displayText, style = MaterialTheme.typography.bodyMedium)
                            if (msg.sources.isNotEmpty()) {
                                msg.sources.forEach { src ->
                                    Text("• ${src.title}: ${src.url}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(stringResource(R.string.ai_sheet_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { sendQuestion(input) }),
                    shape = UnimalRadii.dense,
                    modifier = Modifier.weight(1f).testTag("ai_sheet_input")
                )
                Surface(
                    onClick = { sendQuestion(input) },
                    enabled = !isLoading && input.isNotBlank(),
                    shape = UnimalRadii.dense,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp).testTag("ai_sheet_send_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = stringResource(R.string.ai_sheet_send), modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(0.dp))
            }
        }
    }
}
