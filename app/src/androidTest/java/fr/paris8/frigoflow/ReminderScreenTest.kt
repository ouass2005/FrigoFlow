package fr.paris8.frigoflow

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import fr.paris8.frigoflow.notifications.ReminderSettings
import fr.paris8.frigoflow.ui.reminders.ReminderScreen
import fr.paris8.frigoflow.ui.reminders.ReminderUiState
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReminderScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun loadingAndRefreshingDoNotMoveTheSettings() {
        val state = mutableStateOf(ReminderUiState(busy = true))
        compose.setContent {
            FrigoFlowTheme {
                ReminderScreen(
                    state.value,
                    available = true,
                    denied = false,
                    onBack = {},
                    onToggle = {},
                    onDays = {},
                    onTest = {},
                    onRetry = {},
                    onSettings = {},
                )
            }
        }
        val toggle = compose.onNodeWithTag("reminder_switch")
        val slider = compose.onNodeWithTag("reminder_days")
        toggle.assertIsNotEnabled()
        val toggleTop = toggle.fetchSemanticsNode().boundsInRoot.top
        val sliderTop = slider.fetchSemanticsNode().boundsInRoot.top
        compose.runOnIdle { state.value = ReminderUiState(ReminderSettings(enabled = true)) }
        toggle.assertIsEnabled()
        assertEquals(toggleTop, toggle.fetchSemanticsNode().boundsInRoot.top, 0.5f)
        assertEquals(sliderTop, slider.fetchSemanticsNode().boundsInRoot.top, 0.5f)
        compose.runOnIdle { state.value = state.value.copy(busy = true) }
        toggle.assertIsNotEnabled()
        assertEquals(toggleTop, toggle.fetchSemanticsNode().boundsInRoot.top, 0.5f)
        assertEquals(sliderTop, slider.fetchSemanticsNode().boundsInRoot.top, 0.5f)
        compose.runOnIdle { state.value = state.value.copy(busy = false) }
        assertEquals(toggleTop, toggle.fetchSemanticsNode().boundsInRoot.top, 0.5f)
    }

    @Test
    fun toggleControlsTestButton() {
        val settings = mutableStateOf(ReminderSettings())
        var tests = 0
        compose.setContent {
            FrigoFlowTheme {
                ReminderScreen(
                    ReminderUiState(settings.value),
                    available = true,
                    denied = false,
                    onBack = {},
                    onToggle = { settings.value = settings.value.copy(enabled = it) },
                    onDays = {},
                    onTest = { tests++ },
                    onRetry = {},
                    onSettings = {},
                )
            }
        }
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
        compose.onNodeWithTag("reminder_switch").performClick()
        compose.onNodeWithText("Envoyer une notification de test").performClick()
        compose.runOnIdle { assertEquals(1, tests) }
        compose.onNodeWithTag("reminder_switch").performClick()
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
    }

    @Test
    fun deniedPermissionShowsSettingsAndKeepsTestDisabled() {
        var opened = 0
        compose.setContent {
            FrigoFlowTheme {
                ReminderScreen(
                    ReminderUiState(ReminderSettings()),
                    available = false,
                    denied = true,
                    onBack = {},
                    onToggle = {},
                    onDays = {},
                    onTest = {},
                    onRetry = {},
                    onSettings = { opened++ },
                )
            }
        }
        compose
            .onNodeWithText("Autorisation refusée. Les rappels restent désactivés.")
            .assertIsDisplayed()
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
        compose.onNodeWithText("Ouvrir les réglages Android").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }
}
