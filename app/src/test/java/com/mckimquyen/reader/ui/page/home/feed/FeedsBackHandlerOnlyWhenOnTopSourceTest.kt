package com.mckimquyen.reader.ui.page.home.feed

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Feeds stays composed under every screen opened from it. Its BackHandler is registered after NavHost's, so an always-on one took the Back of Settings and moved
 * the app to Home (seen on a Pixel, swipe-back on Settings). It may only be enabled while the current route is Feeds.
 */
class FeedsBackHandlerOnlyWhenOnTopSourceTest {
    private val src = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/ui/page/home/feed/FeedsPage.kt").readText()

    @Test fun theBackHandlerIsNotAlwaysOn() {
        assertFalse("BackHandler(true) takes Back from screens above Feeds", Regex("""BackHandler\(\s*true\s*\)""").containsMatchIn(src))
    }

    @Test fun theBackHandlerIsEnabledOnlyForTheFeedsRoute() {
        assertTrue(src.contains("BackHandler(currentRoute == RouteName.FEEDS)"))
        assertTrue(src.contains("currentBackStackEntryAsState()"))
    }

    @Test fun backOnFeedsStillMovesTheTaskToBack() {
        assertTrue(src.contains("moveTaskToBack(false)"))
    }
}
