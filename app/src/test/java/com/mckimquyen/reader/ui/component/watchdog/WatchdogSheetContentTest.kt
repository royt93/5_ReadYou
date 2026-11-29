package com.mckimquyen.reader.ui.component.watchdog

import android.app.Application
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.mckimquyen.reader.domain.model.watchdog.WatchdogKeyword
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * Behaviour of the Watchdog sheet body, plus the large-font defect found on a Pixel 7 Pro at 1.3x: the description ended in "..." in the
 * middle of a sentence ("...trong chu kỳ đồng…"), dropping "and alert immediately".
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class WatchdogSheetContentTest {
    @get:Rule val compose = createComposeRule()

    private val added = mutableListOf<String>()
    private val toggled = mutableListOf<Pair<String, Boolean>>()
    private val removed = mutableListOf<String>()
    private var closed = 0
    private var inbox = 0

    private fun show(keywords: List<WatchdogKeyword> = emptyList(), accept: Boolean = true) = compose.setContent {
        WatchdogSheetContent(
            keywords = keywords,
            onAddKeyword = { added += it; accept },
            onRemoveKeyword = { removed += it },
            onToggleKeyword = { id, on -> toggled += id to on },
            onClose = { closed++ },
            onOpenInbox = { inbox++ },
        )
    }

    @Test fun addButtonIsDisabledWhileTheInputIsBlank_andEnabledOnceTextIsTyped() {
        show()
        compose.onNodeWithTag("watchdog_add_btn").assertIsNotEnabled()
        compose.onNodeWithTag("watchdog_input_field").performTextInput("   ")
        compose.onNodeWithTag("watchdog_add_btn").assertIsNotEnabled()
        compose.onNodeWithTag("watchdog_input_field").performTextInput("Bitcoin")
        compose.onNodeWithTag("watchdog_add_btn").assertIsEnabled()
    }

    @Test fun addingTrimsTheKeywordAndPassesItOnce() {
        show()
        compose.onNodeWithTag("watchdog_input_field").performTextInput("  Bitcoin ")
        compose.onNodeWithTag("watchdog_add_btn").performClick()
        compose.runOnIdle { assertEquals(listOf("Bitcoin"), added) }
    }

    @Test fun aRejectedKeyword_keepsTheTextSoTheUserCanFixIt() {
        show(accept = false)
        compose.onNodeWithTag("watchdog_input_field").performTextInput("dup")
        compose.onNodeWithTag("watchdog_add_btn").performClick()
        compose.runOnIdle { assertEquals(listOf("dup"), added) }
        compose.onNodeWithTag("watchdog_add_btn").assertIsEnabled()
    }

    @Test fun closeAndInboxButtonsCallBack() {
        show()
        compose.onNodeWithTag("watchdog_close_btn").performClick()
        compose.onNodeWithTag("watchdog_inbox_btn").performClick()
        compose.runOnIdle { assertEquals(1, closed); assertEquals(1, inbox) }
    }

    // ---- large-font defects, source level (a Robolectric window cannot reproduce the 1.3x measure on a phone) ----

    private val source = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/ui/component/watchdog/WatchdogSheet.kt").readText()

    private fun after(marker: String, window: Int = 600) = source.substringAfter(marker).take(window)

    @Test fun theDescriptionHasRoomForTheWholeSentence() {
        val block = after("R.string.watchdog_desc")
        val lines = Regex("""maxLines\s*=\s*(\d+)""").find(block)?.groupValues?.get(1)?.toInt()
        assertTrue("watchdog_desc must allow at least 4 lines, was $lines", lines != null && lines >= 4)
    }

    @Test fun thePlaceholderUsesTheSmallStyleSoMoreOfTheHintFits() {
        val block = after("R.string.watchdog_add_hint").substringBefore("singleLine")
        assertTrue("the hint should use bodySmall, not bodyMedium", "bodySmall" in block && "bodyMedium" !in block)
    }
}
