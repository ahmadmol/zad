package com.example.feature.ui

import com.example.designsystem.component.IhsanHeaderMode
import com.example.designsystem.component.IhsanTopBarStyle
import com.example.designsystem.component.toHeaderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer

class HeaderAndSplashPolishTest {

    private val repoRoot = File(".").canonicalFile.let { dir ->
        generateSequence(dir) { it.parentFile }
            .firstOrNull { File(it, "settings.gradle.kts").exists() }
            ?: dir
    }

    private fun read(relativePath: String): String =
        File(repoRoot, relativePath).readText()

    @Test
    fun `topBar styles map deterministically to Compact and Expanded modes`() {
        assertEquals(IhsanHeaderMode.Expanded, IhsanTopBarStyle.Hero.toHeaderMode())
        assertEquals(IhsanHeaderMode.Compact, IhsanTopBarStyle.Surface.toHeaderMode())
        assertEquals(IhsanHeaderMode.Compact, IhsanTopBarStyle.CompactSkyline.toHeaderMode())
        assertEquals(IhsanHeaderMode.Compact, IhsanTopBarStyle.Minimal.toHeaderMode())
    }

    @Test
    fun `header action enforces minimum 48dp touch target and 12dp rounded container`() {
        val action = read("designsystem/src/main/java/com/example/designsystem/component/IhsanHeaderAction.kt")
        assertTrue(action.contains("size: Dp = 48.dp"))
        assertTrue(action.contains("RoundedCornerShape(12.dp)"))
    }

    @Test
    fun `profile header eliminates duplicate title and trims excessive bottom padding`() {
        val profileComponents = read("feature/src/main/java/com/example/feature/profile/presentation/components/ProfileUiComponents.kt")
        val profileScreen = read("feature/src/main/java/com/example/feature/profile/ProfileScreen.kt")
        assertFalse("Duplicate hero title should be removed from ProfileHeroHeader", profileComponents.contains("مساحتك في إحسان"))
        assertFalse("Duplicate hero subtitle should be removed from ProfileHeroHeader", profileComponents.contains("ملفك وتفضيلاتك على هذا الجهاز"))
        assertFalse("Excessive 70.dp bottom padding should be replaced", profileComponents.contains("bottom = 70.dp"))
        assertTrue("ProfileHeroHeader renders the account title", profileComponents.contains("text = stringResource(R.string.polish_profile_title)"))
        assertFalse("Profile body does not repeat the account title", profileScreen.contains("ProfileTitleHeader()"))
    }

    @Test
    fun `splash uses the transparent wordmark inside the system mask`() {
        val v31Theme = read("app/src/main/res/values-v31/themes.xml")
        assertTrue(v31Theme.contains("@drawable/ihsan_system_splash_wordmark"))
        assertFalse("No dark square icon background color allowed", v31Theme.contains("windowSplashScreenIconBackgroundColor"))
        val legacy = read("app/src/main/res/drawable/ihsan_startup_window.xml")
        assertTrue(legacy.contains("@drawable/ihsan_startup_wordmark"))
        assertTrue(legacy.contains("@color/ihsan_startup_surface"))
        assertTransparentLayer("ihsan_system_splash_wordmark.png", size = 576)
    }

    @Test
    fun `adaptive launcher uses transparent wordmark layers in both color modes`() {
        val launcher = read("app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml")
        val foreground = read("app/src/main/res/drawable/ic_launcher_foreground.xml")
        assertTrue(launcher.contains("@drawable/ihsan_launcher_monochrome"))
        assertTrue(foreground.contains("@drawable/ihsan_launcher_wordmark"))
        assertTransparentLayer("ihsan_launcher_wordmark.png", size = 432)
        assertTransparentLayer("ihsan_launcher_monochrome.png", size = 432)
    }

    private fun assertTransparentLayer(fileName: String, size: Int) {
        val image = File(repoRoot, "app/src/main/res/drawable-nodpi/$fileName").readBytes()
        // The PNG IHDR chunk contains the width, height and color type.
        assertEquals("IHDR", image.decodeToString(12, 16))
        val header = ByteBuffer.wrap(image)
        assertEquals(size, header.getInt(16))
        assertEquals(size, header.getInt(20))
        assertEquals("Expected an RGBA layer", 6, header.get(25).toInt())
    }

    @Test
    fun `quran reader initialLandingDone guard is tied to activeRequestKey`() {
        val readerScreen = read("feature/src/main/java/com/example/feature/quran/presentation/QuranReaderScreen.kt")
        assertTrue(readerScreen.contains("state.activeRequestKey"))
        assertTrue(readerScreen.contains("landedRequestKey == requestIdentity"))
    }
}
