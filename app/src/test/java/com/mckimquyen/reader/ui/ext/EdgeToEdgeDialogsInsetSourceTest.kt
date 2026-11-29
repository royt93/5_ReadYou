package com.mckimquyen.reader.ui.ext

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * A Compose Dialog that calls DialogEdgeToEdge() covers the whole screen, so nothing keeps its content out from under the status bar or the gesture bar
 * unless the dialog adds the insets itself. Measured on a Pixel 7 Pro: the CommuteCast sheet's Play button overlapped the gesture pill.
 * Every file that opts into DialogEdgeToEdge() must therefore apply a system-bar inset modifier.
 */
class EdgeToEdgeDialogsInsetSourceTest {
    private val root: File = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }

    private val insetModifiers = listOf("safeDrawingPadding()", "navigationBarsPadding()", "systemBarsPadding()", "windowInsetsPadding(")

    private val dialogFiles = root.walkTopDown()
        .filter { it.isFile && it.extension == "kt" && it.name != "DialogEdgeToEdge.kt" }
        .filter { "DialogEdgeToEdge()" in it.readText() }
        .toList()

    @Test fun theScanFindsTheEdgeToEdgeDialogs() {
        assertTrue("expected at least 8 dialogs using DialogEdgeToEdge, found ${dialogFiles.map { it.name }}", dialogFiles.size >= 8)
    }

    @Test fun everyEdgeToEdgeDialogAppliesSystemBarInsets() {
        val missing = dialogFiles.filter { file ->
            val code = file.readLines().filterNot { it.trimStart().startsWith("//") || it.trimStart().startsWith("*") }.joinToString("\n")
            insetModifiers.none { it in code }
        }.map { it.name }
        assertTrue("these dialogs cover the screen but never add system-bar insets: $missing", missing.isEmpty())
    }
}
