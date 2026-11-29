package com.mckimquyen.reader.ui.page.setting.feedhealth

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.mckimquyen.reader.domain.model.feed.Feed
import com.mckimquyen.reader.domain.model.feed.FeedErrorType
import com.mckimquyen.reader.domain.model.feed.FeedHealthRecord
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FeedHealthCardWidgetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleFeed = Feed(
        id = "feed_1",
        name = "VnExpress Tech",
        url = "https://vnexpress.net/rss/so-hoa.rss",
        groupId = "g1",
        accountId = 1,
    )

    @Test
    fun feedHealthCard_healthyStatus_rendersHealthyBadge() {
        val item = FeedHealthItem(
            feed = sampleFeed,
            record = FeedHealthRecord(
                feedId = "feed_1",
                lastSuccessTime = 1000L,
                lastLatencyMs = 215L,
                lastErrorType = FeedErrorType.NONE,
            ),
            isRetrying = false,
        )

        composeRule.setContent {
            FeedHealthCard(item = item, onRetry = {})
        }

        composeRule.onNodeWithText("VnExpress Tech").assertIsDisplayed()
        composeRule.onNodeWithText("Healthy").assertIsDisplayed()
        composeRule.onNodeWithText("Latency: 215 ms").assertIsDisplayed()
    }

    @Test
    fun feedHealthCard_failingStatus_rendersErrorBadgeAndMessage() {
        val item = FeedHealthItem(
            feed = sampleFeed,
            record = FeedHealthRecord(
                feedId = "feed_1",
                lastSuccessTime = null,
                lastLatencyMs = 5000L,
                lastErrorType = FeedErrorType.TIMEOUT,
                lastErrorMessage = "SocketTimeoutException connecting to server",
                lastErrorTime = 2000L,
            ),
            isRetrying = false,
        )

        composeRule.setContent {
            FeedHealthCard(item = item, onRetry = {})
        }

        composeRule.onNodeWithText("VnExpress Tech").assertIsDisplayed()
        composeRule.onNodeWithText("Timed out").assertIsDisplayed()
        composeRule.onNodeWithText("SocketTimeoutException connecting to server").assertIsDisplayed()
    }

    @Test
    fun feedHealthCard_clickRetry_triggersCallback() {
        var retried = false
        val item = FeedHealthItem(
            feed = sampleFeed,
            record = null,
            isRetrying = false,
        )

        composeRule.setContent {
            FeedHealthCard(item = item, onRetry = { retried = true })
        }

        composeRule.onNodeWithText("Retry Now").performClick()
        assertEquals(true, retried)
    }

    private fun failing(type: FeedErrorType) = FeedHealthItem(
        feed = sampleFeed,
        record = FeedHealthRecord(feedId = "feed_1", lastErrorType = type, lastErrorMessage = "boom", lastErrorTime = 2000L),
        isRetrying = false,
    )

    @Test
    fun aCertificateProblemOffersTheSwitchForThatHostAndReportsTheChange() {
        var changed: Boolean? = null
        composeRule.setContent {
            FeedHealthCard(item = failing(FeedErrorType.CERTIFICATE), onRetry = {}, trustSelfSigned = false, onTrustSelfSignedChange = { changed = it })
        }
        composeRule.onNodeWithText("Trust a self-signed certificate").assertIsDisplayed()
        composeRule.onNodeWithText("Trust a self-signed certificate").performClick()
        assertEquals(true, changed)
    }

    @Test
    fun otherErrorsAndHealthyFeedsDoNotOfferTheSwitch() {
        composeRule.setContent {
            FeedHealthCard(item = failing(FeedErrorType.TIMEOUT), onRetry = {}, trustSelfSigned = false, onTrustSelfSignedChange = {})
        }
        composeRule.onNodeWithText("Trust a self-signed certificate").assertDoesNotExist()
    }

    private fun assertShowsTranslatedLabel(type: FeedErrorType) {
        composeRule.setContent { FeedHealthCard(item = failing(type), onRetry = {}) }
        val label = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>().getString(feedErrorLabelRes(type))
        composeRule.onNodeWithText(label).assertIsDisplayed()
        composeRule.onNodeWithText(type.name).assertDoesNotExist()
    }

    @Test fun httpShowsItsTranslatedLabel() = assertShowsTranslatedLabel(FeedErrorType.HTTP)
    @Test fun parserShowsItsTranslatedLabel() = assertShowsTranslatedLabel(FeedErrorType.PARSER)
    @Test fun timeoutShowsItsTranslatedLabel() = assertShowsTranslatedLabel(FeedErrorType.TIMEOUT)
    @Test fun networkShowsItsTranslatedLabel() = assertShowsTranslatedLabel(FeedErrorType.NETWORK)
    @Test fun certificateShowsItsTranslatedLabel() = assertShowsTranslatedLabel(FeedErrorType.CERTIFICATE)

    @Test
    fun longFeedNameAtFontScale13_wrapsInsteadOfEllipsizing() {
        val longName = "A very long source name that cannot fit beside status badge"
        val longFeed = sampleFeed.copy(name = longName)
        val item = FeedHealthItem(feed = longFeed, record = null, isRetrying = false)
        composeRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(density = androidx.compose.ui.unit.Density(1f).density, fontScale = 1.3f)) {
                FeedHealthCard(item = item, onRetry = {})
            }
        }
        val node = composeRule.onNodeWithText(longName).fetchSemanticsNode()
        val results = mutableListOf<TextLayoutResult>()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        val layout = results.firstOrNull()
        assertTrue("long feed title is laid out", layout != null)
        assertFalse("feed title is visually cut", layout!!.hasVisualOverflow)
        assertTrue("long feed title wraps (lineCount=${layout.lineCount})", layout.lineCount > 1)
    }

}
