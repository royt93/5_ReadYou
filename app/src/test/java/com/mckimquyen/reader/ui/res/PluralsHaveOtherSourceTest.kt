package com.mckimquyen.reader.ui.res

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Android falls back to `other` for any quantity a locale did not list, so a plural without a non-blank `other` shows an empty string for those counts
 * (iw all_desc/unread_desc/starred_desc did, pl-rPL had none).
 */
class PluralsHaveOtherSourceTest {
    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.exists() }
    private val plurals = Regex("""<plurals name="([^"]+)"[^>]*>(.*?)</plurals>""", RegexOption.DOT_MATCHES_ALL)
    private val other = Regex("""<item quantity="other"\s*>([^<]*)</item>""")

    @Test fun everyPluralInEveryLocaleHasANonBlankOther() {
        val bad = res.listFiles { f -> f.name.startsWith("values") }.orEmpty().sortedBy { it.name }
            .map { it.resolve("strings.xml") }.filter { it.exists() }
            .flatMap { file ->
                plurals.findAll(file.readText()).filter { m ->
                    other.find(m.groupValues[2])?.groupValues?.get(1)?.isBlank() != false
                }.map { "${file.parentFile.name}:${it.groupValues[1]}" }.toList()
            }
        assertEquals("plurals without a usable 'other': $bad", emptyList<String>(), bad)
    }

    @Test fun theMatcherCatchesBothOldShapes() {
        assertTrue(plurals.find("""<plurals name="a"><item quantity="one">x</item></plurals>""") != null)
        assertTrue(other.find("""<item quantity="other" />""") == null)
        assertTrue(other.find("""<item quantity="other">5</item>""") != null)
    }
}
