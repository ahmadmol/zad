package com.example.mol.ui

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Edge-to-edge contract: system bars and the IME never cover content or primary actions. */
class EdgeToEdgeInsetsContractTest {

    private val root: File = generateSequence(File(".").canonicalFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").exists() }

    @Test
    fun `activity draws edge to edge and resizes for the keyboard`() {
        assertTrue(File(root, "app/src/main/java/com/example/mol/MainActivity.kt").readText().contains("enableEdgeToEdge()"))
        assertTrue(File(root, "app/src/main/AndroidManifest.xml").readText().contains("android:windowSoftInputMode=\"adjustResize\""))
    }

    @Test
    fun `bottom bar consumes the navigation bar inset`() {
        assertTrue(File(root, "app/src/main/java/com/example/mol/ui/MainScreen.kt").readText().contains("navigationBarsPadding()"))
    }

    @Test
    fun `form screens keep fields and actions above the keyboard`() {
        listOf(
            "ehsan/presentation/AddEhsanScreen.kt",
            "ehsan/presentation/RequestHelpScreen.kt",
            "profile/presentation/EditProfileScreen.kt",
            "goals/DailyGoalsScreen.kt",
            "reminders/RemindersScreen.kt",
            "support/SupportScreen.kt"
        ).forEach { path ->
            val source = File(root, "feature/src/main/java/com/example/feature/$path").readText()
            assertTrue("$path must apply imePadding()", source.contains("imePadding()"))
        }
    }
}
