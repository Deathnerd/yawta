package com.infiniteroomlabs.yawta.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.infiniteroomlabs.yawta.YawtaApplication
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The launcher activity on Robolectric. */
@RunWith(AndroidJUnit4::class)
class MainActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun happy_launching_the_app_shows_its_name() {
        val activity = compose.activity

        // Spec K-14 locks the launcher label to this literal.
        compose.onNodeWithText("yawta").assertIsDisplayed()
        assertEquals("yawta", activity.applicationInfo.loadLabel(activity.packageManager).toString())
        assertNotNull((activity.application as YawtaApplication).container)
    }
}
