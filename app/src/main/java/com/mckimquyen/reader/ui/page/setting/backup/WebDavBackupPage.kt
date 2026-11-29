@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.mckimquyen.reader.ui.page.setting.backup

import com.mckimquyen.reader.ui.page.setting.SelfSignedTrustSwitch
import android.app.Activity
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.mckimquyen.reader.R
import com.mckimquyen.reader.ui.component.base.BaseScaffold
import com.mckimquyen.reader.ui.component.base.settingsPageContainerColor
import com.mckimquyen.reader.ui.component.base.FeedbackIconButton
import com.mckimquyen.reader.ui.ext.showToast
import com.mckimquyen.reader.ui.theme.palette.onLight

@Composable
fun WebDavBackupPage(
    navController: NavHostController,
    activity: Activity,
    viewModel: WebDavBackupViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsState()
    val opState by viewModel.opState.collectAsState()

    var serverUrl by remember(config.serverUrl) { mutableStateOf(config.serverUrl) }
    var username by remember(config.username) { mutableStateOf(config.username) }
    var password by remember(config.password) { mutableStateOf(config.password) }
    var trustSelfSigned by remember(serverUrl) { mutableStateOf(viewModel.isSelfSignedTrusted(serverUrl)) }
    var confirmRestore by remember { mutableStateOf(false) }

    if (confirmRestore) {
        WebDavRestoreConfirmDialog(
            onConfirm = {
                confirmRestore = false
                viewModel.restore()
            },
            onDismiss = { confirmRestore = false },
        )
    }

    val backupSuccessMsg = stringResource(R.string.webdav_backup_success)
    val restoreSuccessMsg = stringResource(R.string.webdav_restore_success)

    LaunchedEffect(opState) {
        when (val state = opState) {
            is BackupOpState.Success -> {
                context.showToast(if (state.message == "SUCCESS") backupSuccessMsg else restoreSuccessMsg)
                viewModel.resetOpState()
            }
            is BackupOpState.Error -> {
                context.showToast(state.error)
                viewModel.resetOpState()
            }
            else -> Unit
        }
    }

    BaseScaffold(
        containerColor = settingsPageContainerColor(),
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = MaterialTheme.colorScheme.onSurface,
            ) {
                navController.popBackStack()
            }
        },
        content = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.webdav_backup_title),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.webdav_backup_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedTextField(
                                value = serverUrl,
                                onValueChange = {
                                    serverUrl = it
                                    viewModel.saveConfig(it, username, password)
                                },
                                label = { Text(stringResource(R.string.webdav_server_url)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = username,
                                onValueChange = {
                                    username = it
                                    viewModel.saveConfig(serverUrl, it, password)
                                },
                                label = { Text(stringResource(R.string.webdav_username)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = password,
                                onValueChange = {
                                    password = it
                                    viewModel.saveConfig(serverUrl, username, it)
                                },
                                label = { Text(stringResource(R.string.webdav_password)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            SelfSignedTrustSwitch(
                                checked = trustSelfSigned,
                                onCheckedChange = {
                                    trustSelfSigned = it
                                    viewModel.setSelfSignedTrusted(serverUrl, it)
                                },
                            )

                            config.lastBackupTime?.let { time ->
                                val lastBackupStr = DateUtils.getRelativeTimeSpanString(time).toString()
                                Text(
                                    text = stringResource(R.string.webdav_last_backup, lastBackupStr),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                item {
                    val isBusy = opState is BackupOpState.InProgress
                    val canOperate = config.isConfigured && !isBusy

                    // FlowRow, not Row with two weight(1f) buttons: at a 1.3x system font "Khôi phục từ đám mây" wrapped to two lines in a half-width button
                    // next to a one-line "Sao lưu ngay", so the pair had different heights. When the two do not fit on one line the second drops below it.
                    // fillMaxRowHeight: two buttons sharing a line must be as tall as the tallest one (measured on a Pixel: 57 px vs 127 px of label).
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { viewModel.backup() },
                            enabled = canOperate,
                            modifier = Modifier.widthIn(min = 160.dp).weight(1f, fill = true).fillMaxRowHeight(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = stringResource(R.string.webdav_backup_now),
                                fontSize = 14.sp,
                            )
                        }

                        OutlinedButton(
                            onClick = { confirmRestore = true },
                            enabled = canOperate,
                            modifier = Modifier.widthIn(min = 160.dp).weight(1f, fill = true).fillMaxRowHeight(),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.webdav_restore_now),
                                fontSize = 14.sp,
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    )
}

/** A restore reads a file from a server the app does not control and adds its sources and groups, so it asks first. */
@Composable
fun WebDavRestoreConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.webdav_restore_confirm_title)) },
        text = { Text(stringResource(R.string.webdav_restore_confirm_message)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.webdav_restore_confirm_action)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
