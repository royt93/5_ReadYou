package com.mckimquyen.reader.ui.page

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A `BackHandler { navController.popBackStack() }` on a page does what NavHost already does on Back, but it stays enabled while another screen is
 * opened on top (Settings > Privacy) and so takes that screen's Back. Seen on a Pixel: Privacy's Back was logged as handled by Settings.
 * VipManagementPage is allowed one: it falls back to Feeds when nothing is left to pop.
 */
class NoRedundantPopBackHandlerSourceTest {
    private val pageDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/ui/page")

    private val plainPop = Regex("""BackHandler\s*(\(\s*\w*\s*\))?\s*\{\s*(//[^\n]*\n\s*)?navController\.popBackStack\(\)\s*\}""")

    @Test fun noPageKeepsABackHandlerThatOnlyPopsTheStack() {
        val offenders = pageDir.walkTopDown().filter { it.extension == "kt" }
            .filter { plainPop.containsMatchIn(it.readText()) }.map { it.name }.toList()
        assertEquals("redundant BackHandler in: $offenders", emptyList<String>(), offenders)
    }

    @Test fun theMatcherSeesTheOldShape() {
        assertTrue(plainPop.containsMatchIn("BackHandler { navController.popBackStack() }"))
        assertTrue(plainPop.containsMatchIn("BackHandler {\n        navController.popBackStack()\n    }"))
    }

    @Test fun theSettingsBackIsNoLongerTracedAsHandled() {
        val src = pageDir.resolve("setting/SettingsPage.kt").readText()
        assertTrue(!src.contains("BackHandler {"))
    }
}
