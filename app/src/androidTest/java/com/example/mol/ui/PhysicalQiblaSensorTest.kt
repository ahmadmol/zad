package com.example.mol.ui

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.feature.qibla.util.QiblaManager
import com.example.mol.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PhysicalQiblaSensorTest {
    @Test fun compassReceivesAValidHeadingFromThePhoneSensors() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch(MainActivity::class.java).use {
            val compass = QiblaManager(context)
            assertTrue("This check requires a phone with a compass", compass.hasCompassSensors)
            val heading = runBlocking { withTimeout(10_000) { compass.getRotationFlow().first() } }
            assertTrue(heading.isFinite() && heading >= 0f && heading < 360f)
        }
    }
}
