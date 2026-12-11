package com.infiniteroomlabs.yawta.ui

import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiAutomatorTestScope
import androidx.test.uiautomator.Until
import androidx.test.uiautomator.textAsString
import androidx.test.uiautomator.uiAutomator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The end-to-end layer (spec section 11), on a device or an emulator, never on
 * Robolectric: the installed app, started through its launcher entry, shows
 * its launcher label. `am instrument` starts the app in a fresh process, so
 * this is the first activity of that process: the coldest start an
 * instrumented test can make. UiAutomator reads the screen as the system
 * shows it; the Compose rule reads the app's own node tree. Animations are
 * off (`testOptions.animationsDisabled`) and nothing retries.
 */
@RunWith(AndroidJUnit4::class)
class ColdStartTest {
    /** Reads the node tree of the activity the test starts; it starts none itself. */
    @get:Rule
    val compose = createEmptyComposeRule()

    /** The launcher entry carries the label, and a cold start through it shows the label on screen. */
    @Test
    fun happy_a_cold_start_shows_the_launcher_label() =
        uiAutomator {
            val context = instrumentation.targetContext
            val packages = context.packageManager
            val launch = checkNotNull(packages.getLaunchIntentForPackage(context.packageName)) { "no launcher entry" }
            val entry = checkNotNull(packages.resolveActivity(launch, 0)) { "the launcher entry resolves to nothing" }
            // Spec K-14: the launcher shows exactly this label.
            assertEquals(LABEL, entry.loadLabel(packages).toString())

            letTheSystemGoOn()

            // What a launcher does. Not UiAutomator's startApp: it starts
            // activities through a local shell-server socket, and the app's
            // process, which this instrumentation runs in, has no INTERNET
            // permission (spec C-2), so opening that socket fails.
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))

            assertTrue("the app did not come to the foreground", waitForAppToBeVisible(context.packageName, TIMEOUT_MS))
            onElement(TIMEOUT_MS) { textAsString() == LABEL }
            compose.onNodeWithText(LABEL).assertIsDisplayed()
        }

    /**
     * A precondition about the device, not about the app. A slow first boot
     * can leave an "isn't responding" dialog for another process (System UI)
     * in front, and the Gradle managed device keeps it in the snapshot it
     * boots from (spec section 12.1). The dialog covers every window, so the
     * app would never show. Pressing Wait closes it and lets that process go
     * on; a dialog about this app fails the test instead.
     */
    private fun UiAutomatorTestScope.letTheSystemGoOn() {
        val wait = device.findObject(By.res(SYSTEM, "aerr_wait")) ?: return
        val title = device.findObject(By.res(SYSTEM, "alertTitle"))?.text.orEmpty()
        check(LABEL !in title) { "the app is not responding: $title" }
        wait.click()
        check(device.wait(Until.gone(By.res(SYSTEM, "aerr_wait")), TIMEOUT_MS)) { "the dialog '$title' stayed open" }
    }

    private companion object {
        const val LABEL = "yawta"

        // The package of the system's own dialogs.
        const val SYSTEM = "android"

        // A wait returns as soon as its condition holds; this only bounds a
        // slow emulator (software rendering on a CI runner).
        const val TIMEOUT_MS = 30_000L
    }
}
