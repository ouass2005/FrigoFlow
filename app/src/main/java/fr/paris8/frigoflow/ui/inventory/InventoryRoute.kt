package fr.paris8.frigoflow.ui.inventory

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.data.FoodRepository

@Composable
fun InventoryRoute(
    repository: FoodRepository,
    onScan: (() -> Unit)? = null,
    prefillName: String? = null,
    onPrefillConsumed: () -> Unit = {},
    prefillCategory: String? = null,
    onReminders: (() -> Unit)? = null,
    onRecipes: (() -> Unit)? = null,
    recipes: fr.paris8.frigoflow.data.recipes.RecipeRepository? = null,
    onShopping: (() -> Unit)? = null,
    prefillBrand: String? = null,
    onBackup: (() -> Unit)? = null,
) {
    val factory =
        remember(repository, recipes) {
            viewModelFactory { initializer { InventoryViewModel(repository, recipes = recipes) } }
        }
    val vm: InventoryViewModel = viewModel(factory = factory)
    val ingredientOptions by vm.ingredientOptions.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    InventoryScreen(
        state = state,
        onAdd = vm::add,
        onUpdate = vm::update,
        onDelete = vm::delete,
        onRetry = vm::retry,
        onScan = onScan,
        prefillName = prefillName,
        onPrefillConsumed = onPrefillConsumed,
        prefillCategory = prefillCategory,
        onReminders = onReminders,
        onRecipes = onRecipes,
        onShopping = onShopping,
        ingredientOptions = ingredientOptions,
        onSaveDetailed = if (recipes != null) vm::saveDetailed else null,
        prefillBrand = prefillBrand,
        onRestore = vm::restore,
        onBackup = onBackup,
        lastAdded = { vm.lastAdded.value },
    )
}
