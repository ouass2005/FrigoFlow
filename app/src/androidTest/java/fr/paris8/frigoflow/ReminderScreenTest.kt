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

    @Test fun toggleControlsTestButton() {
        val settings = mutableStateOf(ReminderSettings())
        var tests = 0
        compose.setContent {
            FrigoFlowTheme {
                ReminderScreen(ReminderUiState(settings.value), available = true, denied = false, onBack = {},
                    onToggle = { settings.value = settings.value.copy(enabled = it) }, onDays = {},
                    onTest = { tests++ }, onRetry = {}, onSettings = {})
            }
        }
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
        compose.onNodeWithTag("reminder_switch").performClick()
        compose.onNodeWithText("Envoyer une notification de test").performClick()
        compose.runOnIdle { assertEquals(1, tests) }
        compose.onNodeWithTag("reminder_switch").performClick()
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
    }

    @Test fun deniedPermissionShowsSettingsAndKeepsTestDisabled() {
        var opened = 0
        compose.setContent {
            FrigoFlowTheme {
                ReminderScreen(ReminderUiState(ReminderSettings()), available = false, denied = true, onBack = {},
                    onToggle = {}, onDays = {}, onTest = {}, onRetry = {}, onSettings = { opened++ })
            }
        }
        compose.onNodeWithText("Autorisation refusée. Les rappels restent désactivés.").assertIsDisplayed()
        compose.onNodeWithText("Envoyer une notification de test").assertIsNotEnabled()
        compose.onNodeWithText("Ouvrir les réglages Android").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }
}
