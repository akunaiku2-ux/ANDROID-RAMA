package id.ac.unimal.unimalone.feature

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.ai.AiMode
import id.ac.unimal.unimalone.ai.AiResponseFormatter
import id.ac.unimal.unimalone.ai.AiUiState
import id.ac.unimal.unimalone.ai.FormattedAiBlock
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.ErrorStateCard
import id.ac.unimal.unimalone.design.ExpressiveBackButton
import id.ac.unimal.unimalone.design.LoadingStateCard
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.UnimalMotion
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiAssistantScreen(
    aiState: AiUiState,
    aiMode: AiMode,
    initialPrompt: String = "",
    onModeChange: (AiMode) -> Unit,
    onSendPrompt: (String) -> Unit,
    onClear: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var promptText by remember(initialPrompt) { mutableStateOf(initialPrompt) }
    val isBusy = aiState is AiUiState.Loading || aiState is AiUiState.Streaming

    LaunchedEffect(initialPrompt) {
        if (initialPrompt.isNotBlank()) {
            promptText = initialPrompt
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Minimal calm top bar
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
                Text(
                    text = aiMode.modelLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Minimal mode pill strip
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

                // Borderless calm composer (Claude/Perplexity feel)
                TextField(
                    value = promptText,
                    onValueChange = { promptText = it },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.ai_prompt_hint),
                            color = MaterialTheme.colorScheme.outline
                        )
                    },
                    minLines = 3,
                    maxLines = 7,
                    shape = RoundedCornerShape(14.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_prompt_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onSendPrompt(promptText) },
                        enabled = promptText.isNotBlank() && !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("ai_send_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.action_send))
                    }
                    Surface(
                        onClick = {
                            if (isBusy || promptText.isNotBlank() || aiState !is AiUiState.Idle) {
                                if (!isBusy) promptText = ""
                                onClear()
                            }
                        },
                        enabled = isBusy || promptText.isNotBlank() || aiState !is AiUiState.Idle,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_clear_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isBusy) Icons.Outlined.Stop else Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Text(
                                text = if (isBusy) "Stop" else stringResource(R.string.action_clear),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Quiet 1-line privacy caption
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.ai_privacy_banner),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }

                if (aiState is AiUiState.Idle) {
                    Spacer(Modifier.height(2.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SuggestionPill(
                            label = "Info publik Unimal",
                            onClick = {
                                onModeChange(AiMode.SEARCH_GROUNDING)
                                promptText = "Cari informasi publik terbaru mengenai jadwal akademik atau fasilitas resmi Universitas Malikussaleh di Lhokseumawe."
                            }
                        )
                        SuggestionPill(
                            label = "Ide rumusan skripsi",
                            onClick = {
                                onModeChange(AiMode.DEEP_THINKING)
                                promptText = "Bantu rumuskan 3 ide rumusan masalah skripsi interdisipliner bidang energi terbarukan dan kecerdasan buatan yang relevan dengan Aceh."
                            }
                        )
                        SuggestionPill(
                            label = "RIS vs BibTeX",
                            onClick = {
                                onModeChange(AiMode.FAST_LITE)
                                promptText = "Jelaskan perbedaan format sitasi RIS, BibTeX, dan APA secara ringkas."
                            }
                        )
                    }
                }

                AnimatedContent(
                    targetState = aiState,
                    contentKey = { it::class.simpleName },
                    transitionSpec = {
                        fadeIn(tween(UnimalMotion.EnterDurationMs)) togetherWith
                            fadeOut(tween(UnimalMotion.ExitDurationMs))
                    },
                    label = "ai_response_state"
                ) { state ->
                    when (state) {
                        AiUiState.Idle -> Unit
                        AiUiState.Loading -> {
                            LoadingStateCard("Memproses dengan ${aiMode.modelLabel}…")
                        }
                        is AiUiState.Streaming -> {
                            OpenAiResponse(
                                text = state.text,
                                sources = state.sources,
                                label = "Menyusun ringkasan…",
                                isStreaming = true,
                                onOpenSource = { url ->
                                    ExternalIntentHelper.openCampusUrl(context, url, allowPortalHttp = false, allowAnyPublicWebSource = true)
                                }
                            )
                        }
                        is AiUiState.Success -> {
                            OpenAiResponse(
                                text = state.text,
                                sources = state.sources,
                                label = state.mode.modelLabel,
                                isStreaming = false,
                                onOpenSource = { url ->
                                    ExternalIntentHelper.openCampusUrl(context, url, allowPortalHttp = false, allowAnyPublicWebSource = true)
                                }
                            )
                        }
                        is AiUiState.Error -> {
                            ErrorStateCard(
                                message = state.message,
                                retryLabel = stringResource(R.string.action_retry),
                                onRetry = { if (promptText.isNotBlank()) onSendPrompt(promptText) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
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
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(9.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OpenAiResponse(
    text: String,
    sources: List<id.ac.unimal.unimalone.ai.GroundingSource>,
    label: String,
    isStreaming: Boolean,
    onOpenSource: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val blocks = remember(text) { AiResponseFormatter.parseBlocks(text) }
    var copied by remember(text) { mutableStateOf(false) }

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
        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (!isStreaming && text.isNotBlank()) {
                Surface(
                    onClick = {
                        val clean = AiResponseFormatter.toCleanPlainText(text)
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("Ringkasan AI Unimal One", clean))
                        copied = true
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ai_copy_response_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Rounded.Check else Icons.Outlined.ContentCopy,
                            contentDescription = if (copied) "Tersalin" else "Salin ringkasan",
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

        if (isStreaming) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeCap = StrokeCap.Round
            )
        }

        // Formatted clean prose (zero raw Markdown symbols, selectable for students)
        SelectionContainer {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                blocks.forEachIndexed { idx, block ->
                    when (block) {
                        is FormattedAiBlock.Heading -> {
                            Text(
                                text = AiResponseFormatter.toStyledText(block.text),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    lineHeight = 21.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = if (idx == 0) 0.dp else 8.dp)
                            )
                        }

                        is FormattedAiBlock.Paragraph -> {
                            Text(
                                text = AiResponseFormatter.toStyledText(block.text),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 24.5.sp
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
                                        .background(MaterialTheme.colorScheme.secondary)
                                )
                                Text(
                                    text = AiResponseFormatter.toStyledText(block.text),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp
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
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.5.sp,
                                        lineHeight = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.widthIn(min = 20.dp)
                                )
                                Text(
                                    text = AiResponseFormatter.toStyledText(block.text),
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        lineHeight = 24.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                            }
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

        if (sources.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.ai_sources_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.outline
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sources.forEach { src ->
                    Surface(
                        onClick = { onOpenSource(src.url) },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = src.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
