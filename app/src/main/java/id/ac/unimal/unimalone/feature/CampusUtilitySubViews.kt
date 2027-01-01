/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * Gabungan sub-view utilitas kampus sehari-hari: kalkulator IPK, simulasi target nilai, direktori tautan kampus, sampai manajemen cache lokal.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaResult
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import java.util.Locale
import id.ac.unimal.unimalone.design.bringFieldIntoViewOnFocus
import id.ac.unimal.unimalone.design.autoFocusFieldOnShow

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GpaCalculatorSubView(
    isEnglish: Boolean,
    gpaResult: GpaResult,
    animatedGpaFraction: Float,
    activeCourses: List<GpaCourseItem>,
    retakePolicy: RetakePolicy,
    savedScenarios: List<GpaScenario>,
    onSetRetakePolicy: (RetakePolicy) -> Unit,
    onOpenAddCourse: () -> Unit,
    onOpenSaveScenario: () -> Unit,
    onOpenResetConfirm: () -> Unit,
    onRemoveCourse: (String) -> Unit,
    onLoadScenario: (GpaScenario) -> Unit,
    onDeleteScenario: (Long) -> Unit,
    onUndoRemoveCourse: (GpaCourseItem) -> Unit = {},
    onShowUndoMessage: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
) {
    val semantic = LocalSemanticColors.current
    var pendingRemoveCourse by remember { mutableStateOf<GpaCourseItem?>(null) }
    val courseDeletedMsgFormat = stringResource(R.string.gpa_course_deleted_msg)
    val undoActionLabel = stringResource(R.string.action_undo)
    var pendingDeleteScenario by remember { mutableStateOf<GpaScenario?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "gpa_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.gpa_simulated_local),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.2f", gpaResult.gpa),
                        style = MaterialTheme.typography.displaySmall.merge(TabularNumericStyle).copy(
                            fontSize = 44.sp,
                            lineHeight = 46.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "/ 4.00",
                        style = MaterialTheme.typography.titleMedium.merge(TabularNumericStyle),
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedGpaFraction },
                    modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round
                )
                Text(
                    text = stringResource(R.string.gpa_result_summary, gpaResult.totalCredits, String.format(Locale.US, "%.2f", gpaResult.totalQualityPoints)),
                    style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (gpaResult.semesterBreakdown.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        gpaResult.semesterBreakdown.forEach { (sem, ips) ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.gpa_semester_value, sem, String.format(Locale.US, "%.2f", ips)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "retake_and_actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.gpa_retake_policy),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(end = 4.dp)
                    )
                    MinimalFilterPill(
                        label = stringResource(R.string.gpa_retake_highest),
                        selected = retakePolicy == RetakePolicy.HIGHEST,
                        onClick = { onSetRetakePolicy(RetakePolicy.HIGHEST) }
                    )
                    MinimalFilterPill(
                        label = stringResource(R.string.gpa_retake_latest),
                        selected = retakePolicy == RetakePolicy.LATEST,
                        onClick = { onSetRetakePolicy(RetakePolicy.LATEST) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onOpenAddCourse,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("gpa_add_course_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(stringResource(R.string.gpa_add_course), maxLines = 1)
                    }
                    Surface(
                        onClick = onOpenSaveScenario,
                        enabled = activeCourses.isNotEmpty(),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(48.dp).testTag("gpa_save_scenario_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Save,
                                contentDescription = stringResource(R.string.gpa_save_scenario_cd),
                                tint = if (activeCourses.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenResetConfirm,
                        enabled = activeCourses.isNotEmpty(),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("gpa_reset_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                            Text(
                                text = stringResource(R.string.action_reset),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (activeCourses.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
        }

        if (activeCourses.isNotEmpty()) {
            item(key = "course_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = stringResource(R.string.gpa_course_list_title, activeCourses.size))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        activeCourses.forEachIndexed { idx, course ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(course.courseName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = buildList {
                                            add(course.semester)
                                            add(stringResource(R.string.gpa_credits_short, course.credits))
                                            course.courseCode.takeIf { it.isNotBlank() }?.let { add(it) }
                                        }.joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = RoundedCornerShape(7.dp)) {
                                    Text(
                                        text = course.letterGrade,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                                IconButton(onClick = { pendingRemoveCourse = course }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.gpa_delete_course_cd), tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(19.dp))
                                }
                                pendingRemoveCourse?.let { pending ->
                                    ConfirmationDialog(
                                        title = stringResource(R.string.confirm_delete_title),
                                        body = stringResource(R.string.confirm_delete_named_body, pending.courseName),
                                        confirmLabel = stringResource(R.string.action_delete),
                                        dismissLabel = stringResource(R.string.action_cancel),
                                        onConfirm = {
                                            pendingRemoveCourse = null
                                            onRemoveCourse(pending.id)
                                            onShowUndoMessage(
                                                courseDeletedMsgFormat.format(pending.courseName),
                                                undoActionLabel,
                                                { onUndoRemoveCourse(pending) }
                                            )
                                        },
                                        onDismiss = { pendingRemoveCourse = null },
                                        isDestructive = true
                                    )
                                }
                            }
                            if (idx < activeCourses.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline, modifier = Modifier.padding(start = 14.dp))
                            }
                        }
                    }
                }
            }
        }

        if (savedScenarios.isNotEmpty()) {
            item(key = "scenarios_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(title = stringResource(R.string.gpa_saved_scenarios_title, savedScenarios.size))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        savedScenarios.forEachIndexed { idx, scenario ->
                            val scGpa = AcademicEngine.calculateGpa(scenario.courses, scenario.retakePolicy)
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onLoadScenario(scenario) }.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(scenario.name, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = stringResource(R.string.gpa_scenario_summary, String.format(Locale.US, "%.2f", scGpa.gpa), scGpa.totalCredits),
                                        style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { pendingDeleteScenario = scenario }, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.gpa_delete_scenario_cd), tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(19.dp))
                                }
                                pendingDeleteScenario?.let { pending ->
                                    ConfirmationDialog(
                                        title = stringResource(R.string.confirm_delete_title),
                                        body = stringResource(R.string.confirm_delete_named_body, pending.name),
                                        confirmLabel = stringResource(R.string.action_delete),
                                        dismissLabel = stringResource(R.string.action_cancel),
                                        onConfirm = { pendingDeleteScenario = null; onDeleteScenario(pending.id) },
                                        onDismiss = { pendingDeleteScenario = null },
                                        isDestructive = true
                                    )
                                }
                            }
                            if (idx < savedScenarios.lastIndex) {
                                HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline, modifier = Modifier.padding(start = 14.dp))
                            }
                        }
                    }
                }
            }
        }

        item(key = "gpa_footnote") {
            Text(
                text = stringResource(R.string.gpa_disclaimer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
internal fun TargetGpaSubView(
    gpaResult: GpaResult,
    targetEstimate: TargetGpaEstimate?,
    fieldColors: TextFieldColors,
    onCalculateTarget: (currentGpa: Double, completedSks: Int, remainingSks: Int, targetGpa: Double) -> Unit
) {
    val semantic = LocalSemanticColors.current
    var currentText by rememberSaveable { mutableStateOf(if (gpaResult.totalCredits > 0) String.format(Locale.US, "%.2f", gpaResult.gpa) else "3.20") }
    var doneSksText by rememberSaveable { mutableStateOf(if (gpaResult.totalCredits > 0) gpaResult.totalCredits.toString() else "80") }
    var remSksText by rememberSaveable { mutableStateOf("24") }
    var targetText by rememberSaveable { mutableStateOf("3.50") }

    val parsedCurrent = currentText.replace(',', '.').toDoubleOrNull()
    val parsedDone = doneSksText.trim().toIntOrNull()
    val parsedRem = remSksText.trim().toIntOrNull()
    val parsedTarget = targetText.replace(',', '.').toDoubleOrNull()
    val currentInvalid = parsedCurrent == null || parsedCurrent !in 0.0..4.0
    val doneInvalid = parsedDone == null || parsedDone < 0
    val remInvalid = parsedRem == null || parsedRem <= 0
    val targetInvalid = parsedTarget == null || parsedTarget !in 0.0..4.0
    val targetInputValid = !currentInvalid && !doneInvalid && !remInvalid && !targetInvalid

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "target_estimator") {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(stringResource(R.string.tools_tab_target), style = MaterialTheme.typography.titleMedium)
                val currentFocusRequester = remember { FocusRequester() }
                val doneSksFocusRequester = remember { FocusRequester() }
                val remSksFocusRequester = remember { FocusRequester() }
                val targetFocusRequester = remember { FocusRequester() }
                val gpaLocalFocusManager = LocalFocusManager.current
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = currentText, onValueChange = { currentText = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { doneSksFocusRequester.requestFocus() }), isError = currentInvalid, supportingText = { when { parsedCurrent == null -> Text(stringResource(R.string.field_must_be_number)); currentInvalid -> Text(stringResource(R.string.field_must_be_between, 0, 4)) } }, shape = RoundedCornerShape(10.dp), colors = fieldColors, label = { Text(stringResource(R.string.gpa_current_gpa)) }, singleLine = true, modifier = Modifier.weight(1f).autoFocusFieldOnShow(currentFocusRequester))
                    TextField(value = doneSksText, onValueChange = { doneSksText = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { remSksFocusRequester.requestFocus() }), isError = doneInvalid, supportingText = { if (parsedDone == null) Text(stringResource(R.string.field_must_be_integer)) }, shape = RoundedCornerShape(10.dp), colors = fieldColors, label = { Text(stringResource(R.string.gpa_completed_sks)) }, singleLine = true, modifier = Modifier.focusRequester(doneSksFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(value = remSksText, onValueChange = { remSksText = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next), keyboardActions = KeyboardActions(onNext = { targetFocusRequester.requestFocus() }), isError = remInvalid, supportingText = { if (parsedRem == null) Text(stringResource(R.string.field_must_be_integer)) }, shape = RoundedCornerShape(10.dp), colors = fieldColors, label = { Text(stringResource(R.string.gpa_remaining_sks)) }, singleLine = true, modifier = Modifier.focusRequester(remSksFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                    TextField(value = targetText, onValueChange = { targetText = it }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { gpaLocalFocusManager.clearFocus() }), isError = targetInvalid, supportingText = { when { parsedTarget == null -> Text(stringResource(R.string.field_must_be_number)); targetInvalid -> Text(stringResource(R.string.field_must_be_between, 0, 4)) } }, shape = RoundedCornerShape(10.dp), colors = fieldColors, label = { Text(stringResource(R.string.gpa_target_label)) }, singleLine = true, modifier = Modifier.focusRequester(targetFocusRequester).weight(1f).bringFieldIntoViewOnFocus())
                }
                if (!targetInputValid) {
                    Text(stringResource(R.string.gpa_target_invalid_summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Button(
                    enabled = targetInputValid,
                    shape = RoundedCornerShape(12.dp),
                    onClick = { onCalculateTarget(parsedCurrent ?: 0.0, parsedDone ?: 0, parsedRem ?: 0, parsedTarget ?: 0.0) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("calculate_target_gpa_button")
                ) {
                    Text(stringResource(R.string.gpa_calculate_target))
                }
                if (targetEstimate != null) {
                    Surface(
                        color = if (targetEstimate.isAchievable) semantic.successContainer else semantic.warningContainer,
                        contentColor = if (targetEstimate.isAchievable) semantic.onSuccessContainer else semantic.onWarningContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = if (targetEstimate.isAchievable) stringResource(R.string.gpa_target_min_average, String.format(Locale.US, "%.2f", targetEstimate.requiredAverage)) else stringResource(R.string.gpa_target_out_of_scale),
                                style = MaterialTheme.typography.titleSmall.merge(TabularNumericStyle)
                            )
                            Text(targetEstimate.explanation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CampusDirectorySubView(
    isEnglish: Boolean,
    campusDirectory: List<CampusLink>,
    onOpenLink: (CampusLink) -> Unit
) {
    val semantic = LocalSemanticColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "directory_list") {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                campusDirectory.forEachIndexed { idx, link ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenLink(link) }.padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(link.title, style = MaterialTheme.typography.titleSmall)
                            Text(if (isEnglish) link.subtitleEn else link.subtitleId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(link.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                    }
                    if (idx < campusDirectory.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline, modifier = Modifier.padding(start = 14.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CacheManagementSubView(
    settings: AppSettings,
    totalDownloadBytes: Long,
    downloadedFileCount: Int,
    bookmarkCount: Int,
    onRequestClearDownloads: () -> Unit,
    onClearDiagnostics: () -> Unit
) {
    val semantic = LocalSemanticColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cache_summary") {
            Column(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(stringResource(R.string.cache_summary_title), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.cache_downloaded_files, downloadedFileCount, String.format(Locale.US, "%.2f", totalDownloadBytes / (1024.0 * 1024.0))), style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle))
                Text(stringResource(R.string.cache_lru_limit, settings.cacheLimitMb), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(R.string.cache_protected_bookmarks_count, bookmarkCount), style = MaterialTheme.typography.bodySmall, color = semantic.success)
                Text(stringResource(R.string.cache_bookmark_protected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onRequestClearDownloads,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("clear_downloads_button")
                ) {
                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.cache_clear_downloads))
                }
                Surface(
                    onClick = onClearDiagnostics,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                        Text(stringResource(R.string.cache_clear_diagnostics), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
    }
}
