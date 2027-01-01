/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Widget grid jadwal mingguan dan kartu diagnostik TOML selector Portal Akademik supaya gampang ngecek kalau struktur halaman portal tiba-tiba berubah.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.StatusBadge
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.DayOfWeekId
import id.ac.unimal.unimalone.domain.PortalParseStatus
import id.ac.unimal.unimalone.domain.ScheduleEntry
import id.ac.unimal.unimalone.portal.TomlDiagnosticReport

/**
 * Scrollable Monday–Saturday weekly grid view for local class schedules.
 * Tapping any block opens the Edit Schedule dialog.
 */
@Composable
fun WeeklyScheduleGrid(
    schedules: List<ScheduleEntry>,
    language: AppLanguage,
    onEditSchedule: (ScheduleEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    val days = remember {
        listOf(
            DayOfWeekId.MONDAY,
            DayOfWeekId.TUESDAY,
            DayOfWeekId.WEDNESDAY,
            DayOfWeekId.THURSDAY,
            DayOfWeekId.FRIDAY,
            DayOfWeekId.SATURDAY
        )
    }
    val byDay = remember(schedules) {
        days.associateWith { d ->
            schedules.filter { it.dayOfWeek == d }.sortedBy { it.startTime ?: "99:99" }
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberSaveableScrollState())
            .testTag("portal_weekly_grid"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        days.forEach { day ->
            val items = byDay[day].orEmpty()
            val label = stringResource(day.labelRes)
            Column(
                modifier = Modifier
                    .width(136.dp)
                    .clip(UnimalRadii.dense)
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = items.size.toString(),
                        style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                        color = MaterialTheme.colorScheme.outline
                    )
                }
                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
                if (items.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "—",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                } else {
                    items.forEach { entry ->
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clickable(onClickLabel = stringResource(R.string.portal_schedule_edit_cd)) { onEditSchedule(entry) }
                        ) {
                            Column(
                                modifier = Modifier.padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${entry.startTime ?: "—"}–${entry.endTime ?: "—"}",
                                    style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = entry.courseName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!entry.room.isNullOrBlank()) {
                                    Text(
                                        text = "R. ${entry.room}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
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
    }
}

/**
 * Parser Diagnostic & Live Selector Preview panel shown after importing a custom .toml selector profile.
 * Never fabricates HTML selectors or unlocks KRS/KHS/Transkrip unless VERIFIED and checks pass.
 */
@Composable
fun PortalTomlDiagnosticCard(
    diagnostic: TomlDiagnosticReport,
    onPreviewWithHtml: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = LocalSemanticColors.current
    var sampleHtml by rememberSaveable { mutableStateOf("") }
    var showHtmlTester by rememberSaveable { mutableStateOf(false) }

    val (badgeBg, badgeFg) = when (diagnostic.profile.status) {
        PortalParseStatus.VERIFIED -> semantic.successContainer to semantic.onSuccessContainer
        PortalParseStatus.PROFILE_INVALID -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHigh to MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(UnimalRadii.dense)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(14.dp)
            .testTag("portal_toml_diagnostic_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.portal_toml_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            StatusBadge(
                label = diagnostic.profile.status.name,
                containerColor = badgeBg,
                contentColor = badgeFg
            )
        }
        Text(
            text = diagnostic.summaryMessage,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (diagnostic.pageDiagnostics.isNotEmpty()) {
            HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline)
            diagnostic.pageDiagnostics.forEach { p ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${p.pageName} (${p.pageKey})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(if (p.passedCheck) R.string.portal_toml_passed else R.string.portal_toml_locked),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (p.passedCheck) semantic.success else MaterialTheme.colorScheme.outline
                        )
                    }
                    Text(
                        text = p.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (p.detectedRows != null || p.detectedColumns != null) {
                        Text(
                            text = "Rows: ${p.detectedRows ?: 0} · Cols: ${p.detectedColumns ?: 0}/${p.expectedColumns}",
                            style = MaterialTheme.typography.labelSmall.merge(TabularNumericStyle),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { showHtmlTester = !showHtmlTester },
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("portal_toml_preview_toggle")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                    Text(
                        text = stringResource(if (showHtmlTester) R.string.portal_toml_close_test else R.string.portal_toml_open_test),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            if (diagnostic.canSyncScheduleOrGpa) {
                Button(
                    onClick = {
                        onShowMessage("Profile verified (${diagnostic.validPageCount}). Open the official Portal to sync.")
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("portal_toml_sync_button")
                ) {
                    Text(stringResource(R.string.portal_toml_ready_sync))
                }
            }
        }
        if (showHtmlTester) {
            OutlinedTextField(
                value = sampleHtml,
                onValueChange = { sampleHtml = it },
                label = { Text(stringResource(R.string.portal_toml_html_hint)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("portal_toml_html_input")
            )
            Button(
                enabled = sampleHtml.isNotBlank(),
                onClick = { onPreviewWithHtml(sampleHtml) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("portal_toml_run_preview_button")
            ) {
                Text(stringResource(R.string.portal_toml_run_preview))
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
