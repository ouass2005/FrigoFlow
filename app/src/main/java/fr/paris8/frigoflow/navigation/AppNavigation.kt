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

@Serializable private data object InventoryDestination : NavKey
@Serializable private data object ScanDestination : NavKey
@Serializable private data object ReminderDestination : NavKey

@Composable
fun AppNavigation(foods: FoodRepository, products: ProductLookupRepository, reminders: ReminderController? = null) {
    val stack = rememberNavBackStack(InventoryDestination)
    var pendingName by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCategory by rememberSaveable { mutableStateOf<String?>(null) }
    val factory = remember(products) { viewModelFactory { initializer { ScanViewModel(products, createSavedStateHandle()) } } }
    val scanner: ScanViewModel = viewModel(factory = factory)
    val back = { if (stack.size > 1) { stack.removeLastOrNull(); Unit } }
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
                    onReminders = if (reminders != null) ({ if (stack.lastOrNull() == InventoryDestination) stack.add(ReminderDestination) }) else null)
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
        },
    )
}
