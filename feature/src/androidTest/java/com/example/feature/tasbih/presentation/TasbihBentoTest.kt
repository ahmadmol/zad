package com.example.feature.tasbih.presentation

import android.os.ParcelFileDescriptor
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.example.designsystem.theme.IhsanTheme
import org.junit.After
import org.junit.Rule
import org.junit.Test

class TasbihBentoTest {
    @get:Rule val compose = createEmptyComposeRule()
    private var activity: ComponentActivity? = null

    @After fun closeHost() {
        compose.runOnUiThread { activity?.finish() }
    }

    @Test fun counterStartsTheNextRoundInLightTheme() {
        composeCounter(dark = false)
        assertCounter()
    }

    @Test fun counterStartsTheNextRoundInDarkTheme() {
        composeCounter(dark = true)
        assertCounter()
    }

    private fun composeCounter(dark: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val testPackage = instrumentation.targetContext.packageName
        check(testPackage == "com.example.feature.test")
        // The OEM can deny ActivityScenario's background activity launch on a USB device.
        val launch = instrumentation.uiAutomation.executeShellCommand(
            "am start -W -n $testPackage/androidx.activity.ComponentActivity"
        )
        val launchResult = ParcelFileDescriptor.AutoCloseInputStream(launch).bufferedReader().use { it.readText() }
        val deadline = SystemClock.elapsedRealtime() + 12_000
        while (activity == null && SystemClock.elapsedRealtime() < deadline) {
            compose.runOnUiThread {
                activity = ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                    .filterIsInstance<ComponentActivity>().singleOrNull()
            }
            if (activity == null) SystemClock.sleep(150)
        }
        val host = checkNotNull(activity) { "Compose test host could not resume: $launchResult" }
        compose.runOnUiThread {
            host.setContent {
                IhsanTheme(darkTheme = dark) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        var count by remember { mutableIntStateOf(32) }
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            TasbihCounter(count % 33, 33) { count++ }
                        }
                    }
                }
            }
        }
    }

    private fun assertCounter() {
        val counter = compose.onNodeWithContentDescription("عداد التسبيح")
        counter.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "32 من 33"))
        counter.performClick()
        counter.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "0 من 33"))
        counter.performClick()
        counter.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "1 من 33"))
    }
}
