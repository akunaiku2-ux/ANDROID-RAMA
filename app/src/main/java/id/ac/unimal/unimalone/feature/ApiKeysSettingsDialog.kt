/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Dialog khusus buat masukin atau hapus API key eksternal kayak BPS/Springer/Elsevier yang langsung diamanin di Android Keystore vault.
 */

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import id.ac.unimal.unimalone.design.rememberSaveableScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.security.ApiKeyVault
import id.ac.unimal.unimalone.security.ExternalApiKey

@Composable
fun ApiKeysSettingsDialog(
    vault: ApiKeyVault,
    fieldColors: TextFieldColors,
    onDismiss: () -> Unit,
    onShowMessage: (String) -> Unit,
    onShowUndoMessage: (String, String, () -> Unit) -> Unit = { _, _, _ -> }
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    val maskedMap = remember { mutableStateMapOf<ExternalApiKey, String>().apply { putAll(vault.getAllMasked()) } }
    var editingKey by remember { mutableStateOf<ExternalApiKey?>(null) }
    var pendingDeleteKey by remember { mutableStateOf<ExternalApiKey?>(null) }
    val editFocusRequesters = remember { ExternalApiKey.entries.associateWith { FocusRequester() } }
    val deleteFocusRequesters = remember { ExternalApiKey.entries.associateWith { FocusRequester() } }
    var lastEditedKey by remember { mutableStateOf<ExternalApiKey?>(null) }
    var lastDeletedKey by remember { mutableStateOf<ExternalApiKey?>(null) }
    LaunchedEffect(editingKey) {
        if (editingKey == null) {
            lastEditedKey?.let { runCatching { editFocusRequesters[it]?.requestFocus() } }
        }
    }
    LaunchedEffect(pendingDeleteKey) {
        if (pendingDeleteKey == null) {
            lastDeletedKey?.let { runCatching { deleteFocusRequesters[it]?.requestFocus() } }
        }
    }
    var draftValue by remember { mutableStateOf("") } // rahasia: sengaja tidak saveable (draft hilang saat rotasi adalah harga yang benar)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = UnimalRadii.dialog,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.Key, contentDescription = null, modifier = Modifier.size(22.dp))
                Column {
                    Text(stringResource(R.string.apikeys_title), style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = stringResource(R.string.apikeys_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberSaveableScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.apikeys_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ExternalApiKey.entries.forEachIndexed { idx, entry ->
                    val currentMask = maskedMap[entry].orEmpty()
                    val isSet = currentMask.isNotEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (isSet) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = stringResource(R.string.apikeys_saved_cd),
                                        tint = semantic.success,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    lastEditedKey = entry
                                    editingKey = entry
                                    draftValue = if (entry.isEmail) vault.getKey(entry).orEmpty() else ""
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .focusRequester(editFocusRequesters.getValue(entry))
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "${stringResource(R.string.action_edit)} ${entry.label}",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (isSet) {
                                IconButton(
                                    onClick = {
                                        lastDeletedKey = entry
                                        pendingDeleteKey = entry
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .focusRequester(deleteFocusRequesters.getValue(entry))
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "${stringResource(R.string.action_delete)} ${entry.label}",
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = entry.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isSet) stringResource(R.string.apikeys_saved, currentMask) else stringResource(R.string.apikeys_tap_to_fill),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSet) semantic.success else MaterialTheme.colorScheme.outline
                            )
                            Surface(
                                onClick = {
                                    ExternalIntentHelper.openCampusUrl(
                                        context = context,
                                        rawUrl = entry.signupUrl,
                                        allowPortalHttp = false,
                                        allowAnyPublicWebSource = true
                                    )
                                },
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(stringResource(R.string.apikeys_signup), style = MaterialTheme.typography.labelSmall)
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                    if (idx < ExternalApiKey.entries.lastIndex) {
                        HorizontalDivider(thickness = 0.5.dp, color = semantic.hairline.copy(alpha = 0.5f))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.heightIn(min = 48.dp).testTag("api_keys_done_button")
            ) { Text(stringResource(R.string.apikeys_done)) }
        }
    )

    editingKey?.let { target ->
        val savedMsg = stringResource(R.string.apikeys_saved_msg, target.label)
        val saveErrMsg = stringResource(R.string.apikeys_save_err, target.label)
        AlertDialog(
            onDismissRequest = { editingKey = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(target.label, style = MaterialTheme.typography.titleMedium) },
            text = {
                Column(
                    modifier = Modifier.imePadding(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(target.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(2.dp))
                    TextField(
                        value = draftValue,
                        onValueChange = { draftValue = it },
                        singleLine = true,
                        label = { Text(stringResource(if (target.isEmail) R.string.apikeys_email_label else R.string.apikeys_key_label)) },
                        visualTransformation = if (target.isEmail) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.medium,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (vault.saveKey(target, draftValue)) {
                            maskedMap.putAll(vault.getAllMasked())
                            onShowMessage(savedMsg)
                        } else {
                            onShowMessage(saveErrMsg)
                        }
                        editingKey = null
                    },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.action_save))
                    Spacer(Modifier.width(4.dp))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingKey = null }, modifier = Modifier.heightIn(min = 48.dp)) { Text(stringResource(R.string.action_cancel)) }
            }
        )
    }

    pendingDeleteKey?.let { entry ->
        val deletedMsg = stringResource(R.string.apikeys_deleted_msg, entry.label)
        val undoLabel = stringResource(R.string.action_undo)
        ConfirmationDialog(
            title = stringResource(R.string.confirm_delete_title),
            body = stringResource(R.string.confirm_delete_named_body, entry.label),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                val previousValue = vault.getKey(entry).orEmpty()
                vault.saveKey(entry, "")
                maskedMap[entry] = ""
                pendingDeleteKey = null
                onShowUndoMessage(deletedMsg, undoLabel) {
                    if (previousValue.isNotEmpty()) {
                        vault.saveKey(entry, previousValue)
                        maskedMap[entry] = vault.getAllMasked()[entry].orEmpty()
                    }
                }
            },
            onDismiss = { pendingDeleteKey = null }
        )
    }
}
