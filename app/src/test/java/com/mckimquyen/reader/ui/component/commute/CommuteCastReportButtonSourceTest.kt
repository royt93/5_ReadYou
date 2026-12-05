package com.mckimquyen.reader.ui.component.commute

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CommuteCastReportButtonSourceTest {
    private fun source(): String {
        val path = "src/main/java/com/mckimquyen/reader/ui/component/commute/CommuteCastSheet.kt"
        return listOf(File(path), File("app/$path")).first { it.exists() }.readText()
    }

    @Test
    fun theAiBriefingHasAReportButtonOnlyWhenAnEpisodeExists() {
        assertTrue(source().contains("if (episode != null) ReportAiAnswerButton()"))
    }
}
