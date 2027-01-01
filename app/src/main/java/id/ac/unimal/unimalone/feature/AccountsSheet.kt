/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature
import id.ac.unimal.unimalone.design.UnimalRadii

/**
 * Bottom sheet buat kelola akun kampus tersimpan (RAMA/Portal), tambah atau edit kredensial lewat vault terenkripsi dengan tampilan ringkas.
 */

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import id.ac.unimal.unimalone.design.UnimalIconSize
import id.ac.unimal.unimalone.design.UnimalIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import id.ac.unimal.unimalone.app.ExternalIntentHelper
import id.ac.unimal.unimalone.core.AppConstants
import id.ac.unimal.unimalone.design.AccountMonogram
import id.ac.unimal.unimalone.design.ConfirmationDialog
import id.ac.unimal.unimalone.design.LocalReducedMotion
import id.ac.unimal.unimalone.design.LocalSemanticColors
import id.ac.unimal.unimalone.design.MinimalFilterPill
import id.ac.unimal.unimalone.domain.RamaSessionState
import id.ac.unimal.unimalone.domain.RamaSessionStatus
import id.ac.unimal.unimalone.security.AccountService
import id.ac.unimal.unimalone.security.AccountSummary

/**
 * Clean iOS-style account switcher & encrypted multi-account vault sheet.
 * Passwords are never displayed in lists — only encrypted locally via Android Keystore.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AccountsManagerSheet(
    accounts: List<AccountSummary>,
    initialService: AccountService = AccountService.PORTAL,
    allowPortalHttp: Boolean,
    isKeystoreAvailable: Boolean,
    ramaSessionState: RamaSessionState = RamaSessionState(),
    onSignInRama: () -> Unit = {},
    onSignOutRama: () -> Unit = {},
    onDismiss: () -> Unit,
    onUpsertAccount: (id: String?, service: AccountService, label: String, username: String, password: String, makeActive: Boolean) -> Unit,
    onSwitchAccount: (AccountService, String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onCopyUsername: (String) -> Unit,
    onCopyPassword: (String) -> Unit
) {
    val context = LocalContext.current
    val semantic = LocalSemanticColors.current
    var selectedService by remember { mutableStateOf(initialService) }
    var editingAccount by remember { mutableStateOf<AccountSummary?>(null) }
    var showFormDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDeleteAccountId by remember { mutableStateOf<String?>(null) }
    var pendingDeleteAccountLabel by remember { mutableStateOf("") }
    val accountActionFocusRequesters = remember(accounts) {
        accounts.flatMap { listOf("edit_${it.id}" to FocusRequester(), "delete_${it.id}" to FocusRequester()) }.toMap()
    }
    var lastFocusedAccountAction by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(showFormDialog) {
        if (!showFormDialog) {
            lastFocusedAccountAction?.let { runCatching { accountActionFocusRequesters[it]?.requestFocus() } }
        }
    }
    LaunchedEffect(pendingDeleteAccountId) {
        if (pendingDeleteAccountId == null) {
            lastFocusedAccountAction?.let { runCatching { accountActionFocusRequesters[it]?.requestFocus() } }
        }
    }

    val serviceAccounts = remember(accounts, selectedService) {
        accounts.filter { it.service == selectedService }
    }
    val portalCount = remember(accounts) { accounts.count { it.service == AccountService.PORTAL } }
    val ramaCount = remember(accounts) { accounts.count { it.service == AccountService.RAMA } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        dragHandle = { BottomSheetDefaults.DragHandle() },
        sheetMaxWidth = 560.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberSaveableScrollState())
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(R.string.accounts_title),
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = stringResource(R.string.accounts_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Segmented control with per-segment testTags
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ServiceSegmentTab(
                    label = "${stringResource(R.string.accounts_service_portal)} ($portalCount)",
                    selected = selectedService == AccountService.PORTAL,
                    onClick = { selectedService = AccountService.PORTAL },
                    modifier = Modifier.weight(1f).testTag("account_tab_portal")
                )
                ServiceSegmentTab(
                    label = "${stringResource(R.string.accounts_service_rama)} ($ramaCount)",
                    selected = selectedService == AccountService.RAMA,
                    onClick = { selectedService = AccountService.RAMA },
                    modifier = Modifier.weight(1f).testTag("account_tab_rama")
                )
            }

            if (selectedService == AccountService.RAMA && ramaCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .semantics { liveRegion = LiveRegionMode.Polite },
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = when (ramaSessionState.status) {
                                RamaSessionStatus.SIGNED_IN -> "Sesi RAMA aktif"
                                RamaSessionStatus.SIGNING_IN -> "Sedang masuk…"
                                RamaSessionStatus.ERROR -> "Gagal masuk RAMA"
                                RamaSessionStatus.SIGNED_OUT -> "Sesi RAMA belum aktif"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = if (ramaSessionState.isSignedIn) semantic.success else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = when (ramaSessionState.status) {
                                RamaSessionStatus.SIGNED_IN -> "Lampiran terkunci siap dibaca & diringkas"
                                RamaSessionStatus.ERROR -> ramaSessionState.message ?: "Periksa akun dan coba lagi"
                                else -> "Masuk untuk membuka & meringkas file terkunci"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    when (ramaSessionState.status) {
                        RamaSessionStatus.SIGNING_IN -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        }
                        RamaSessionStatus.SIGNED_IN -> {
                            Surface(
                                onClick = onSignOutRama,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("rama_sign_out_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text("Keluar", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                        else -> {
                            Button(
                                onClick = onSignInRama,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.heightIn(min = 48.dp).testTag("rama_sign_in_button")
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Masuk")
                            }
                        }
                    }
                }
            }

            if (serviceAccounts.isEmpty()) {
                Text(
                    text = if (selectedService == AccountService.PORTAL) {
                        stringResource(R.string.accounts_empty_portal)
                    } else {
                        stringResource(R.string.accounts_empty_rama)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(UnimalRadii.dense)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(16.dp)
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(UnimalRadii.dense)
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    serviceAccounts.forEachIndexed { index, account ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 12.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AccountMonogram(
                                    initial = account.label.ifBlank { account.username },
                                    isActive = account.isActive
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = account.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (account.isActive) {
                                            Icon(
                                                imageVector = UnimalIcons.Check,
                                                contentDescription = stringResource(R.string.accounts_active_badge),
                                                tint = semantic.success,
                                                modifier = Modifier.size(UnimalIconSize.Sm)
                                            )
                                        }
                                    }
                                    Text(
                                        text = account.username,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        lastFocusedAccountAction = "edit_${account.id}"
                                        editingAccount = account
                                        showFormDialog = true
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .focusRequester(accountActionFocusRequesters.getValue("edit_${account.id}"))
                                        .testTag("account_edit_${account.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.action_edit),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        lastFocusedAccountAction = "delete_${account.id}"
                                        pendingDeleteAccountId = account.id
                                        pendingDeleteAccountLabel = account.label.ifBlank { account.username }
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .focusRequester(accountActionFocusRequesters.getValue("delete_${account.id}"))
                                        .testTag("account_delete_${account.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.action_delete),
                                        tint = MaterialTheme.colorScheme.outline,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                if (!account.isActive) {
                                    AccountActionPill(
                                        label = stringResource(R.string.accounts_switch_action),
                                        onClick = { onSwitchAccount(account.service, account.id) }
                                    )
                                }
                                AccountActionPill(
                                    label = stringResource(R.string.accounts_copy_user),
                                    icon = Icons.Outlined.ContentCopy,
                                    onClick = { onCopyUsername(account.id) }
                                )
                                AccountActionPill(
                                    label = stringResource(R.string.accounts_copy_pass),
                                    icon = Icons.Outlined.Key,
                                    onClick = { onCopyPassword(account.id) }
                                )
                            }
                        }
                        if (index < serviceAccounts.lastIndex) {
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = semantic.hairline,
                                modifier = Modifier.padding(start = 56.dp)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = isKeystoreAvailable,
                    shape = MaterialTheme.shapes.large,
                    onClick = {
                        editingAccount = null
                        showFormDialog = true
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("account_add_button")
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.accounts_add_button), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(
                    onClick = {
                        val url = when (selectedService) {
                            AccountService.PORTAL -> if (allowPortalHttp) AppConstants.PORTAL_HTTP_URL else AppConstants.PORTAL_HTTPS_URL
                            AccountService.RAMA -> AppConstants.RAMA_BASE_URL
                        }
                        ExternalIntentHelper.openCampusUrl(context, url, allowPortalHttp)
                    },
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("account_open_login_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.accounts_open_login),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quiet 1-line AES-256-GCM footnote
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(top = 2.dp).size(13.dp)
                )
                Text(
                    text = stringResource(R.string.accounts_security_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            Spacer(Modifier.height(14.dp))
        }
    }

    if (showFormDialog) {
        AccountEditorDialog(
            initialService = editingAccount?.service ?: selectedService,
            existingAccount = editingAccount,
            onDismiss = {
                showFormDialog = false
                editingAccount = null
            },
            onSave = { service, label, username, password ->
                onUpsertAccount(editingAccount?.id, service, label, username, password, true)
                selectedService = service
                showFormDialog = false
                editingAccount = null
            }
        )
    }

    pendingDeleteAccountId?.let { accountId ->
        ConfirmationDialog(
            title = stringResource(R.string.confirm_delete_title),
            body = stringResource(R.string.confirm_delete_named_body, pendingDeleteAccountLabel),
            confirmLabel = stringResource(R.string.action_delete),
            dismissLabel = stringResource(R.string.action_cancel),
            isDestructive = true,
            onConfirm = {
                onDeleteAccount(accountId)
                pendingDeleteAccountId = null
            },
            onDismiss = { pendingDeleteAccountId = null }
        )
    }
}

@Composable
private fun ServiceSegmentTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    val bg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surfaceContainerLowest else Color.Transparent,
        animationSpec = if (reducedMotion) snap() else tween(160),
        label = "svc_seg"
    )
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountActionPill(
    label: String,
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AccountEditorDialog(
    initialService: AccountService,
    existingAccount: AccountSummary?,
    onDismiss: () -> Unit,
    onSave: (AccountService, String, String, String) -> Unit
) {
    var service by rememberSaveable { mutableStateOf(initialService) }
    var label by rememberSaveable { mutableStateOf(existingAccount?.label.orEmpty()) }
    var username by rememberSaveable { mutableStateOf(existingAccount?.username.orEmpty()) }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val isEditing = existingAccount != null
    val userInvalid = username.isBlank()
    val passInvalid = !isEditing && password.isEmpty()
    val canSave = !userInvalid && !passInvalid

    val fieldColors = TextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        shape = MaterialTheme.shapes.extraLarge,
        title = {
            Text(
                text = if (isEditing) stringResource(R.string.accounts_edit_title)
                else stringResource(R.string.accounts_add_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberSaveableScrollState())
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isEditing) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MinimalFilterPill(
                            label = "Portal",
                            selected = service == AccountService.PORTAL,
                            onClick = { service = AccountService.PORTAL }
                        )
                        MinimalFilterPill(
                            label = "RAMA",
                            selected = service == AccountService.RAMA,
                            onClick = { service = AccountService.RAMA }
                        )
                    }
                }
                val focusManager = LocalFocusManager.current
                TextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.accounts_label_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("account_label_input")
                )
                TextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.accounts_username_hint)) },
                    isError = userInvalid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("account_username_input")
                )
                TextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(stringResource(R.string.accounts_password_hint)) },
                    supportingText = if (isEditing) {
                        { Text(stringResource(R.string.accounts_password_keep_hint)) }
                    } else null,
                    isError = passInvalid,
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = { if (canSave) onSave(service, label.trim(), username.trim(), password) }
                    ),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Sembunyikan password" else "Tampilkan password",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    },
                    shape = MaterialTheme.shapes.medium,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("account_password_input")
                )
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                shape = MaterialTheme.shapes.medium,
                onClick = { onSave(service, label.trim(), username.trim(), password) },
                modifier = Modifier.testTag("account_save_button").heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
