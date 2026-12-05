package com.mckimquyen.reader.ui.page.home.read

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportAiDialogTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private fun tag(reason: AiReportReason) = REPORT_AI_REASON_TAG_PREFIX + reason.name

    @Test
    fun sendingWithoutPickingReportsTheDefaultReason() {
        var sent: AiReportReason? = null
        rule.setContent { ReportAiDialog(onDismiss = {}, onSend = { sent = it }) }

        rule.onNodeWithTag(tag(AiReportReason.WRONG)).assertIsSelected()
        rule.onNodeWithTag(REPORT_AI_SEND_TAG).performClick()

        assertEquals(AiReportReason.WRONG, sent)
    }

    @Test
    fun theChosenReasonIsTheOneSent() {
        var sent: AiReportReason? = null
        rule.setContent { ReportAiDialog(onDismiss = {}, onSend = { sent = it }) }

        rule.onNodeWithTag(tag(AiReportReason.HARMFUL)).performClick()
        rule.onNodeWithTag(tag(AiReportReason.HARMFUL)).assertIsSelected()
        rule.onNodeWithTag(REPORT_AI_SEND_TAG).performClick()

        assertEquals(AiReportReason.HARMFUL, sent)
    }

    @Test
    fun theFlagOnlyAsksAndSendsNothingUntilConfirmed() {
        rule.setContent { ReportAiAnswerButton() }

        rule.onNodeWithTag(REPORT_AI_TAG).performClick()

        rule.onNodeWithTag(REPORT_AI_SEND_TAG).assertIsDisplayed()
        assertNull(org.robolectric.Shadows.shadowOf(rule.activity).nextStartedActivity)
    }
}
