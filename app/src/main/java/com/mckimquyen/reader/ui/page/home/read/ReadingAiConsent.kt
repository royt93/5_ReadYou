package com.mckimquyen.reader.ui.page.home.read

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mckimquyen.reader.R
import com.mckimquyen.reader.ui.ext.reportAiAnswer
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role

const val READING_AI_CONSENT_TAG = "reading_ai_consent"
const val READING_AI_AGREE_TAG = "reading_ai_consent_agree"
const val READING_AI_LATER_TAG = "reading_ai_consent_later"

private val MIN_TOUCH_TARGET = 48.dp

/** The one question the summary, mind map, Deep Read chat and daily digest ask before any article text goes to Google Gemini. */
@Composable
fun ReadingAiConsentContent(onAgree: () -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp)
            .testTag(READING_AI_CONSENT_TAG),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.reading_ai_consent_title), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(R.string.reading_ai_consent_message), style = MaterialTheme.typography.bodyMedium)
        Button(
            onClick = onAgree,
            modifier = Modifier.fillMaxWidth().heightIn(min = MIN_TOUCH_TARGET).testTag(READING_AI_AGREE_TAG),
        ) { Text(stringResource(R.string.reading_ai_consent_agree)) }
        OutlinedButton(
            onClick = onLater,
            modifier = Modifier.fillMaxWidth().heightIn(min = MIN_TOUCH_TARGET).testTag(READING_AI_LATER_TAG),
        ) { Text(stringResource(R.string.reading_ai_consent_later)) }
    }
}

const val REPORT_AI_TAG = "report_ai_answer"
const val REPORT_AI_SEND_TAG = "report_ai_send"
const val REPORT_AI_REASON_TAG_PREFIX = "report_ai_reason_"

enum class AiReportReason(@StringRes val label: Int) {
    WRONG(R.string.report_ai_reason_wrong),
    HARMFUL(R.string.report_ai_reason_harmful),
    OTHER(R.string.report_ai_reason_other),
}

/** Asks what was wrong, then opens a pre-filled mail. Shown only on answers that came from Gemini, not on the offline versions. */
@Composable
fun ReportAiAnswerButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var asking by remember { mutableStateOf(false) }
    IconButton(onClick = { asking = true }, modifier = modifier.size(MIN_TOUCH_TARGET).testTag(REPORT_AI_TAG)) {
        Icon(
            imageVector = Icons.Outlined.Flag,
            contentDescription = stringResource(R.string.report_ai_answer),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
    if (asking) {
        ReportAiDialog(
            onDismiss = { asking = false },
            onSend = { reason ->
                asking = false
                context.reportAiAnswer(context.getString(reason.label))
            },
        )
    }
}

@Composable
fun ReportAiDialog(onDismiss: () -> Unit, onSend: (AiReportReason) -> Unit) {
    var selected by remember { mutableStateOf(AiReportReason.WRONG) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.report_ai_answer)) },
        text = {
            Column(Modifier.selectableGroup().verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.report_ai_dialog_message), style = MaterialTheme.typography.bodyMedium)
                AiReportReason.entries.forEach { reason ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = MIN_TOUCH_TARGET)
                            .selectable(selected = reason == selected, onClick = { selected = reason }, role = Role.RadioButton)
                            .testTag(REPORT_AI_REASON_TAG_PREFIX + reason.name),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = reason == selected, onClick = null)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(reason.label))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSend(selected) }, modifier = Modifier.testTag(REPORT_AI_SEND_TAG)) {
                Text(stringResource(R.string.report_ai_send))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
