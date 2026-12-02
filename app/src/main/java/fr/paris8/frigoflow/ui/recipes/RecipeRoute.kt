package fr.paris8.frigoflow.ui.recipes

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*

@Composable
fun RecipeRoute(
    foods: FoodRepository,
    recipes: RecipeRepository,
    recipeId: String? = null,
    onBack: () -> Unit,
    onRecipe: (String) -> Unit = {},
    cooking: CookingRepository? = null,
    onShopping: (() -> Unit)? = null,
) {
    val factory =
        remember(foods, recipes, cooking) {
            viewModelFactory { initializer { RecipeViewModel(foods, recipes, cooking = cooking) } }
        }
    val vm: RecipeViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    RecipeScreen(
        state,
        recipeId,
        onBack,
        onRecipe,
        vm::retry,
        if (cooking != null) vm::favorite else null,
        if (cooking != null) vm::plan else null,
        onShopping,
        action,
    )
}
