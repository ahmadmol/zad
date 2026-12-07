package com.example.feature.core

import com.example.feature.core.util.storeListingWebUrl
import org.junit.Assert.assertEquals
import org.junit.Test

class StoreListingTest {
    @Test
    fun `web listing uses the installed package id`() {
        assertEquals(
            "https://play.google.com/store/apps/details?id=com.ihsan.app",
            storeListingWebUrl("com.ihsan.app")
        )
    }
}
