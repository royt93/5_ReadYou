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

/** Opens a pre-filled mail so a reader can report a wrong or harmful AI answer. Shown only on answers that came from Gemini, not on the offline versions. */
@Composable
fun ReportAiAnswerButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    IconButton(onClick = { context.reportAiAnswer() }, modifier = modifier.size(MIN_TOUCH_TARGET).testTag(REPORT_AI_TAG)) {
        Icon(
            imageVector = Icons.Outlined.Flag,
            contentDescription = stringResource(R.string.report_ai_answer),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}
