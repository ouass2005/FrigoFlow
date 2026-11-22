package fr.paris8.frigoflow.navigation

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.ProductLookupRepository
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.scan.ScanRoute
import fr.paris8.frigoflow.ui.scan.ScanViewModel
import kotlinx.serialization.Serializable
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.ui.reminders.ReminderRoute
import fr.paris8.frigoflow.data.recipes.RecipeRepository
import fr.paris8.frigoflow.ui.recipes.RecipeRoute
import fr.paris8.frigoflow.ui.recipes.ShoppingRoute
import fr.paris8.frigoflow.data.recipes.CookingRepository

@Serializable private data object InventoryDestination : NavKey
@Serializable private data object ScanDestination : NavKey
@Serializable private data object ReminderDestination : NavKey
@Serializable private data object RecipesDestination : NavKey
@Serializable private data object ShoppingDestination : NavKey
@Serializable private data class RecipeDestination(val id: String) : NavKey

@Composable
fun AppNavigation(foods: FoodRepository, products: ProductLookupRepository, reminders: ReminderController? = null, recipes: RecipeRepository? = null, cooking: CookingRepository? = null) {
    val stack = rememberNavBackStack(InventoryDestination)
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val factory = remember(products) { viewModelFactory { initializer { ScanViewModel(products, createSavedStateHandle()) } } }
    val scanner: ScanViewModel = viewModel(factory = factory)
    val back = { if (stack.size > 1) { stack.removeLastOrNull(); Unit } }
    val shopping: (() -> Unit)? = if (cooking != null && recipes != null) ({ if (stack.lastOrNull() != ShoppingDestination) stack.add(ShoppingDestination) }) else null
    NavDisplay(
        backStack = stack,
        onBack = back,
        entryProvider = entryProvider {
            entry<InventoryDestination> {
                InventoryRoute(foods, onScan = {
                    if (stack.lastOrNull() == InventoryDestination) {
                        scanner.reset()
                        stack.add(ScanDestination)
                    }
                }, prefillName = pendingName, onPrefillConsumed = { pendingName = null; pendingCategory = null }, prefillCategory = pendingCategory,
                    onReminders = if (reminders != null) ({ if (stack.lastOrNull() == InventoryDestination) stack.add(ReminderDestination) }) else null,
                    onRecipes = if (recipes != null) ({ if (stack.lastOrNull() == InventoryDestination) stack.add(RecipesDestination) }) else null,
                    recipes = recipes, onShopping = shopping)
            }
            entry<ScanDestination> {
                ScanRoute(scanner, onBack = back, onUseName = { name, category ->
                    pendingName = name
                    pendingCategory = category
                    back()
                })
            }
            entry<ReminderDestination> {
                if (reminders != null) ReminderRoute(reminders, onBack = back)
            }
            entry<RecipesDestination> {
                if (recipes != null) RecipeRoute(foods, recipes, onBack = back, onRecipe = { id ->
                    if (stack.lastOrNull() == RecipesDestination) stack.add(RecipeDestination(id))
                }, cooking = cooking, onShopping = shopping)
            }
            entry<RecipeDestination> { destination ->
                if (recipes != null) RecipeRoute(foods, recipes, recipeId = destination.id, onBack = back, cooking = cooking, onShopping = shopping)
            }
            entry<ShoppingDestination> {
                if (recipes != null && cooking != null) ShoppingRoute(foods, recipes, cooking, onBack = back, onBrowse = { if (stack.lastOrNull() == ShoppingDestination) stack.add(RecipesDestination) })
            }
        },
    )
}
