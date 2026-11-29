package com.mckimquyen.reader.ui.component.cluster

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import com.mckimquyen.reader.domain.model.article.Article
import com.mckimquyen.reader.domain.model.article.ArticleWithFeed
import com.mckimquyen.reader.domain.model.cluster.StoryCluster
import com.mckimquyen.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Date

/**
 * Behaviour of the StoryCluster sheet body. It is also the only place a user compares several sources of one story, so a wrong
 * "lead" badge or a click that opens the wrong article would be visible straight away.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StoryClusterSheetContentTest {
    @get:Rule val compose = createComposeRule()

    private fun article(id: String, feedId: String, feedName: String, title: String) = ArticleWithFeed(
        article = Article(
            id = id, date = Date(1_000_000L), title = title, rawDescription = "", shortDescription = "Short $id",
            link = "https://example.com/$id", feedId = feedId, accountId = 1, isUnread = true,
        ),
        feed = Feed(id = feedId, name = feedName, url = "https://example.com/$feedId", groupId = "g", accountId = 1),
    )

    private val lead = article("a1", "f1", "Alpha News", "Lead story headline")
    private val second = article("a2", "f2", "Beta Daily", "Second source headline")
    private val third = article("a3", "f3", "Gamma Post", "Third source headline")
    private val cluster = StoryCluster(id = "c1", title = "Story", leadArticle = lead, articles = listOf(lead, second, third))

    private val clicked = mutableListOf<ArticleWithFeed>()
    private val markedAll = mutableListOf<StoryCluster>()
    private var closed = 0

    private fun show(c: StoryCluster = cluster) = compose.setContent {
        StoryClusterSheetContent(
            cluster = c,
            onArticleClick = { clicked += it },
            onMarkAllRead = { markedAll += it },
            onClose = { closed++ },
        )
    }

    private fun str(id: Int) = androidx.test.core.app.ApplicationProvider.getApplicationContext<Application>().getString(id)

    @Test fun showsTheSheetTitleAndOneCardPerArticle() {
        show()
        compose.onNodeWithText(str(com.mckimquyen.reader.R.string.story_cluster_sheet_title)).assertIsDisplayed()
        compose.onNodeWithText("Lead story headline").assertIsDisplayed()
        compose.onNodeWithText("Second source headline").assertIsDisplayed()
    }

    @Test fun onlyTheLeadArticleCarriesTheLeadBadge() {
        show()
        compose.onAllNodesWithText(str(com.mckimquyen.reader.R.string.story_cluster_lead_badge)).assertCountEquals(1)
    }

    @Test fun tappingACardReportsThatExactArticle() {
        show()
        compose.onNodeWithText("Second source headline").performClick()
        compose.runOnIdle {
            assertEquals(1, clicked.size)
            assertSame(second, clicked.single())
        }
    }

    @Test fun markAllReadPassesTheWholeClusterOnce() {
        show()
        compose.onNodeWithText(str(com.mckimquyen.reader.R.string.story_cluster_mark_all_read)).performClick()
        compose.runOnIdle {
            assertEquals(1, markedAll.size)
            assertSame(cluster, markedAll.single())
        }
    }

    @Test fun theCloseButtonCallsBack() {
        show()
        compose.onNodeWithContentDescription(str(com.mckimquyen.reader.R.string.close)).performClick()
        compose.runOnIdle { assertEquals(1, closed) }
    }

    @Test fun aSingleSourceClusterStillListsItsArticlesAndUsesTheArticleCountBadge() {
        val a = article("b1", "f1", "Alpha News", "Only one source A")
        val b = article("b2", "f1", "Alpha News", "Only one source B")
        show(StoryCluster(id = "c2", title = "S", leadArticle = a, articles = listOf(a, b)))
        compose.onNodeWithText("Only one source A").assertIsDisplayed()
        compose.onNodeWithText("Only one source B").assertIsDisplayed()
        compose.onNodeWithText("🔥 2 articles on this story").assertIsDisplayed()
    }
}
