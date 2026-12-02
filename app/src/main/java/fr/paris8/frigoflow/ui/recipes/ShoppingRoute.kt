package fr.paris8.frigoflow.ui.recipes

import android.content.Intent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*
import kotlinx.coroutines.flow.*

@Composable
fun ShoppingRoute(
    foods: FoodRepository,
    recipes: RecipeRepository,
    cooking: CookingRepository,
    onBack: () -> Unit,
    onBrowse: () -> Unit,
) {
    val factory =
        remember(foods, recipes, cooking) {
            viewModelFactory { initializer { ShoppingViewModel(foods, recipes, cooking) } }
        }
    val vm: ShoppingViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val ready = state as? ShoppingState.Ready
    val title = stringResource(R.string.shopping_share_title)
    val verify = stringResource(R.string.shopping_share_verify)
    val chooser = stringResource(R.string.shopping_share)
    val onShare: (() -> Unit)? =
        if (ready != null && ready.needs.any { it.key !in ready.saved.checked })
            ({
                val text = shoppingShareText(ready.needs, ready.saved.checked, title, verify)
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, text),
                        chooser,
                    ),
                )
            })
        else null
    ShoppingScreen(
        state,
        action,
        onBack,
        onBrowse,
        vm::retry,
        vm::check,
        vm::remove,
        vm::clear,
        onShare,
    )
}
