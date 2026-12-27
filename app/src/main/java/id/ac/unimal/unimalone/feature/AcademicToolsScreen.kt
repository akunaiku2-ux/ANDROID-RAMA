package id.ac.unimal.unimalone.feature

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import id.ac.unimal.unimalone.academic.AcademicEngine
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.design.SectionHeader
import id.ac.unimal.unimalone.design.TabularNumericStyle
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.domain.AppLanguage
import id.ac.unimal.unimalone.domain.AppSettings
import id.ac.unimal.unimalone.domain.CampusLink
import id.ac.unimal.unimalone.domain.GpaCourseItem
import id.ac.unimal.unimalone.domain.GpaScenario
import id.ac.unimal.unimalone.domain.RetakePolicy
import id.ac.unimal.unimalone.domain.TargetGpaEstimate
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicToolsScreen(
    settings: AppSettings,
    activeCourses: List<GpaCourseItem>,
    retakePolicy: RetakePolicy,
    savedScenarios: List<GpaScenario>,
    targetEstimate: TargetGpaEstimate?,
    campusDirectory: List<CampusLink>,
    totalDownloadBytes: Long,
    downloadedFileCount: Int,
    bookmarkCount: Int,
    onAddCourse: (name: String, credits: Int, grade: String, semester: String, code: String) -> Unit,
    onRemoveCourse: (String) -> Unit,
    onSetRetakePolicy: (RetakePolicy) -> Unit,
    onResetGpa: () -> Unit,
    onSaveScenario: (String) -> Unit,
    onLoadScenario: (GpaScenario) -> Unit,
    onDeleteScenario: (Long) -> Unit,
    onCalculateTarget: (currentGpa: Double, completedSks: Int, remainingSks: Int, targetGpa: Double) -> Unit,
    onClearDownloads: () -> Unit,
    onClearDiagnostics: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddCourseDialog by remember { mutableStateOf(false) }
    var showSaveScenarioDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showClearCacheConfirm by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != 0) {
        selectedTab = 0
    }

    val gpaResult = remember(activeCourses, retakePolicy) {
        AcademicEngine.calculateGpa(activeCourses, retakePolicy)
    }
    val animatedGpaFraction by animateFloatAsState(
        targetValue = (gpaResult.gpa / 4.0).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = UnimalMotion.SpatialDefaultDamping,
            stiffness = 280f
        ),
        label = "gpa_bar"
    )
    val tabs = listOf(
        if (settings.language == AppLanguage.ENGLISH) "GPA" else "IPK",
        if (settings.language == AppLanguage.ENGLISH) "Target" else "Target",
        if (settings.language == AppLanguage.ENGLISH) "Journals" else "Jurnal",
        if (settings.language == AppLanguage.ENGLISH) "Open Data" else "Data",
        if (settings.language == AppLanguage.ENGLISH) "Citations" else "Sitasi",
        if (settings.language == AppLanguage.ENGLISH) "Focus" else "Fokus",
        if (settings.language == AppLanguage.ENGLISH) "Stats" else "Statistik",
        stringResource(R.string.tools_tab_directory),
        stringResource(R.string.tools_tab_cache)
    )
    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.tools_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 20.dp, bottom = 14.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tools_tab_row")
            ) {
                itemsIndexed(tabs) { idx, label ->
                    MinimalFilterPill(
                        label = label,
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(tween(UnimalMotion.EnterDurationMs)) togetherWith
                        fadeOut(tween(UnimalMotion.ExitDurationMs))
                },
                label = "tools_tab_transition",
                modifier = Modifier.weight(1f)
            ) { tab ->
                when (tab) {
                    2 -> JournalSearchToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)
                    3 -> OpenDataSearchToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)
                    4 -> CitationGeneratorToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)
                    5 -> PomodoroTimerToolView()
                    6 -> DescriptiveStatsToolView(fieldColors = fieldColors, onShowMessage = onShowMessage)
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (tab) {
                            0 -> {
                            // Honest big tabular GPA figure + thin linear bar (no cheesy radial circle)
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
                                        text = if (settings.language == AppLanguage.ENGLISH) "Simulated GPA (local only)" else "IPK simulasi (lokal)",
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
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(4.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.secondary,
                                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                        strokeCap = StrokeCap.Round
                                    )
                                    Text(
                                        text = "${gpaResult.totalCredits} SKS · ${String.format(Locale.US, "%.2f", gpaResult.totalQualityPoints)} mutu",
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
                                                        text = "$sem: ${String.format(Locale.US, "%.2f", ips)}",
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
                                            onClick = { showAddCourseDialog = true },
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("gpa_add_course_button")
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(5.dp))
                                            Text(stringResource(R.string.gpa_add_course), maxLines = 1)
                                        }
                                        Surface(
                                            onClick = { if (activeCourses.isNotEmpty()) showSaveScenarioDialog = true },
                                            enabled = activeCourses.isNotEmpty(),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("gpa_save_scenario_button")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Save,
                                                    contentDescription = "Simpan skenario",
                                                    tint = if (activeCourses.isNotEmpty()) MaterialTheme.colorScheme.onSurface
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            onClick = { if (activeCourses.isNotEmpty()) showResetConfirm = true },
                                            enabled = activeCourses.isNotEmpty(),
                                            color = MaterialTheme.colorScheme.surfaceContainer,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("gpa_reset_button")
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier.padding(horizontal = 14.dp)
                                            ) {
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
                                        SectionHeader(title = "Daftar mata kuliah (${activeCourses.size})")
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        ) {
                                            activeCourses.forEachIndexed { idx, course ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                                    ) {
                                                        Text(
                                                            text = course.courseName,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = buildList {
                                                                add(course.semester)
                                                                add("${course.credits} SKS")
                                                                course.courseCode.takeIf { it.isNotBlank() }?.let { add(it) }
                                                            }.joinToString(" · "),
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        shape = RoundedCornerShape(7.dp)
                                                    ) {
                                                        Text(
                                                            text = course.letterGrade,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onRemoveCourse(course.id) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Hapus mata kuliah",
                                                            tint = MaterialTheme.colorScheme.outline,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                if (idx < activeCourses.lastIndex) {
                                                    HorizontalDivider(
                                                        thickness = 0.5.dp,
                                                        color = semantic.hairline,
                                                        modifier = Modifier.padding(start = 14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (savedScenarios.isNotEmpty()) {
                                item(key = "scenarios_group") {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        SectionHeader(title = "Skenario tersimpan (${savedScenarios.size})")
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        ) {
                                            savedScenarios.forEachIndexed { idx, scenario ->
                                                val scGpa = AcademicEngine.calculateGpa(scenario.courses, scenario.retakePolicy)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable { onLoadScenario(scenario) }
                                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(scenario.name, style = MaterialTheme.typography.titleSmall)
                                                        Text(
                                                            text = "IPK ${String.format(Locale.US, "%.2f", scGpa.gpa)} · ${scGpa.totalCredits} SKS",
                                                            style = MaterialTheme.typography.bodySmall.merge(TabularNumericStyle),
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onDeleteScenario(scenario.id) },
                                                        modifier = Modifier.size(48.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.DeleteOutline,
                                                            contentDescription = "Hapus skenario",
                                                            tint = MaterialTheme.colorScheme.outline,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                }
                                                if (idx < savedScenarios.lastIndex) {
                                                    HorizontalDivider(
                                                        thickness = 0.5.dp,
                                                        color = semantic.hairline,
                                                        modifier = Modifier.padding(start = 14.dp)
                                                    )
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

                        1 -> {
                            item(key = "target_estimator") {
                                var currentText by remember {
                                    mutableStateOf(if (gpaResult.totalCredits > 0) String.format(Locale.US, "%.2f", gpaResult.gpa) else "3.20")
                                }
                                var doneSksText by remember {
                                    mutableStateOf(if (gpaResult.totalCredits > 0) gpaResult.totalCredits.toString() else "80")
                                }
                                var remSksText by remember { mutableStateOf("24") }
                                var targetText by remember { mutableStateOf("3.50") }

                                val parsedCurrent = currentText.replace(',', '.').toDoubleOrNull()
                                val parsedDone = doneSksText.trim().toIntOrNull()
                                val parsedRem = remSksText.trim().toIntOrNull()
                                val parsedTarget = targetText.replace(',', '.').toDoubleOrNull()
                                val currentInvalid = parsedCurrent == null || parsedCurrent !in 0.0..4.0
                                val doneInvalid = parsedDone == null || parsedDone < 0
                                val remInvalid = parsedRem == null || parsedRem <= 0
                                val targetInvalid = parsedTarget == null || parsedTarget !in 0.0..4.0
                                val targetInputValid = !currentInvalid && !doneInvalid && !remInvalid && !targetInvalid

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.tools_tab_target),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        TextField(
                                            value = currentText,
                                            onValueChange = { currentText = it },
                                            isError = currentInvalid,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = fieldColors,
                                            label = { Text(stringResource(R.string.gpa_current_gpa)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextField(
                                            value = doneSksText,
                                            onValueChange = { doneSksText = it },
                                            isError = doneInvalid,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = fieldColors,
                                            label = { Text(stringResource(R.string.gpa_completed_sks)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        TextField(
                                            value = remSksText,
                                            onValueChange = { remSksText = it },
                                            isError = remInvalid,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = fieldColors,
                                            label = { Text(stringResource(R.string.gpa_remaining_sks)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextField(
                                            value = targetText,
                                            onValueChange = { targetText = it },
                                            isError = targetInvalid,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = fieldColors,
                                            label = { Text(stringResource(R.string.gpa_target_label)) },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (!targetInputValid) {
                                        Text(
                                            text = "Isi nilai valid: IPK/Target 0.00–4.00, SKS selesai ≥ 0, dan SKS tersisa > 0.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Button(
                                        enabled = targetInputValid,
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = {
                                            onCalculateTarget(
                                                parsedCurrent ?: 0.0,
                                                parsedDone ?: 0,
                                                parsedRem ?: 0,
                                                parsedTarget ?: 0.0
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("calculate_target_gpa_button")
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
                                            Column(
                                                modifier = Modifier.padding(14.dp),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Text(
                                                    text = if (targetEstimate.isAchievable) "Rata-rata minimum: ${String.format(Locale.US, "%.2f", targetEstimate.requiredAverage)}"
                                                    else "Di luar batas skala 4.00",
                                                    style = MaterialTheme.typography.titleSmall.merge(TabularNumericStyle)
                                                )
                                                Text(targetEstimate.explanation, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        7 -> {
                            item(key = "directory_list") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    campusDirectory.forEachIndexed { idx, link ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { ExternalIntentHelper.openCampusUrl(context, link.url, settings.allowPortalHttp) }
                                                .padding(horizontal = 14.dp, vertical = 13.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                Text(link.title, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    text = if (settings.language == AppLanguage.ENGLISH) link.subtitleEn else link.subtitleId,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = link.url,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (idx < campusDirectory.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = semantic.hairline,
                                                modifier = Modifier.padding(start = 14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        8 -> {
                            item(key = "cache_summary") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.cache_summary_title),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Lampiran terunduh: $downloadedFileCount file (${String.format(Locale.US, "%.2f", totalDownloadBytes / (1024.0 * 1024.0))} MiB)",
                                        style = MaterialTheme.typography.bodyMedium.merge(TabularNumericStyle)
                                    )
                                    Text(
                                        text = "Batas cache LRU: ${settings.cacheLimitMb} MiB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "Bookmark terlindungi: $bookmarkCount karya",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = semantic.success
                                    )
                                    Text(
                                        text = stringResource(R.string.cache_bookmark_protected),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Button(
                                        onClick = { showClearCacheConfirm = true },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("clear_downloads_button")
                                    ) {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.cache_clear_downloads))
                                    }
                                    Surface(
                                        onClick = onClearDiagnostics,
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                            Text(
                                                text = stringResource(R.string.cache_clear_diagnostics),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurface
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
        }
    }

    if (showAddCourseDialog) {
        var name by remember { mutableStateOf("") }
        var code by remember { mutableStateOf("") }
        var sksText by remember { mutableStateOf("3") }
        var semester by remember { mutableStateOf("Semester 1") }
        var selectedGrade by remember { mutableStateOf("A") }
        val parsedSks = sksText.trim().toIntOrNull()
        val nameInvalid = name.isBlank()
        val sksInvalid = parsedSks == null || parsedSks !in 1..24
        val canSaveCourse = !nameInvalid && !sksInvalid

        AlertDialog(
            onDismissRequest = { showAddCourseDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(20.dp),
            title = { Text(stringResource(R.string.gpa_add_course), style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.gpa_course_name)) },
                        isError = nameInvalid,
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextField(
                            value = sksText,
                            onValueChange = { sksText = it },
                            label = { Text(stringResource(R.string.gpa_sks)) },
                            isError = sksInvalid,
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1f)
                        )
                        TextField(
                            value = semester,
                            onValueChange = { semester = it },
                            label = { Text("Semester") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            colors = fieldColors,
                            modifier = Modifier.weight(1.4f)
                        )
                    }
                    TextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Kode MK (opsional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AcademicEngine.defaultGradeScale.keys.forEach { g ->
                            MinimalFilterPill(
                                label = g,
                                selected = selectedGrade == g,
                                onClick = { selectedGrade = g }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = canSaveCourse,
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        onAddCourse(name.trim(), parsedSks ?: 3, selectedGrade, semester.trim().ifBlank { "Semester 1" }, code.trim())
                        showAddCourseDialog = false
                    },
                    modifier = Modifier.testTag("gpa_save_course_button")
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddCourseDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showSaveScenarioDialog) {
        var scenarioName by remember { mutableStateOf("Simulasi Semester") }
        AlertDialog(
            onDismissRequest = { showSaveScenarioDialog = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Simpan skenario IPK", style = MaterialTheme.typography.titleLarge) },
            text = {
                TextField(
                    value = scenarioName,
                    onValueChange = { scenarioName = it },
                    label = { Text("Nama skenario") },
                    isError = scenarioName.isBlank(),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = scenarioName.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        onSaveScenario(scenarioName.trim())
                        showSaveScenarioDialog = false
                    },
                    modifier = Modifier.testTag("gpa_confirm_save_scenario_button")
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showSaveScenarioDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showResetConfirm) {
        ConfirmationDialog(
            title = "Reset kalkulator?",
            body = "Daftar mata kuliah pada simulasi aktif akan dikosongkan. Skenario yang sudah disimpan tidak terhapus.",
            confirmLabel = stringResource(R.string.action_reset),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                showResetConfirm = false
                onResetGpa()
            },
            onDismiss = { showResetConfirm = false },
            isDestructive = true
        )
    }

    if (showClearCacheConfirm) {
        ConfirmationDialog(
            title = "Bersihkan unduhan?",
            body = "Seluruh $downloadedFileCount lampiran lokal (${String.format(Locale.US, "%.2f", totalDownloadBytes / (1024.0 * 1024.0))} MiB) akan dihapus. Bookmark ($bookmarkCount karya) dan skenario IPK tetap aman.",
            confirmLabel = stringResource(R.string.action_clear),
            dismissLabel = stringResource(R.string.action_cancel),
            onConfirm = {
                showClearCacheConfirm = false
                onClearDownloads()
            },
            onDismiss = { showClearCacheConfirm = false },
            isDestructive = true
        )
    }
}
