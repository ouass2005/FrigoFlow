package fr.paris8.frigoflow

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.recipes.*
import fr.paris8.frigoflow.ui.backup.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class FinishingScreenTest {
    @get:Rule val compose = createComposeRule()
    private class Foods : FoodRepository {
        override val foods = MutableStateFlow<List<Food>>(emptyList())
        override suspend fun add(food: Food) { foods.value += food }
        override suspend fun update(food: Food): Boolean { foods.value = foods.value.map { if (it.id == food.id) food else it }; return true }
        override suspend fun delete(id: String) = false
    }
    @Test fun addedProductCanBeCorrectedFromConfirmation() {
        val foods = Foods()
        compose.setContent { FrigoFlowTheme { InventoryRoute(foods) } }
        compose.onNodeWithText("Ajouter un produit").performClick()
        compose.onNodeWithText("Nom du produit").performTextReplacement("Pomme test")
        compose.onNodeWithTag("category_picker").performScrollTo().performClick()
        compose.onNodeWithText("Fruits et légumes").performScrollTo().performClick()
        compose.onNodeWithText("Enregistrer").performClick()
        compose.onNodeWithText("Produit ajouté : Pomme test.").assertIsDisplayed()
        val id = foods.foods.value.single().id
        compose.onNodeWithText("Modifier").performClick()
        compose.onNodeWithText("Nom du produit").performTextReplacement("Pommes test")
        compose.onNodeWithText("Enregistrer").performClick()
        compose.waitUntil(10_000) { foods.foods.value.single().name == "Pommes test" }
        assertEquals(id, foods.foods.value.single().id)
        assertEquals(1, foods.foods.value.size)
    }
    @Test fun recipeExplainsMatchesAndUrgencyWithoutClaimingQuantities() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val recipes = runBlocking { LocalRecipeRepository(context).load() }
        val foods = listOf(Food(name = "lait", category = "Frais", quantity = 1, expiry = LocalDate.now().plusDays(1)), Food(name = "farine", category = "Épicerie", quantity = 1, expiry = LocalDate.now().minusDays(1)))
        val state = RecipeState.Ready(suggestRecipes(recipes, foods, LocalDate.now()), false)
        compose.setContent { FrigoFlowTheme { RecipeScreen(state, "crepes", {}, {}, {}) } }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Pourquoi cette idée ?"))
        compose.onNodeWithText("Dans votre frigo : Lait.").assertIsDisplayed()
        compose.onNodeWithText("À utiliser en priorité : Lait.").assertIsDisplayed()
        compose.onNodeWithText("Correspondance par ingrédient ; les quantités restent à vérifier dans la fiche.").assertIsDisplayed()
    }
    @Test fun backupConfirmationCanBeCancelledAndBusyActionsAreDisabled() {
        var state by mutableStateOf(BackupState(previewCount = 2))
        var confirmations = 0
        compose.setContent { FrigoFlowTheme { BackupScreen(state, {}, {}, {}, { confirmations++; state = BackupState(busy = true) }, { state = BackupState() }) } }
        compose.onNodeWithText("Annuler").performClick()
        assertEquals(0, confirmations)
        compose.runOnIdle { state = BackupState(previewCount = 2) }
        compose.onNodeWithText("Ajouter les produits absents").performClick()
        assertEquals(1, confirmations)
        compose.onNodeWithText("Enregistrer mon frigo").assertIsNotEnabled()
        compose.onNodeWithText("Choisir une sauvegarde").assertIsNotEnabled()
    }
    @Test fun systemFilePickersCanBeCancelledWithoutChangingInventory() {
        val foods = Foods()
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        compose.setContent { FrigoFlowTheme { BackupRoute(foods, {}) } }
        for (label in listOf("Enregistrer mon frigo", "Choisir une sauvegarde")) {
            compose.onNodeWithText(label).performClick()
            compose.waitUntil(10_000) { automation.rootInActiveWindow?.packageName?.toString()?.contains("documentsui") == true }
            assertTrue(automation.performGlobalAction(android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK))
            compose.waitUntil(10_000) { automation.rootInActiveWindow?.packageName?.toString() == "fr.paris8.frigoflow" }
            compose.onNodeWithText("Enregistrer mon frigo").assertIsDisplayed()
        }
        assertTrue(foods.foods.value.isEmpty())
    }
    @Test fun captureBackupAndExplanationAcrossThemes() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val recipes = runBlocking { LocalRecipeRepository(context).load() }
        val ready = RecipeState.Ready(suggestRecipes(recipes, listOf(Food(name = "lait", category = "Frais", quantity = 1, expiry = LocalDate.now().plusDays(1))), LocalDate.now()), false)
        var dark by mutableStateOf(false)
        var detail by mutableStateOf(false)
        compose.setContent { FrigoFlowTheme(darkTheme = dark) {
            if (detail) RecipeScreen(ready, "crepes", {}, {}, {}) else BackupScreen(BackupState(), {}, {}, {}, {}, {})
        } }
        val directory = context.cacheDir.resolve("finishing-visual-test").apply { mkdirs() }
        fun capture(name: String) { compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap -> directory.resolve(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
        compose.onNodeWithText("Enregistrer mon frigo").assertIsDisplayed()
        capture("backup-light.png")
        compose.runOnIdle { dark = true }
        compose.onNodeWithText("Choisir une sauvegarde").assertIsDisplayed()
        capture("backup-dark.png")
        compose.runOnIdle { dark = false; detail = true }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Pourquoi cette idée ?"))
        compose.onNodeWithText("Dans votre frigo : Lait.").assertIsDisplayed()
        capture("recipe-explanation.png")
    }
}
