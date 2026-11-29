package com.mckimquyen.reader.ui.page

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * At a 1.3 system font on a Pixel 7 Pro the Brain RPG streak card put "Kích hoạt Khiên (Xem quảng cáo)" in a one-word-wide column beside the streak text, and
 * Second Brain squeezed its zoom hint into four short lines beside the reset button. Both rows are a FlowRow now, so the button wraps below instead of squeezing.
 */
class LargeFontFlowRowSourceTest {
    private val root: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/ui/page")

    private fun src(path: String) = root.resolve(path).readText()

    @Test fun streakShieldCardWrapsItsButton() {
        val card = src("rpg/BrainRpgPage.kt").substringAfter("fun StreakShieldCard").substringBefore("brain_rpg_streak_shield_activate")
        assertTrue("the streak/shield row must be a FlowRow", "FlowRow(" in card)
    }

    @Test fun secondBrainHintRowWrapsItsResetButton() {
        val hint = src("secondbrain/SecondBrainPage.kt").substringAfter("val zoomHint").substringAfter("Column(modifier)")
            .substringBefore("SECOND_BRAIN_RESET_TAG")
        assertTrue("the hint + reset row must be a FlowRow", "FlowRow(" in hint)
    }
}
