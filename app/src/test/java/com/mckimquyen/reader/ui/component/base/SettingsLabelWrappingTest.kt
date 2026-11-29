package com.mckimquyen.reader.ui.component.base

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.mckimquyen.reader.ui.page.setting.SettingItem
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Long titles/descriptions must wrap, not be forced into one 44dp / one-line slot and end in "..." with half the meaning gone. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SettingsLabelWrappingTest {
    @get:Rule val compose = createComposeRule()

    private fun layoutOf(text: String): TextLayoutResult {
        val results = mutableListOf<TextLayoutResult>()
        val node = compose.onNodeWithText(text).fetchSemanticsNode()
        node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(results)
        return results.first()
    }

    @Test fun displayTitleWrapsInsteadOfEndingInAnEllipsis() {
        val title = "Quyền riêng tư & Bảo mật"
        compose.setContent { Column(Modifier.width(360.dp)) { DisplayText(text = title, desc = "") } }
        val layout = layoutOf(title)
        assertFalse("title was cut with an ellipsis", layout.hasVisualOverflow)
        assertTrue("narrow width should wrap to a second line", layout.lineCount >= 2)
    }

    @Test fun settingDescriptionShowsTheWholeTrackingSentence() {
        val desc = "Tự động xoá các thẻ theo dõi (utm_*, fbclid, gclid...) khi tải, mở và chia sẻ liên kết."
        compose.setContent {
            Column(Modifier.width(360.dp)) { SettingItem(title = "Loại bỏ tham số theo dõi trong URL", desc = desc, onClick = {}) }
        }
        val layout = layoutOf(desc)
        assertFalse("description was cut with an ellipsis", layout.hasVisualOverflow)
        assertTrue("description wraps over several lines", layout.lineCount >= 2)
    }
}
