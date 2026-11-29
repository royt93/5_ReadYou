package com.mckimquyen.reader.ui.page.setting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * The Settings list had 29 rows in no particular order. It is now grouped under five headers, and no row may be lost in the move:
 * every title that was there before must still be there exactly once, and each lives under the header it belongs to.
 */
class SettingsSectionsSourceTest {
    private val source: String = listOf(File("src/main/java"), File("app/src/main/java")).first { it.exists() }
        .resolve("com/mckimquyen/reader/ui/page/setting/SettingsPage.kt").readText()

    private val expected = linkedMapOf(
        "general" to listOf("privacy_settings_title", "accounts", "vip_title", "local_sync_title", "webdav_backup_title", "feed_health_title"),
        "feeds" to listOf(
            "feed_autopilot_title", "smart_filter_title", "watchdog_inbox_title", "archive_query_title", "notebook_title",
            "second_brain_title", "reading_stats_title", "widget_article_name",
        ),
        "advanced" to listOf("ai_settings_title", "brain_rpg_title", "zen_settings_title"),
        "appearance" to listOf("color_and_style", "interaction", "languages"),
        "about_title" to listOf(
            "version", "rate_app", "more_apps", "share_app", "term_and_policy", "about_title",
            "source_code_original", "source_code_current", "beta_testing_community",
        ),
    )

    private fun titles(chunk: String) = Regex("""SelectableSettingGroupItem\(\s*title = stringResource\(R\.string\.(\w+)\)""")
        .findAll(chunk).map { it.groupValues[1] }.toList()

    @Test fun everyOriginalRowIsStillThereExactlyOnce() {
        val all = titles(source)
        assertEquals("29 rows before the regrouping, 29 after", 29, all.size)
        assertEquals("no row appears twice", all.size, all.toSet().size)
        assertEquals(expected.values.flatten().toSet(), all.toSet())
    }

    @Test fun eachRowSitsUnderItsOwnHeaderInOrder() {
        val parts = source.split("SettingsSectionHeader(stringResource(R.string.").drop(1)
        assertEquals(expected.size, parts.size)
        expected.entries.forEachIndexed { i, (header, rows) ->
            assertTrue("section $i starts with $header", parts[i].startsWith("$header)"))
            assertEquals("rows under $header", rows, titles(parts[i]))
        }
    }

    @Test fun headersAreAnnouncedAsHeadings() {
        assertTrue(source.substringAfter("private fun SettingsSectionHeader").substringBefore("fun SettingsPage").contains("heading()"))
    }
}
