package com.mckimquyen.reader.ui.page

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Two silent-failure spots found in the Ad/VIP review: an interstitial callback that said nothing, and a VIP state read once. */
class AdVipFollowUpSourceTest {
    private val root = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }.resolve("com/mckimquyen/reader")

    @Test fun theNextArticleInterstitialReportsWhetherItShowed() {
        val src = root.resolve("ui/page/home/read/ReadingPage.kt").readText()
        val call = src.substringAfter("InterstitialPacer.shared.onUserAction()").substringBefore("onFullContent")
        assertFalse("empty callback hides why no ad appeared", Regex("""showInterstitial\(\w+\)\s*\{\s*\}""").containsMatchIn(call))
        assertTrue(call.contains("AppLog.event(\"ad\", \"interstitial-after-next-article\""))
        assertTrue("the result must be logged", call.contains("\"shown\" to shown"))
    }

    @Test fun deepDiveBannerRefreshesVipStateWhenTheScreenIsResumed() {
        val src = root.resolve("ui/component/commute/CommuteCastSheet.kt").readText()
        val banner = src.substringAfter("private fun DeepDiveBanner(").substringBefore("Card(")
        assertFalse("VIP must not be read once with a bare remember", Regex("""val isVip = remember \{ AdManager\.isVipByKeyActive\(\) \}""").containsMatchIn(banner))
        assertTrue(banner.contains("var isVip by remember { mutableStateOf(AdManager.isVipByKeyActive()) }"))
        assertTrue("refresh on ON_RESUME", banner.contains("Lifecycle.Event.ON_RESUME) isVip = AdManager.isVipByKeyActive()"))
        assertTrue("observer removed on dispose", banner.contains("removeObserver(observer)"))
    }
}
