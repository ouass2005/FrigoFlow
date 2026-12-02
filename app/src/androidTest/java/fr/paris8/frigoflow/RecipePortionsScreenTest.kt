package fr.paris8.frigoflow

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.recipes.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class RecipePortionsScreenTest {
    @get:Rule val compose = createComposeRule()
    @Test fun portionsManualAmountsAndRestoration() {
        val recipes = runBlocking { LocalRecipeRepository(InstrumentationRegistry.getInstrumentation().targetContext).load() }
        val state = RecipeState.Ready(suggestRecipes(recipes, emptyList(), LocalDate.now()), true)
        val restore = StateRestorationTester(compose)
        restore.setContent { FrigoFlowTheme { RecipeScreen(state, "crepes", {}, {}, {}) } }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("servings_increase"))
        compose.onNodeWithTag("servings_increase").performClick().performClick()
        compose.onNodeWithText("4 personnes").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Lait · 500 ml"))
        compose.onNodeWithText("Lait · 500 ml").assertIsDisplayed()
        compose.onNodeWithContentDescription("Ajuster la quantité : Lait").performClick()
        compose.onNodeWithTag("recipe_amount_input").performTextReplacement("600")
        compose.onNodeWithText("Appliquer").performClick()
        compose.onNodeWithText("Lait · 600 ml").assertIsDisplayed()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Lait · 600 ml"))
        compose.onNodeWithText("Lait · 600 ml").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Réinitialiser"))
        compose.onNodeWithText("Réinitialiser").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Lait · 500 ml"))
        compose.onNodeWithText("Lait · 500 ml").assertIsDisplayed()
    }

    @Test fun preparationProgressRestoresAndResets() {
        val recipes = runBlocking { LocalRecipeRepository(InstrumentationRegistry.getInstrumentation().targetContext).load() }
        val state = RecipeState.Ready(suggestRecipes(recipes, emptyList(), LocalDate.now()), true)
        val steps = recipes.single { it.id == "crepes" }.steps
        val restore = StateRestorationTester(compose)
        restore.setContent { FrigoFlowTheme { RecipeScreen(state, "crepes", {}, {}, {}) } }
        val first = "Étape 1 : ${steps.first()}"
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasContentDescription(first))
        compose.onNodeWithContentDescription(first).performClick().assertIsOn()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasContentDescription(first))
        compose.onNodeWithContentDescription(first).assertIsOn()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Préparation : 1 sur ${steps.size} étapes"))
        compose.onNodeWithText("Préparation : 1 sur ${steps.size} étapes").assertIsDisplayed()
        compose.onNodeWithText("Recommencer la préparation").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasContentDescription(first))
        compose.onNodeWithContentDescription(first).assertIsOff()
    }

    @Test fun searchAndQuickFilterAllowEmptyResultsAndRecovery() {
        val recipes = runBlocking { LocalRecipeRepository(InstrumentationRegistry.getInstrumentation().targetContext).load() }
        val state = RecipeState.Ready(suggestRecipes(recipes, emptyList(), LocalDate.now()), true)
        compose.setContent { FrigoFlowTheme { RecipeScreen(state, null, {}, {}, {}) } }
        compose.onNodeWithText("Une recette, un ingrédient…").performTextReplacement("gratin de courgettes")
        compose.onNodeWithText("Une recette, un ingrédient…").performImeAction()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_gratin-courgettes"))
        compose.onNodeWithText("Gratin de courgettes").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_filters_toggle"))
        compose.onNodeWithTag("recipe_filters_toggle").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("30 min ou moins"))
        compose.onNodeWithText("30 min ou moins").performClick()
        compose.onNodeWithText("30 min ou moins").assertIsSelected()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre."))
        compose.onNodeWithText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre.").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("30 min ou moins"))
        compose.onNodeWithText("30 min ou moins").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_gratin-courgettes"))
        compose.onNodeWithText("Gratin de courgettes").assertIsDisplayed()
    }
}
