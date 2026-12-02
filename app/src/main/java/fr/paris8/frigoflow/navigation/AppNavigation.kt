package fr.paris8.frigoflow.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.metadata
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.ProductLookupRepository
import fr.paris8.frigoflow.data.recipes.CookingRepository
import fr.paris8.frigoflow.data.recipes.RecipeRepository
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.ui.inventory.InventoryRoute
import fr.paris8.frigoflow.ui.recipes.RecipeRoute
import fr.paris8.frigoflow.ui.recipes.ShoppingRoute
import fr.paris8.frigoflow.ui.reminders.ReminderRoute
import fr.paris8.frigoflow.ui.reminders.ReminderViewModel
import fr.paris8.frigoflow.ui.scan.ScanRoute
import fr.paris8.frigoflow.ui.scan.ScanViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable private data object InventoryDestination : NavKey

@Serializable private data object ScanDestination : NavKey

@Serializable private data object ReminderDestination : NavKey

@Serializable private data object RecipesDestination : NavKey

@Serializable private data object ShoppingDestination : NavKey

@Serializable private data object BackupDestination : NavKey

@Serializable private data class RecipeDestination(val id: String) : NavKey

@Composable
fun AppNavigation(
    foods: FoodRepository,
    products: ProductLookupRepository,
    reminders: ReminderController? = null,
    recipes: RecipeRepository? = null,
    cooking: CookingRepository? = null,
) {
    val stack = rememberNavBackStack(InventoryDestination)
    val scope = rememberCoroutineScope()
    val reminderModel: ReminderViewModel? =
        if (reminders != null) {
            val reminderFactory =
                remember(reminders) {
                    viewModelFactory { initializer { ReminderViewModel(reminders) } }
                }
            viewModel(factory = reminderFactory)
        } else null
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingBrand by rememberSaveable { mutableStateOf<String?>(null) }
    val factory =
        remember(products) {
            viewModelFactory { initializer { ScanViewModel(products, createSavedStateHandle()) } }
        }
    val scanner: ScanViewModel = viewModel(factory = factory)
    val back = {
        if (stack.size > 1) {
            stack.removeLastOrNull()
            Unit
        }
    }
    val shopping: (() -> Unit)? =
        if (cooking != null && recipes != null)
            ({ if (stack.lastOrNull() != ShoppingDestination) stack.add(ShoppingDestination) })
        else null
    Surface(
        modifier = Modifier.fillMaxSize().testTag("navigation_surface"),
        color = MaterialTheme.colorScheme.background,
    ) {
        NavDisplay(
            modifier = Modifier.fillMaxSize(),
            backStack = stack,
            onBack = back,
            transitionSpec = { fadeTransition() },
            popTransitionSpec = { fadeTransition() },
            predictivePopTransitionSpec = { fadeTransition() },
            entryProvider =
                entryProvider {
                    entry<InventoryDestination> {
                        InventoryRoute(
                            foods,
                            onScan = {
                                if (stack.lastOrNull() == InventoryDestination) {
                                    scanner.reset()
                                    stack.add(ScanDestination)
                                }
                            },
                            prefillName = pendingName,
                            onPrefillConsumed = {
                                pendingName = null
                                pendingCategory = null
                                pendingBrand = null
                            },
                            prefillCategory = pendingCategory,
                            prefillBrand = pendingBrand,
                            onReminders =
                                if (reminderModel != null)
                                    ({
                                        scope.launch {
                                            reminderModel.awaitInitialRead()
                                            if (stack.lastOrNull() == InventoryDestination)
                                                stack.add(ReminderDestination)
                                        }
                                        Unit
                                    })
                                else null,
                            onRecipes =
                                if (recipes != null)
                                    ({
                                        if (stack.lastOrNull() == InventoryDestination)
                                            stack.add(RecipesDestination)
                                    })
                                else null,
                            recipes = recipes,
                            onShopping = shopping,
                            onBackup = {
                                if (stack.lastOrNull() == InventoryDestination)
                                    stack.add(BackupDestination)
                            },
                        )
                    }
                    entry<ScanDestination> {
                        ScanRoute(
                            scanner,
                            onBack = back,
                            onUseName = { name, category, brand ->
                                pendingName = name
                                pendingCategory = category
                                pendingBrand = brand
                                back()
                            },
                        )
                    }
                    entry<ReminderDestination>(
                        metadata =
                            metadata {
                                put(NavDisplay.TransitionKey) { immediateTransition() }
                                put(NavDisplay.PopTransitionKey) { immediateTransition() }
                                put(NavDisplay.PredictivePopTransitionKey) { immediateTransition() }
                            },
                    ) {
                        if (reminders != null && reminderModel != null)
                            ReminderRoute(
                                reminders,
                                onBack = back,
                                providedViewModel = reminderModel,
                            )
                    }
                    entry<RecipesDestination> {
                        if (recipes != null)
                            RecipeRoute(
                                foods,
                                recipes,
                                onBack = back,
                                onRecipe = { id ->
                                    if (stack.lastOrNull() == RecipesDestination)
                                        stack.add(RecipeDestination(id))
                                },
                                cooking = cooking,
                                onShopping = shopping,
                            )
                    }
                    entry<RecipeDestination> { destination ->
                        if (recipes != null)
                            RecipeRoute(
                                foods,
                                recipes,
                                recipeId = destination.id,
                                onBack = back,
                                cooking = cooking,
                                onShopping = shopping,
                            )
                    }
                    entry<ShoppingDestination> {
                        if (recipes != null && cooking != null)
                            ShoppingRoute(
                                foods,
                                recipes,
                                cooking,
                                onBack = back,
                                onBrowse = {
                                    if (stack.lastOrNull() == ShoppingDestination)
                                        stack.add(RecipesDestination)
                                },
                            )
                    }
                    entry<BackupDestination> {
                        fr.paris8.frigoflow.ui.backup.BackupRoute(foods, onBack = back)
                    }
                },
        )
    }
}

private fun fadeTransition() = fadeIn(tween(140)) togetherWith fadeOut(tween(140))

private fun immediateTransition() = EnterTransition.None togetherWith ExitTransition.None
