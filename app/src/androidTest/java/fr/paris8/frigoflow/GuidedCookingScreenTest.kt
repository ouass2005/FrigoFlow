package fr.paris8.frigoflow

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.recipes.*
import fr.paris8.frigoflow.ui.theme.FrigoFlowTheme
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class GuidedCookingScreenTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun state(): RecipeState.Ready {
        val recipes = runBlocking { LocalRecipeRepository(context).load() }
        return RecipeState.Ready(suggestRecipes(recipes, emptyList(), LocalDate.now()), true)
    }
    private fun capture(name: String) {
        val directory = context.cacheDir.resolve("guided-cooking-test").apply { mkdirs() }
        compose.onRoot().captureToImage().asAndroidBitmap().let { bitmap ->
            directory.resolve(name).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    @Test fun collapsedFiltersKeepSelectionAndRestore() {
        val state = state()
        val restore = StateRestorationTester(compose)
        restore.setContent { FrigoFlowTheme { RecipeScreen(state, null, {}, {}, {}) } }
        compose.onNodeWithText("30 min ou moins").assertDoesNotExist()
        capture("compact-recipes.png")
        compose.onNodeWithText("Une recette, un ingrédient…").performTextReplacement("gratin de courgettes")
        compose.onNodeWithText("Une recette, un ingrédient…").performImeAction()
        compose.onNodeWithTag("recipe_filters_toggle").performClick()
        compose.onNodeWithText("30 min ou moins").performClick()
        compose.onNodeWithTag("recipe_filters_toggle").performClick()
        compose.onNodeWithText("Filtres · 1").assertExists()
        compose.onNodeWithText("30 min ou moins").assertDoesNotExist()
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Filtres · 1").assertExists()
        compose.onNodeWithText("30 min ou moins").assertDoesNotExist()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre."))
        compose.onNodeWithText("Aucune recette ne correspond. Essayez un autre mot ou retirez un filtre.").assertIsDisplayed()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Réinitialiser les filtres"))
        compose.onNodeWithText("Réinitialiser les filtres").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("recipe_gratin-courgettes"))
        compose.onNodeWithTag("recipe_gratin-courgettes").assertIsDisplayed()
    }

    @Test fun cookingResumesRestoresAndCompletesSharedChecklist() {
        val state = state()
        val recipe = state.suggestions.single { it.recipe.id == "crepes" }.recipe
        val restore = StateRestorationTester(compose)
        restore.setContent { FrigoFlowTheme { RecipeScreen(state, "crepes", {}, {}, {}) } }
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("cooking_mode_start"))
        compose.onNodeWithTag("cooking_mode_start").performClick()
        compose.onNodeWithTag("cooking_previous").assertIsNotEnabled()
        compose.onNodeWithTag("cooking_step_text").assertTextEquals(recipe.steps[0])
        capture("step-one.png")
        compose.onNodeWithTag("cooking_next").performScrollTo().performClick()
        compose.onNodeWithTag("cooking_step_text").assertTextEquals(recipe.steps[1])
        restore.emulateSavedInstanceStateRestore()
        compose.onNodeWithTag("cooking_step_text").assertTextEquals(recipe.steps[1])
        compose.onNodeWithTag("cooking_previous").performScrollTo().performClick()
        compose.onNodeWithTag("cooking_step_text").assertTextEquals(recipe.steps[0])
        compose.onNodeWithContentDescription("Revenir à la fiche").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasTestTag("cooking_mode_start"))
        compose.onNodeWithTag("cooking_mode_start").performClick()
        compose.onNodeWithTag("cooking_step_text").assertTextEquals(recipe.steps[1])
        for (index in 1..recipe.steps.lastIndex) compose.onNodeWithTag("cooking_next").performScrollTo().performClick()
        compose.onNodeWithText("À table !").assertIsDisplayed()
        capture("finished.png")
        compose.onNodeWithText("Revenir à la fiche").performScrollTo().performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasText("Préparation : ${recipe.steps.size} sur ${recipe.steps.size} étapes"))
        compose.onNodeWithText("Préparation : ${recipe.steps.size} sur ${recipe.steps.size} étapes").assertIsDisplayed()
        compose.onNodeWithText("Recommencer la préparation").performClick()
        compose.onNodeWithTag("recipes_list").performScrollToNode(hasContentDescription("Étape 1 : ${recipe.steps[0]}"))
        compose.onNodeWithContentDescription("Étape 1 : ${recipe.steps[0]}").assertIsOff()
    }
}
