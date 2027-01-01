/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Layar chat AI lengkap dengan gelembung pesan, rendering teks kaya, tabel native auto-measure, dan saran cepat biar diskusi riset makin gacor.
 */

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.ai.AiChatMessage
import id.ac.unimal.unimalone.ai.AiChatRole
import id.ac.unimal.unimalone.ai.AiConversationSummary
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.AiResponseFormatter
import id.ac.unimal.unimalone.ai.AiUiState
import id.ac.unimal.unimalone.ai.FormattedAiBlock
import id.ac.unimal.unimalone.ai.GroundingSource
import id.ac.unimal.unimalone.ai.InlineSegment
import id.ac.unimal.unimalone.ai.MathDisplayBlock
import id.ac.unimal.unimalone.ai.MathInlineView
import id.ac.unimal.unimalone.ai.MathLatexParser
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.ExpressiveBackButton
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    messages: List<AiChatMessage>,
    conversations: List<AiConversationSummary> = emptyList(),
    activeConversationId: String? = null,
    aiState: AiUiState,
    aiMode: AiMode,
    onModeChange: (AiMode) -> Unit,
    onSendPrompt: (String) -> Unit,
    onNewChat: () -> Unit,
    onOpenConversation: (String) -> Unit = {},
    onDeleteConversation: (String) -> Unit = {},
    onClearHistory: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var promptText by rememberSaveable { mutableStateOf("") }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming || messages.any { it.isStreaming }
    val listState = rememberSaveable(saver = LazyListState.Saver) { LazyListState() }

    val lastMessageLength = messages.lastOrNull()?.displayText?.length ?: 0
    LaunchedEffect(messages.size, lastMessageLength) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Minimal top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ExpressiveBackButton(
                contentDescription = stringResource(R.string.action_back),
                onClick = onBack,
                modifier = Modifier.testTag("ai_back_button")
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ai_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box {
                IconButton(
                    onClick = { showHistorySheet = true },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_history_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = stringResource(R.string.ai_history_open_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
                if (conversations.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 10.dp, end = 10.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
            if (messages.isNotEmpty() || isBusy) {
                IconButton(
                    onClick = {
                        promptText = ""
                        onNewChat()
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("ai_new_chat_button")
                ) {
                    Icon(
                        imageVector = if (isBusy) UnimalIcons.Stop else Icons.Outlined.AddComment,
                        contentDescription = if (isBusy) "Hentikan" else "Percakapan baru",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

        // Conversation thread
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (messages.isEmpty()) {
                val emptyScroll = rememberSaveableScrollState()
                Column(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .verticalScroll(emptyScroll)
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.ai_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Tanyakan topik riset, metode, atau diskusikan karya ilmiah dari RAMA.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(20.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SuggestionPill(
                            label = "Info publik Unimal",
                            onClick = {
                                onModeChange(AiMode.SEARCH_GROUNDING)
                                onSendPrompt("Cari informasi publik terbaru mengenai jadwal akademik Universitas Malikussaleh di Lhokseumawe.")
                            }
                        )
                        SuggestionPill(
                            label = "Ide rumusan skripsi",
                            onClick = {
                                onModeChange(AiMode.DEEP_THINKING)
                                onSendPrompt("Berikan 3 ide rumusan masalah skripsi bidang energi terbarukan dan informatika yang relevan dengan Aceh.")
                            }
                        )
                        SuggestionPill(
                            label = "RIS vs BibTeX",
                            onClick = {
                                onModeChange(AiMode.FAST_LITE)
                                onSendPrompt("Jelaskan perbedaan format sitasi RIS, BibTeX, dan CSV secara singkat.")
                            }
                        )
                    }
                    if (conversations.isNotEmpty()) {
                        Spacer(Modifier.height(28.dp))
                        RecentAiHistoryPreview(
                            conversations = conversations,
                            onSelect = onOpenConversation,
                            onViewAll = { showHistorySheet = true }
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        when (msg.role) {
                            AiChatRole.USER -> UserMessageBubble(msg)
                            AiChatRole.ASSISTANT -> AssistantMessageBlock(
                                message = msg,
                                onOpenSource = { url ->
                                    ExternalIntentHelper.openCampusUrl(
                                        context = context,
                                        rawUrl = url,
                                        allowPortalHttp = false,
                                        allowAnyPublicWebSource = true
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showHistorySheet) {
            AiHistorySheet(
                conversations = conversations,
                activeConversationId = activeConversationId,
                onSelect = onOpenConversation,
                onDelete = onDeleteConversation,
                onClearAll = onClearHistory,
                onDismiss = { showHistorySheet = false }
            )
        }

        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

        // Docked bottom composer
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        MinimalFilterPill(
                            label = stringResource(R.string.ai_mode_general),
                            selected = aiMode == AiMode.GENERAL,
                            onClick = { onModeChange(AiMode.GENERAL) }
                        )
                    }
                    item {
                        MinimalFilterPill(
                            label = stringResource(R.string.ai_mode_search),
                            selected = aiMode == AiMode.SEARCH_GROUNDING,
                            onClick = { onModeChange(AiMode.SEARCH_GROUNDING) }
                        )
                    }
                    item {
                        MinimalFilterPill(
                            label = stringResource(R.string.ai_mode_deep),
                            selected = aiMode == AiMode.DEEP_THINKING,
                            onClick = { onModeChange(AiMode.DEEP_THINKING) }
                        )
                    }
                    item {
                        MinimalFilterPill(
                            label = stringResource(R.string.ai_mode_fast),
                            selected = aiMode == AiMode.FAST_LITE,
                            onClick = { onModeChange(AiMode.FAST_LITE) }
                        )
                    }
                }
                Text(
                    text = aiMode.helperText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = promptText,
                        onValueChange = { promptText = it },
                        placeholder = {
                            Text(
                                text = if (messages.isEmpty()) stringResource(R.string.ai_prompt_hint)
                                else "Tulis pertanyaan lanjutan…",
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        minLines = 1,
                        maxLines = 4,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (!isBusy) {
                                    val text = promptText.trim()
                                    if (text.isNotEmpty()) {
                                        promptText = ""
                                        onSendPrompt(text)
                                    }
                                }
                            }
                        ),
                        shape = UnimalRadii.card,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_prompt_input")
                    )

                    Surface(
                        onClick = {
                            if (isBusy) {
                                onNewChat()
                            } else {
                                val text = promptText.trim()
                                if (text.isNotEmpty()) {
                                    promptText = ""
                                    onSendPrompt(text)
                                }
                            }
                        },
                        enabled = isBusy || promptText.isNotBlank(),
                        color = if (isBusy) MaterialTheme.colorScheme.surfaceContainerHigh
                        else if (promptText.isNotBlank()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = if (isBusy) MaterialTheme.colorScheme.onSurface
                        else if (promptText.isNotBlank()) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.outline,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isBusy) UnimalIcons.Stop else UnimalIcons.Send,
                                contentDescription = if (isBusy) "Hentikan" else stringResource(R.string.action_send),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMessageBubble(message: AiChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 6.dp, bottomStart = 18.dp, bottomEnd = 18.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!message.attachmentLabel.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Description,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = message.attachmentLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = message.displayText,
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssistantMessageBlock(
    message: AiChatMessage,
    onOpenSource: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val blocks = remember(message.displayText) { AiResponseFormatter.parseBlocks(message.displayText) }
    var copied by rememberSaveable(message.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800)
            copied = false
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (message.isError) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.displayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            return
        }

        if (message.isStreaming && message.displayText.isBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = "Menyusun jawaban…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return
        }

        if (message.isStreaming) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }

        SelectionContainer {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                blocks.forEachIndexed { idx, block ->
                    when (block) {
                        is FormattedAiBlock.Heading -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = if (idx == 0) 2.dp else 10.dp, bottom = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(18.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                RichAiText(
                                    raw = block.text,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is FormattedAiBlock.Subheading -> {
                            RichAiText(
                                raw = block.text,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = if (idx == 0) 0.dp else 6.dp)
                            )
                        }

                        is FormattedAiBlock.Paragraph -> {
                            RichAiText(
                                raw = block.text,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 24.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        is FormattedAiBlock.Bullet -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp)
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                )
                                RichAiText(
                                    raw = block.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 23.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is FormattedAiBlock.Numbered -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "${block.number}.",
                                    style = MaterialTheme.typography.bodyLarge.merge(TabularNumericStyle).copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        lineHeight = 23.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.widthIn(min = 20.dp)
                                )
                                RichAiText(
                                    raw = block.text,
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 23.5.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        is FormattedAiBlock.MathBlock -> {
                            MathDisplayBlock(
                                latex = block.latex,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        is FormattedAiBlock.Table -> {
                            NativeAiTable(
                                headers = block.headers,
                                rows = block.rows,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }

                        FormattedAiBlock.Divider -> {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = semantic.hairline,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        if (message.sources.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
            Text(
                text = "Sumber & Kutipan (${message.sources.size})",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                message.sources.forEachIndexed { idx, src ->
                    Surface(
                        onClick = { onOpenSource(src.url) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "[${idx + 1}]",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = src.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 220.dp)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = stringResource(R.string.ai_open_source_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
            }
        }

        if (!message.isStreaming && message.displayText.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                message.mode?.let { usedMode ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Mode ${usedMode.modelLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Surface(
                    onClick = {
                        val clean = AiResponseFormatter.toCleanPlainText(message.displayText)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Ringkasan Unimal One", clean))
                        copied = true
                    },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_copy_response_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) UnimalIcons.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (copied) "Tersalin" else "Salin",
                            tint = if (copied) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (copied) "Tersalin" else "Salin",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (copied) semantic.success else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionPill(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RichAiText(
    raw: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    if (raw.contains('\n')) {
        val lines = remember(raw) { raw.split('\n') }
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            lines.forEach { line ->
                if (line.isNotBlank()) {
                    RichAiSingleLine(raw = line, style = style, color = color)
                }
            }
        }
        return
    }
    RichAiSingleLine(raw = raw, style = style, color = color, modifier = modifier)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RichAiSingleLine(
    raw: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    val segments = remember(raw) { AiResponseFormatter.parseInlineSegments(raw) }
    val hasMath = remember(segments) { segments.any { it is InlineSegment.Math } }

    if (!hasMath) {
        Text(
            text = remember(raw) { AiResponseFormatter.toStyledText(raw) },
            style = style,
            color = color,
            modifier = modifier
        )
        return
    }

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        segments.forEach { seg ->
            when (seg) {
                is InlineSegment.Text -> {
                    val tokens = seg.raw.split(Regex("(?<=\\s)|(?=\\s)")).filter { it.isNotEmpty() }
                    tokens.forEach { piece ->
                        if (piece.isNotBlank()) {
                            Text(
                                text = AiResponseFormatter.toStyledText(piece),
                                style = style,
                                color = color,
                                modifier = Modifier.align(Alignment.CenterVertically)
                            )
                        }
                    }
                }
                is InlineSegment.Math -> {
                    Box(modifier = Modifier.align(Alignment.CenterVertically)) {
                        MathInlineView(
                            latex = seg.latex,
                            fontSize = style.fontSize,
                            color = color
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NativeAiTable(
    headers: List<String>,
    rows: List<List<String>>,
    modifier: Modifier = Modifier
) {
    val columnCount = headers.size.coerceAtLeast(1)
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f)
    val headerBorderColor = MaterialTheme.colorScheme.outlineVariant
    val headerBg = MaterialTheme.colorScheme.surfaceContainerHigh
    val evenBg = MaterialTheme.colorScheme.surfaceContainerLowest
    val oddBg = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.55f)
    val scrollState = rememberSaveableScrollState()
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val headerStyle = MaterialTheme.typography.labelMedium.copy(
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp
    )
    val cellStyle = MaterialTheme.typography.bodySmall.copy(
        fontSize = 13.sp,
        lineHeight = 18.5.sp
    )

    val naturalColWidths: List<Dp> = remember(headers, rows, density, headerStyle, cellStyle) {
        val horizontalPad = 24.dp + 6.dp
        val minWidth = 76.dp
        val maxWidth = 220.dp
        List(columnCount) { col ->
            val headerSample = plainCellMeasureText(headers.getOrNull(col).orEmpty())
            var maxPx = measureLongestLinePx(textMeasurer, headerSample, headerStyle)
            for (row in rows) {
                val cellSample = plainCellMeasureText(row.getOrNull(col).orEmpty())
                val px = measureLongestLinePx(textMeasurer, cellSample, cellStyle)
                if (px > maxPx) maxPx = px
            }
            val measuredDp = with(density) { maxPx.toDp() } + horizontalPad
            measuredDp.coerceIn(minWidth, maxWidth)
        }
    }

    val dividerThickness = 0.5.dp
    val outerBorderWidth = 0.75.dp
    val totalDividerWidth = dividerThickness * (columnCount - 1)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableInnerWidth = (maxWidth - outerBorderWidth * 2).coerceAtLeast(0.dp)
            val totalNaturalWidth = naturalColWidths.fold(0.dp) { acc, w -> acc + w } + totalDividerWidth
            val needsScroll = totalNaturalWidth > availableInnerWidth && availableInnerWidth > 0.dp

            val finalColWidths = remember(naturalColWidths, availableInnerWidth, needsScroll) {
                if (needsScroll || totalNaturalWidth <= 0.dp) {
                    naturalColWidths
                } else {
                    val colSum = naturalColWidths.fold(0.dp) { acc, w -> acc + w }
                    val extra = (availableInnerWidth - colSum - totalDividerWidth).coerceAtLeast(0.dp)
                    if (colSum <= 0.dp || extra <= 0.dp) {
                        naturalColWidths
                    } else {
                        naturalColWidths.map { w ->
                            w + extra * (w.value / colSum.value)
                        }
                    }
                }
            }

            val tableWidth = finalColWidths.fold(0.dp) { acc, w -> acc + w } + totalDividerWidth

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = evenBg,
                border = BorderStroke(outerBorderWidth, headerBorderColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.horizontalScroll(scrollState, enabled = needsScroll)
                ) {
                    // Header row
                    Row(
                        modifier = Modifier
                            .width(tableWidth)
                            .height(IntrinsicSize.Min)
                            .background(headerBg)
                    ) {
                        for (col in 0 until columnCount) {
                            Box(
                                modifier = Modifier
                                    .width(finalColWidths[col])
                                    .fillMaxHeight()
                                    .semantics { heading() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                RichAiText(
                                    raw = headers.getOrNull(col).orEmpty(),
                                    style = headerStyle,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (col < columnCount - 1) {
                                Box(
                                    modifier = Modifier
                                        .width(dividerThickness)
                                        .fillMaxHeight()
                                        .background(headerBorderColor)
                                )
                            }
                        }
                    }

                    // Data rows
                    rows.forEachIndexed { rIdx, row ->
                        Box(
                            modifier = Modifier
                                .width(tableWidth)
                                .height(if (rIdx == 0) 0.75.dp else dividerThickness)
                                .background(if (rIdx == 0) headerBorderColor else borderColor)
                        )
                        val rowBg = if (rIdx % 2 == 0) evenBg else oddBg
                        Row(
                            modifier = Modifier
                                .width(tableWidth)
                                .height(IntrinsicSize.Min)
                                .background(rowBg)
                        ) {
                            for (col in 0 until columnCount) {
                                Box(
                                    modifier = Modifier
                                        .width(finalColWidths[col])
                                        .fillMaxHeight()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    RichAiText(
                                        raw = row.getOrNull(col).orEmpty(),
                                        style = cellStyle,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (col < columnCount - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(dividerThickness)
                                            .fillMaxHeight()
                                            .background(borderColor)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (scrollState.maxValue > 0) {
            Text(
                text = "Geser tabel ke samping untuk kolom lainnya",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}

private fun plainCellMeasureText(raw: String): String {
    if (raw.isBlank()) return ""
    val segments = AiResponseFormatter.parseInlineSegments(raw)
    return segments.joinToString("") { seg ->
        when (seg) {
            is InlineSegment.Text -> AiResponseFormatter.toStyledText(seg.raw).text
            is InlineSegment.Math -> MathLatexParser.toUnicodeFallback(seg.latex)
        }
    }
}

private fun measureLongestLinePx(
    measurer: androidx.compose.ui.text.TextMeasurer,
    text: String,
    style: TextStyle
): Int {
    if (text.isBlank()) return 0
    var maxPx = 0
    for (line in text.split('\n')) {
        val sample = line.trim()
        if (sample.isEmpty()) continue
        val width = measurer.measure(text = sample, style = style, maxLines = 1).size.width
        if (width > maxPx) maxPx = width
    }
    return maxPx
}
