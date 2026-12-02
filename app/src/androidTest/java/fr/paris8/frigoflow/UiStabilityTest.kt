package fr.paris8.frigoflow

import android.view.WindowInsets
import android.view.inspector.WindowInspector
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.navigation.AppNavigation
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.notifications.ReminderSettings
import fr.paris8.frigoflow.ui.inventory.FoodDialog
import fr.paris8.frigoflow.ui.inventory.SaveResult
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class UiStabilityTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun scrollingTheFormDoesNotDragItsHeaderOrFooter() {
        var closed = false
        var saves = 0
        compose.setContent {
            FrigoFlowTheme {
                FoodDialog(
                    onDismiss = { closed = true },
                    onSave = { _, _, _, _ ->
                        saves++
                        SaveResult.SAVED
                    },
                    onDetailed = {
                        saves++
                        SaveResult.SAVED
                    },
                )
            }
        }
        val header = compose.onNodeWithTag("food_form_header")
        val footer = compose.onNodeWithTag("food_form_save")
        val body = compose.onNodeWithTag("food_form_scroll")
        val initialHeader = header.fetchSemanticsNode().boundsInRoot
        val initialFooter = footer.fetchSemanticsNode().boundsInRoot
        body.performTouchInput {
            down(center)
            moveBy(Offset(0f, height * 0.25f), delayMillis = 250)
        }
        // Check while the finger is still down, before a displaced sheet could spring back.
        assertEquals(initialHeader.top, header.fetchSemanticsNode().boundsInRoot.top, 1f)
        assertEquals(initialFooter.top, footer.fetchSemanticsNode().boundsInRoot.top, 1f)
        body.performTouchInput { up() }
        repeat(4) {
            body.performTouchInput { swipeUp(durationMillis = 100) }
            body.performTouchInput { swipeDown(durationMillis = 100) }
            assertEquals(initialHeader.top, header.fetchSemanticsNode().boundsInRoot.top, 1f)
            assertEquals(initialFooter.top, footer.fetchSemanticsNode().boundsInRoot.top, 1f)
        }
        val name =
            InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.food_name)
        compose
            .onNodeWithText(name)
            .performScrollTo()
            .performClick()
            .performTextInput("Pommes test")
        compose.waitUntil(5_000) {
            var visible = false
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                visible =
                    WindowInspector.getGlobalWindowViews().any {
                        it.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
                    }
            }
            visible
        }
        assertEquals(initialHeader.height, header.fetchSemanticsNode().boundsInRoot.height, 1f)
        assertFalse(closed)
        assertEquals(0, saves)
    }

    @Test
    fun reminderTransitionDoesNotMoveThePageVertically() {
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
        val reminders =
            object : ReminderController {
                override suspend fun read() = ReminderSettings()

                override suspend fun update(settings: ReminderSettings) = error("read-only")

                override fun available() = true

                override suspend fun sendTest() = false
            }
        compose.setContent { FrigoFlowTheme { AppNavigation(foods, products, reminders) } }
        compose.onNodeWithContentDescription("Rappels").assertExists()
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithContentDescription("Rappels").performClick()
            compose.mainClock.advanceTimeBy(32)
            val page = compose.onNodeWithTag("reminder_content")
            val start = page.fetchSemanticsNode().boundsInRoot
            compose.mainClock.advanceTimeBy(48)
            assertEquals(start.top, page.fetchSemanticsNode().boundsInRoot.top, 1f)
            compose.mainClock.advanceTimeBy(160)
            assertEquals(start.top, page.fetchSemanticsNode().boundsInRoot.top, 1f)
            assertEquals(start.height, page.fetchSemanticsNode().boundsInRoot.height, 1f)
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }
}
