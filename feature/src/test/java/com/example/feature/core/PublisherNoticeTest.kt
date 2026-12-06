package com.example.feature.core

import com.example.feature.core.text.PublisherNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublisherNoticeTest {
    private val notice = "#---------------------------\n# Translated Prophetic Hadiths\n# Language: العربية\n" +
        "# Source: https://hadeethenc.com/ar\n# Last update: 2025-11-12 00:00:55 (v1.7.0)\n" +
        "# Check for updates: https://hadeethenc.com/en/check/ar/v1.7.0\n" +
        "# PLEASE DON'T REMOVE THIS IMPORTANT INFORMATION!\n#---------------------------"

    @Test fun `notice becomes a readable footnote and keeps every field`() {
        val out = PublisherNotice.format("شرح الحديث.\n\n$notice")!!
        assertTrue(out.startsWith("شرح الحديث."))
        assertFalse(out.contains("#"))
        listOf("Translated Prophetic Hadiths", "https://hadeethenc.com/ar", "2025-11-12 00:00:55 (v1.7.0)",
            "https://hadeethenc.com/en/check/ar/v1.7.0", "العربية").forEach { assertTrue(it, out.contains(it)) }
    }

    @Test fun `text without a notice is unchanged`() {
        assertEquals("نص عادي", PublisherNotice.format("نص عادي"))
        assertEquals(null, PublisherNotice.format(null))
    }
}
