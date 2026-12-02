package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.notifications.ReminderSettings
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ReminderOpeningTest {
    @get:Rule val compose = createComposeRule()
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private class Reminders(private val load: suspend () -> ReminderSettings) : ReminderController {
        val reads = AtomicInteger()

        override suspend fun read(): ReminderSettings {
            reads.incrementAndGet()
            return load()
        }

        override suspend fun update(settings: ReminderSettings) = error("read-only")

        override fun available() = true

        override suspend fun sendTest() = false
    }

    private fun start(reminders: ReminderController) {
        val foods =
            object : FoodRepository {
                override val foods = MutableStateFlow<List<Food>>(emptyList())

                override suspend fun add(food: Food) = error("read-only")

                override suspend fun update(food: Food): Boolean = error("read-only")

                override suspend fun delete(id: String): Boolean = error("read-only")
            }
        val products =
            object : ProductLookupRepository {
                override suspend fun lookup(barcode: String) = LookupResult.NotFound
            }
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, products, reminders) } }
    }

    @Test
    fun firstFrameUsesRealSettingsAndReturningDoesNotReloadThem() {
        val loaded = CompletableDeferred<ReminderSettings>()
        val reminders = Reminders { loaded.await() }
        start(reminders)
        compose.waitUntil(5_000) { reminders.reads.get() == 1 }
        compose.onNodeWithContentDescription("Rappels").performClick()
        compose.onAllNodesWithTag("reminder_switch").assertCountEquals(0)
        loaded.complete(ReminderSettings(enabled = true, daysBefore = 6))
        compose.waitUntil(5_000) {
            compose.onAllNodesWithTag("reminder_switch").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("reminder_switch").assertIsOn().assertIsEnabled()
        compose
            .onNodeWithText(context.resources.getQuantityString(R.plurals.reminder_days, 6, 6))
            .assertIsDisplayed()
        assertEquals(1, reminders.reads.get())
        compose.onNodeWithContentDescription("Retour").performClick()
        compose.onNodeWithContentDescription("Rappels").performClick()
        compose.onNodeWithTag("reminder_switch").assertIsOn().assertIsEnabled()
        assertEquals(1, reminders.reads.get())
    }

    @Test
    fun failedInitialReadStillOpensTheErrorAndCanBeRetried() {
        var fail = true
        val reminders = Reminders {
            if (fail) error("unavailable")
            ReminderSettings(enabled = true, daysBefore = 6)
        }
        start(reminders)
        compose.onNodeWithContentDescription("Rappels").performClick()
        compose.waitUntil(5_000) {
            compose
                .onAllNodesWithText(context.getString(R.string.reminder_save_error))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        compose.onNodeWithTag("reminder_switch").assertIsNotEnabled()
        compose.runOnIdle { fail = false }
        compose.onNodeWithText(context.getString(R.string.retry)).performClick()
        compose.waitUntil(5_000) {
            runCatching { compose.onNodeWithTag("reminder_switch").assertIsEnabled() }.isSuccess
        }
        compose.onNodeWithTag("reminder_switch").assertIsOn()
        assertEquals(2, reminders.reads.get())
    }
}
