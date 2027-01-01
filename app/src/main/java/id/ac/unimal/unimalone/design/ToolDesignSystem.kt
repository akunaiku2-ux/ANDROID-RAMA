/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.design

/**
 * Kerangka ToolScaffold, banner data contoh sintetis, kartu rumus, dan accordion langkah hitung — biar semua 20+ alat riset punya rasa visual yang seragam.
 */

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.annotation.StringRes
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.ai.MathDisplayBlock

/**
 * Swiss Academic Precision × Material 3 Expressive category micro-accents.
 * Calm, authoritative, WCAG AA compliant, zero neon.
 */
@Immutable
enum class ToolAccentDomain(
    val shortLabel: String,
    val titleId: String,
    val titleEn: String,
    @StringRes val shortLabelRes: Int,
    @StringRes val titleRes: Int,
    private val lightAccent: Color,
    private val darkAccent: Color
) {
    LITERATURE(
        shortLabel = "Literatur",
        titleId = "Literatur, Jurnal & Penulisan",
        titleEn = "Literature, Journals & Writing",
        shortLabelRes = R.string.domain_literature_short,
        titleRes = R.string.domain_literature_title,
        lightAccent = Color(0xFF2E4775), // Deep Slate Indigo
        darkAccent = Color(0xFF9CB6EC)
    ),
    QUANTITATIVE(
        shortLabel = "Kuantitatif",
        titleId = "Kuantitatif & Statistik",
        titleEn = "Quantitative & Statistics",
        shortLabelRes = R.string.domain_quantitative_short,
        titleRes = R.string.domain_quantitative_title,
        lightAccent = Color(0xFF0D5C54), // Forest Petrol Teal
        darkAccent = Color(0xFF7AD4C9)
    ),
    QUALITATIVE(
        shortLabel = "Kualitatif",
        titleId = "Kualitatif, Wawancara & SLR",
        titleEn = "Qualitative, Interviews & SLR",
        shortLabelRes = R.string.domain_qualitative_short,
        titleRes = R.string.domain_qualitative_title,
        lightAccent = Color(0xFF7C4327), // Warm Terracotta Umber
        darkAccent = Color(0xFFE9B396)
    ),
    MIXED_METHODS(
        shortLabel = "Mixed",
        titleId = "Mixed Methods (Integrasi)",
        titleEn = "Mixed Methods",
        shortLabelRes = R.string.domain_mixed_short,
        titleRes = R.string.domain_mixed_title,
        lightAccent = Color(0xFF5B3B6B), // Muted Plum
        darkAccent = Color(0xFFD2B2E4)
    ),
    OPEN_DATA_MAPS(
        shortLabel = "Data & Peta",
        titleId = "Data Terbuka, Berita & Peta Riset",
        titleEn = "Open Data, News & Maps",
        shortLabelRes = R.string.domain_open_data_short,
        titleRes = R.string.domain_open_data_title,
        lightAccent = Color(0xFF1E507B), // Cobalt Steel
        darkAccent = Color(0xFF8FC1EE)
    ),
    MOBILE_THESIS(
        shortLabel = "Utilitas",
        titleId = "Utilitas Skripsi & Perkuliahan",
        titleEn = "Thesis & Campus Utilities",
        shortLabelRes = R.string.domain_thesis_short,
        titleRes = R.string.domain_thesis_title,
        lightAccent = Color(0xFF5D561F), // Bronze Olive
        darkAccent = Color(0xFFCFC67D)
    );

    @Composable
    fun accentColor(): Color {
        val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f || isSystemInDarkTheme()
        return if (isDark) darkAccent else lightAccent
    }

    @Composable
    fun containerColor(): Color = accentColor().copy(alpha = 0.13f)
}

enum class ToolBadgeKind(val label: String) {
    VERIFIED("Verified"),
    OFFLINE("Offline"),
    API("API"),
    BYOK("BYOK")
}

/**
 * Uniform 4-zone academic ToolScaffold shared by every tool inside Tab "Alat".
 * Zone 1: Compact editorial header (Back, Title, Status Badge, Tanya AI, Info/Guide, Pin)
 * Zone 2-4: Supplied content area with clean hairline divider.
 */
@Composable
fun ToolScaffold(
    title: String,
    subtitle: String,
    domain: ToolAccentDomain,
    badge: ToolBadgeKind = ToolBadgeKind.VERIFIED,
    guideText: String,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onAskAi: () -> Unit,
    modifier: Modifier = Modifier,
    isSampleActive: Boolean = false,
    sampleActionLabel: String? = null,
    onLoadSample: (() -> Unit)? = null,
    onClearSample: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val semantic = LocalSemanticColors.current
    val accent = domain.accentColor()
    var showGuide by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        // Zone 1 — Header Ringkas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ExpressiveBackButton(
                contentDescription = stringResource(R.string.tool_back_to_list),
                onClick = onBack,
                modifier = Modifier.testTag("tool_back_button")
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = (-0.02).sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .semantics { heading() }
                    )
                    VerifiedBadge(label = badge.label, accent = accent)
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            AiToolChip(
                accent = accent,
                onClick = onAskAi,
                modifier = Modifier.testTag("tool_ask_ai_chip")
            )
            IconButton(
                onClick = { showGuide = true },
                modifier = Modifier.size(48.dp).testTag("tool_info_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.tool_info_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(48.dp).testTag("tool_pin_button")
            ) {
                Icon(
                    imageVector = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.tool_pin_remove else R.string.tool_pin_add),
                    tint = if (isFavorite) accent else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (onLoadSample != null || onClearSample != null) {
                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.size(48.dp).testTag("tool_more_menu_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.tool_more_menu),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        if (onLoadSample != null) {
                            DropdownMenuItem(
                                text = { Text(sampleActionLabel ?: stringResource(R.string.sample_try_button)) },
                                leadingIcon = { Icon(Icons.Outlined.Science, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    onLoadSample()
                                },
                                modifier = Modifier.testTag("tool_menu_try_sample")
                            )
                        }
                        if (isSampleActive && onClearSample != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.sample_clear_button)) },
                                onClick = {
                                    showMoreMenu = false
                                    onClearSample()
                                },
                                modifier = Modifier.testTag("tool_menu_clear_sample")
                            )
                        }
                    }
                }
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = semantic.hairline,
            modifier = Modifier.padding(bottom = if (isSampleActive) 8.dp else 12.dp)
        )

        if (isSampleActive && onClearSample != null) {
            SampleDataBanner(
                onClear = onClearSample,
                modifier = Modifier.padding(bottom = 10.dp)
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth().imePadding()) {
            content()
        }
    }

    if (showGuide) {
        AlertDialog(
            onDismissRequest = { showGuide = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(24.dp),
            title = {
                Text(title, style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberSaveableScrollState())) {
                    Text(
                        text = guideText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuide = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_close))
                }
            }
        )
    }
}

@Composable
fun AiToolChip(
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null
) {
    ClampedChromeDensity {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier.heightIn(min = 48.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Forum,
                    contentDescription = stringResource(R.string.tool_ask_ai),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label ?: stringResource(R.string.tool_ai_label),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun VerifiedBadge(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    ClampedChromeDensity {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(6.dp),
            modifier = modifier
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun ToolInputCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            content()
        }
    }
}

@Composable
fun MetricHeroCard(
    label: String,
    value: String,
    caption: String,
    accent: Color,
    assumptionOk: Boolean? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (assumptionOk != null) {
                    Icon(
                        imageVector = if (assumptionOk) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                        contentDescription = stringResource(if (assumptionOk) R.string.tool_assumption_ok else R.string.tool_assumption_warn),
                        tint = if (assumptionOk) semantic.success else semantic.warning,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.displaySmall.merge(TabularNumericStyle).copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).sp
                ),
                color = accent
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun FormulaRenderCard(
    title: String,
    latex: String,
    explanation: String,
    reference: String? = null,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
            )
            MathDisplayBlock(
                latex = latex,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = explanation,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!reference.isNullOrBlank()) {
                Text(
                    text = stringResource(R.string.tool_reference_prefix, reference),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun AssumptionStrip(
    message: String,
    isWarning: Boolean,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = if (isWarning) semantic.warningContainer else semantic.successContainer,
        contentColor = if (isWarning) semantic.onWarningContainer else semantic.onSuccessContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (isWarning) Icons.Outlined.WarningAmber else Icons.Outlined.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Text(message, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun WorkingsAccordion(
    title: String? = null,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val semantic = LocalSemanticColors.current
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val resolvedTitle = title ?: stringResource(R.string.tool_workings_title)
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            val accordionStateDescription = stringResource(if (expanded) R.string.tool_collapse else R.string.tool_expand)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .semantics {
                        stateDescription = accordionStateDescription
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(resolvedTitle, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = stringResource(if (expanded) R.string.tool_collapse else R.string.tool_expand)
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun SampleDataBanner(
    onClear: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = semantic.warning,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, semantic.hairline),
        modifier = modifier.fillMaxWidth().testTag("sample_data_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Science,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = stringResource(R.string.sample_banner_text),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onClear,
                modifier = Modifier.heightIn(min = 48.dp).testTag("sample_banner_clear_button")
            ) {
                Text(
                    text = stringResource(R.string.sample_clear_button),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}

@Composable
fun EmptyToolState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    sampleActionLabel: String? = null,
    onLoadSample: (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (onLoadSample != null) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onLoadSample,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("empty_try_sample_button")
                ) {
                    Icon(Icons.Outlined.Science, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(sampleActionLabel ?: stringResource(R.string.sample_try_button))
                }
            }
        }
    }
}

@Composable
fun ErrorRetryState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(message, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_retry))
            }
        }
    }
}

/**
 * Grouped Expressive List item corner radius helper: 20/20/6/6 -> 6 -> 6/6/20/20.
 */
fun groupedCardShape(index: Int, total: Int): RoundedCornerShape {
    return when {
        total <= 1 -> RoundedCornerShape(20.dp)
        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == total - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }
}

@Composable
fun SwissSpacer(dp: Int) {
    Spacer(Modifier.height(dp.dp))
}

@Composable
fun SwissHSpacer(dp: Int) {
    Spacer(Modifier.width(dp.dp))
}

@Composable
fun SwissSectionLabel(text: String, accent: Color, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.SemiBold
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 2.dp)
            .semantics { heading() }
    )
}
