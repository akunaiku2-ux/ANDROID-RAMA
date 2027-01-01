/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Layar sambutan perdana buat ngenalin fitur utama Unimal One sebelum user masuk ke beranda — ringkas aja biar gak bikin bosen geser-geser.
 */

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import id.ac.unimal.unimalone.design.UnimalBrandMark
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.UnimalMotion
import id.ac.unimal.unimalone.domain.SyncMode

@Composable
fun OnboardingScreen(
    onComplete: (initialSyncMode: SyncMode?, publishedOnly: Boolean) -> Unit
) {
    val semantic = LocalSemanticColors.current
    var step by rememberSaveable { mutableIntStateOf(0) }
    var selectedSync by remember { mutableStateOf<SyncMode?>(SyncMode.QUICK_90_DAYS) }
    var publishedOnly by rememberSaveable { mutableStateOf(true) }

    BackHandler(enabled = step > 0) {
        step--
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val reducedMotion = LocalReducedMotion.current
                    repeat(3) { idx ->
                        val active = idx == step
                        val barWidth by animateDpAsState(
                            targetValue = if (active) 28.dp else 12.dp,
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = UnimalMotion.SpatialFastDamping,
                                stiffness = UnimalMotion.SpatialFastStiffness
                            ),
                            label = "step_width_$idx"
                        )
                        val barColor by animateColorAsState(
                            targetValue = if (active) MaterialTheme.colorScheme.primary
                            else semantic.hairline,
                            animationSpec = if (reducedMotion) snap() else tween(180),
                            label = "step_color_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .size(width = barWidth, height = 2.dp)
                                .background(barColor)
                        )
                    }
                }
                TextButton(
                    onClick = { onComplete(null, publishedOnly) },
                    modifier = Modifier.testTag("onboarding_skip_button").heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberSaveableScrollState()),
                verticalArrangement = Arrangement.Center
            ) {
                val reducedMotion = LocalReducedMotion.current
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        if (reducedMotion) {
                            ContentTransform(EnterTransition.None, ExitTransition.None)
                        } else {
                            fadeIn(tween(UnimalMotion.EnterDurationMs)) togetherWith
                                fadeOut(tween(UnimalMotion.ExitDurationMs))
                        }
                    },
                    label = "onboarding_step"
                ) { currentStep ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "${currentStep + 1} dari 3",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        when (currentStep) {
                            0 -> {
                                UnimalBrandMark(
                                    size = UnimalIconSize.Hero,
                                    showTile = true,
                                    contentDescription = stringResource(R.string.app_name)
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_step1_title),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_step1_body),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = stringResource(R.string.disclaimer_text),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }

                            1 -> {
                                Text(
                                    text = stringResource(R.string.onboarding_step2_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_step2_body),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(UnimalRadii.dense)
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Privasi lokal",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Data akademik, jadwal, dan akun tersimpan terenkripsi di perangkat Anda tanpa iklan atau pelacakan.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            else -> {
                                Text(
                                    text = stringResource(R.string.onboarding_step3_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = stringResource(R.string.onboarding_step3_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                val options = listOf(
                                    SyncMode.QUICK_90_DAYS to stringResource(R.string.onboarding_sync_quick),
                                    SyncMode.FULL to stringResource(R.string.onboarding_sync_full),
                                    null to stringResource(R.string.onboarding_sync_later)
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(UnimalRadii.dense)
                                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    options.forEachIndexed { i, (mode, label) ->
                                        val selected = selectedSync == mode
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .selectable(
                                                    selected = selected,
                                                    onClick = { selectedSync = mode },
                                                    role = Role.RadioButton
                                                )
                                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (selected) {
                                                Icon(
                                                    imageVector = UnimalIcons.Check,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(UnimalIconSize.Sm)
                                                )
                                            }
                                        }
                                        if (i < options.lastIndex) {
                                            HorizontalDivider(
                                                thickness = 0.5.dp,
                                                color = semantic.hairline,
                                                modifier = Modifier.padding(start = 16.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(R.string.onboarding_published_only),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = publishedOnly,
                                        onCheckedChange = { publishedOnly = it }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (step > 0) {
                    Surface(
                        onClick = { step-- },
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                            Text(
                                text = stringResource(R.string.action_back),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (step < 2) step++ else onComplete(selectedSync, publishedOnly)
                    },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(if (step < 2) "onboarding_next_button" else "onboarding_start_button")
                ) {
                    Text(
                        if (step < 2) stringResource(R.string.action_next)
                        else stringResource(R.string.action_start)
                    )
                }
            }
        }
    }
}
