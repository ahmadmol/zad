package com.example.feature.dashboard

import com.example.feature.dashboard.presentation.components.ihsanServices
import com.example.feature.dashboard.presentation.components.matchingServices
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The services page is a searchable list; these cover what the list is built from. */
class ServiceGridLayoutTest {
    @Test fun `an empty search lists every service once`() {
        assertEquals(ihsanServices, matchingServices(""))
        assertEquals(ihsanServices.size, ihsanServices.distinctBy { it.route }.size)
    }

    @Test fun `services of one group stay together so each group has one title`() {
        val groups = ihsanServices.map { it.group }
        assertEquals(groups.distinct().size, groups.zipWithNext().count { (a, b) -> a != b } + 1)
    }

    @Test fun `contributions are found by their old and new names`() {
        listOf("مساهماتي", "مجتمع إحسان", "صدقه").forEach { query ->
            assertTrue(query, matchingServices(query).any { it.route == "donations" })
        }
        assertTrue(matchingServices("كلمة غير موجودة").isEmpty())
    }
}
