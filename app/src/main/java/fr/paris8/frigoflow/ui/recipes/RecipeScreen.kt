package fr.paris8.frigoflow.ui.recipes

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import fr.paris8.frigoflow.ui.theme.PlateArt
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.recipes.*

@Composable
fun RecipeRoute(foods: FoodRepository, recipes: RecipeRepository, recipeId: String? = null, onBack: () -> Unit, onRecipe: (String) -> Unit = {}, cooking: CookingRepository? = null, onShopping: (() -> Unit)? = null) {
    val factory = remember(foods, recipes, cooking) { viewModelFactory { initializer { RecipeViewModel(foods, recipes, cooking = cooking) } } }
    val vm: RecipeViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val action by vm.action.collectAsStateWithLifecycle()
    RecipeScreen(state, recipeId, onBack, onRecipe, vm::retry, if (cooking != null) vm::favorite else null, if (cooking != null) vm::plan else null, onShopping, action)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeScreen(state: RecipeState, recipeId: String?, onBack: () -> Unit, onRecipe: (String) -> Unit, onRetry: () -> Unit, onFavorite: ((String) -> Unit)? = null, onPlan: ((ShoppingPlan) -> Unit)? = null, onShopping: (() -> Unit)? = null, action: CookingAction = CookingAction()) {
    val selected = (state as? RecipeState.Ready)?.suggestions?.find { it.recipe.id == recipeId }
    var query by rememberSaveable { mutableStateOf("") }
    var quick by rememberSaveable { mutableStateOf(false) }
    var vegetarian by rememberSaveable { mutableStateOf(false) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var matched by rememberSaveable { mutableStateOf(false) }
    var servings by rememberSaveable(recipeId) { mutableIntStateOf(2) }
    var overrides by rememberSaveable(recipeId) { mutableStateOf(hashMapOf<String, Double>()) }
    var editing by rememberSaveable(recipeId) { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    fun changeServings(value: Int) {
        if (value in 1..12) {
            overrides = HashMap(overrides.mapValues { it.value * value / servings })
            servings = value
        }
    }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(if (recipeId == null) R.string.recipes_title else R.string.recipe_detail_title), style = MaterialTheme.typography.titleLarge) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } }, actions = {
            if (onShopping != null) IconButton(onClick = onShopping) { Icon(Icons.Default.ShoppingCart, stringResource(R.string.shopping_title)) }
        }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("recipes_list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (action.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (action.failed) item { Text(stringResource(R.string.cooking_save_error), color = colors.error) }
            if (action.saved) item { Text(stringResource(R.string.shopping_added), color = colors.primary) }
            when (state) {
                RecipeState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                RecipeState.ReadError -> item { Text(stringResource(R.string.recipes_error)); TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) } }
                is RecipeState.Ready -> if (recipeId == null) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.recipe_eyebrow), style = MaterialTheme.typography.labelSmall, color = colors.secondary)
                                Text(stringResource(R.string.recipe_headline), style = MaterialTheme.typography.headlineLarge)
                                Text(stringResource(R.string.recipe_collection_count, state.suggestions.size), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                            PlateArt(Modifier.size(100.dp), 1)
                        }
                    }
                    item {
                        OutlinedTextField(query, onValueChange = { query = it }, label = { Text(stringResource(R.string.recipe_search)) },
                            leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp))
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(quick, onClick = { quick = !quick }, label = { Text(stringResource(R.string.recipe_quick)) })
                            FilterChip(vegetarian, onClick = { vegetarian = !vegetarian }, label = { Text(stringResource(R.string.recipe_vegetarian)) })
                            if (onFavorite != null) FilterChip(favoritesOnly, onClick = { favoritesOnly = !favoritesOnly }, label = { Text(stringResource(R.string.recipe_favorites)) })
                            FilterChip(matched, onClick = { matched = !matched }, label = { Text(stringResource(R.string.recipe_with_fridge)) })
                        }
                    }
                    item { Text(stringResource(when {
                        state.emptyFridge -> R.string.recipes_empty_fridge
                        state.suggestions.none { it.availableCount > 0 } -> R.string.recipes_no_match
                        else -> R.string.recipes_ranking
                    }), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                    if (vegetarian) item { Text(stringResource(R.string.recipe_vegetarian_hint), style = MaterialTheme.typography.bodySmall) }
                    val shown = state.suggestions.filter { suggestion ->
                        (!vegetarian || suggestion.recipe.vegetarian) && (!favoritesOnly || suggestion.recipe.id in state.favorites) && (!quick || suggestion.recipe.minutes <= 30) && (!matched || suggestion.availableCount > 0) &&
                            (query.isBlank() || ingredientName(suggestion.recipe.title + " " + suggestion.recipe.ingredients.joinToString(" ") { it.label }).contains(ingredientName(query)))
                    }
                    if (shown.isEmpty()) item { Text(stringResource(R.string.recipe_no_results)) }
                    items(shown, key = { it.recipe.id }) { suggestion ->
                        Card(onClick = { onRecipe(suggestion.recipe.id) }, colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest), modifier = Modifier.fillMaxWidth().testTag("recipe_${suggestion.recipe.id}")) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(20.dp), color = colors.secondaryContainer) { PlateArt(Modifier.size(76.dp), suggestion.recipe.id.hashCode().mod(9)) }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(suggestion.recipe.title, style = MaterialTheme.typography.titleMedium)
                                    if (onFavorite != null) IconButton(onClick = { onFavorite(suggestion.recipe.id) }, enabled = !action.busy) {
                                        Icon(if (suggestion.recipe.id in state.favorites) Icons.Default.Favorite else Icons.Default.FavoriteBorder, stringResource(if (suggestion.recipe.id in state.favorites) R.string.favorite_remove else R.string.favorite_add, suggestion.recipe.title))
                                    }
                                    RecipeMeta(suggestion.recipe)
                                    Text(stringResource(R.string.recipe_available_count, suggestion.availableCount, suggestion.matches.size), style = MaterialTheme.typography.bodySmall, color = colors.primary)
                                    if (suggestion.urgentCount > 0) Text(pluralStringResource(R.plurals.recipe_urgent_count, suggestion.urgentCount, suggestion.urgentCount), style = MaterialTheme.typography.labelSmall, color = colors.secondary)
                                }
                            }
                        }
                    }
                } else if (selected == null) {
                    item { Text(stringResource(R.string.recipe_not_found)) }
                } else {
                    if (onFavorite != null) item { OutlinedButton(onClick = { onFavorite(selected.recipe.id) }, enabled = !action.busy) { Text(stringResource(if (selected.recipe.id in state.favorites) R.string.favorite_remove else R.string.favorite_add, selected.recipe.title)) } }
                    item {
                        Surface(shape = RoundedCornerShape(28.dp), color = colors.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(stringResource(R.string.recipe_eyebrow), style = MaterialTheme.typography.labelSmall)
                                    Text(selected.recipe.title, style = MaterialTheme.typography.headlineMedium)
                                    Text(stringResource(R.string.recipe_minutes, selected.recipe.minutes), style = MaterialTheme.typography.bodyMedium)
                                }
                                PlateArt(Modifier.size(95.dp), selected.recipe.id.hashCode().mod(9))
                            }
                        }
                    }
                    item {
                        Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(22.dp)) {
                            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(stringResource(R.string.recipe_servings_title), style = MaterialTheme.typography.titleMedium)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FilledTonalIconButton(onClick = { changeServings(servings - 1) }, enabled = servings > 1) { Icon(androidx.compose.ui.res.painterResource(R.drawable.ic_minus), stringResource(R.string.recipe_remove_person)) }
                                    Text(pluralStringResource(R.plurals.recipe_people, servings, servings), modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
                                    FilledTonalIconButton(onClick = { changeServings(servings + 1) }, enabled = servings < 12, modifier = Modifier.testTag("servings_increase")) { Icon(Icons.Default.Add, stringResource(R.string.recipe_add_person)) }
                                }
                                Text(stringResource(R.string.recipe_scaling_hint), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.recipe_ingredients), Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                            if (overrides.isNotEmpty()) TextButton(onClick = { overrides = hashMapOf() }) { Text(stringResource(R.string.recipe_reset_amounts)) }
                        }
                    }
                    items(selected.matches, key = { it.ingredient.id }) { match ->
                        val ingredient = match.ingredient
                        val quantity = overrides[ingredient.id] ?: ingredient.quantity?.let { scaledQuantity(ingredient, selected.recipe.servings, servings) }
                        val amount = quantity?.let { formatRecipeAmount(it, ingredient.unit, ingredient.note) } ?: ingredient.amount
                        Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(18.dp)) {
                            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.recipe_ingredient_amount, ingredient.label, amount), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                                    if (quantity != null) IconButton(onClick = { editing = ingredient.id; draft = quantity.toString() }) { Icon(Icons.Default.Edit, stringResource(R.string.recipe_edit_amount, ingredient.label), Modifier.size(19.dp)) }
                                }
                                if (quantity != null) {
                                    val balance = stockBalance(match, quantity)
                                    Text(when {
                                        balance.sufficient -> stringResource(R.string.stock_sufficient)
                                        !balance.canQuantifyMissing -> stringResource(R.string.stock_unknown)
                                        else -> stringResource(R.string.stock_missing, formatRecipeAmount(balance.missing, balance.required.unit))
                                    }, style = MaterialTheme.typography.bodySmall, color = if (balance.sufficient) colors.primary else colors.secondary)
                                }
                                Text(if (match.available) stringResource(R.string.recipe_present, match.foods.joinToString(", ") { it.name }) else stringResource(R.string.recipe_missing), style = MaterialTheme.typography.bodySmall, color = if (match.available) colors.primary else colors.onSurfaceVariant)
                            }
                        }
                    }
                    if (onPlan != null) item { Button(onClick = { onPlan(makeShoppingPlan(selected.recipe, servings, overrides)) }, enabled = !action.busy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.shopping_add_recipe)) } }
                    item { Text(stringResource(R.string.recipe_quantities_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                    item { Text(stringResource(R.string.recipe_steps), style = MaterialTheme.typography.headlineSmall) }
                    items(selected.recipe.steps.size) { index ->
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(shape = RoundedCornerShape(10.dp), color = colors.primaryContainer) { Text((index + 1).toString(), Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge) }
                            Text(selected.recipe.steps[index], Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    item { Text(stringResource(R.string.recipe_seasoning), style = MaterialTheme.typography.bodySmall) }
                    item { Text(stringResource(R.string.recipe_inventory_note), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant) }
                }
            }
        }
    }
    val ingredient = selected?.recipe?.ingredients?.find { it.id == editing }
    if (ingredient != null) {
        val value = parseRecipeQuantity(draft)
        val valid = value != null
        AlertDialog(onDismissRequest = { editing = null }, title = { Text(ingredient.label) }, text = {
            OutlinedTextField(draft, onValueChange = { draft = it }, label = { Text(stringResource(R.string.recipe_quantity_label)) }, suffix = { if (ingredient.unit.isNotBlank()) Text(ingredient.unit) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), isError = !valid, supportingText = { Text(stringResource(R.string.recipe_amount_help)) }, modifier = Modifier.testTag("recipe_amount_input"))
        }, confirmButton = { TextButton(onClick = { overrides = HashMap(overrides).apply { put(ingredient.id, requireNotNull(value)) }; editing = null }, enabled = valid) { Text(stringResource(R.string.recipe_apply)) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) } })
    }
}

@Composable
private fun RecipeMeta(recipe: Recipe) {
    Text(pluralStringResource(R.plurals.recipe_meta, recipe.servings, recipe.minutes, recipe.servings), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
