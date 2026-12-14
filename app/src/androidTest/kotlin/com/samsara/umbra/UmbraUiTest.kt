package com.samsara.umbra

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.samsara.umbra.engine.ClockEngine
import com.samsara.umbra.ui.DigitalClockWidget
import com.samsara.umbra.ui.theme.NightAccentPalette
import com.samsara.umbra.ui.theme.UmbraTheme
import org.junit.Rule
import org.junit.Test

class UmbraUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun digitalClockWidgetDisplaysFormattedTime() {
        val snapshot = ClockEngine.snapshotFor(1_700_000_000_000L, use24Hour = true)
        composeRule.setContent {
            UmbraTheme(isNightMode = true, nightPalette = NightAccentPalette.CRIMSON) {
                DigitalClockWidget(
                    clock = snapshot,
                    showSeconds = false,
                    isOutlineMode = false
                )
            }
        }
        composeRule.onNodeWithText("${snapshot.hourText}:${snapshot.minuteText}").assertIsDisplayed()
    }
}
