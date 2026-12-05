package com.mckimquyen.reader.ui.page.home.read

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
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
class ReadingAiConsentContentTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun largeTextInAShortWindowStillAllowsBothActions() {
        val calls = mutableListOf<String>()
        rule.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, fontScale = 2f)) {
                Box(Modifier.height(240.dp)) {
                    ReadingAiConsentContent(
                        onAgree = { calls += "agree" },
                        onLater = { calls += "later" },
                    )
                }
            }
        }

        rule.onNodeWithTag(READING_AI_AGREE_TAG).performScrollTo().assertIsDisplayed().performClick()
        rule.onNodeWithTag(READING_AI_LATER_TAG).performScrollTo().assertIsDisplayed().performClick()
        assertEquals(listOf("agree", "later"), calls)
    }
}
