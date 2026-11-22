package fr.paris8.frigoflow.ui.recipes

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
fun RecipeRoute(foods: FoodRepository, recipes: RecipeRepository, recipeId: String? = null, onBack: () -> Unit, onRecipe: (String) -> Unit = {}) {
    val factory = remember(foods, recipes) { viewModelFactory { initializer { RecipeViewModel(foods, recipes) } } }
    val vm: RecipeViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    RecipeScreen(state, recipeId, onBack, onRecipe, vm::retry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeScreen(state: RecipeState, recipeId: String?, onBack: () -> Unit, onRecipe: (String) -> Unit, onRetry: () -> Unit) {
    val selected = (state as? RecipeState.Ready)?.suggestions?.find { it.recipe.id == recipeId }
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(if (recipeId == null) R.string.recipes_title else R.string.recipe_detail_title)) },
        navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("recipes_list"),
            contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            when (state) {
                RecipeState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                RecipeState.ReadError -> item {
                    Text(stringResource(R.string.recipes_error))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
                is RecipeState.Ready -> if (recipeId == null) {
                    item {
                        Text(stringResource(R.string.recipes_intro), style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(8.dp))
                        Text(stringResource(when {
                            state.emptyFridge -> R.string.recipes_empty_fridge
                            state.suggestions.none { it.availableCount > 0 } -> R.string.recipes_no_match
                            else -> R.string.recipes_ranking
                        }), style = MaterialTheme.typography.bodyMedium)
                    }
                    items(state.suggestions, key = { it.recipe.id }) { suggestion ->
                        OutlinedCard(onClick = { onRecipe(suggestion.recipe.id) }, modifier = Modifier.fillMaxWidth().testTag("recipe_${suggestion.recipe.id}")) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(suggestion.recipe.title, style = MaterialTheme.typography.titleMedium)
                                RecipeMeta(suggestion.recipe)
                                Text(stringResource(R.string.recipe_available_count, suggestion.availableCount, suggestion.matches.size))
                                if (suggestion.urgentCount > 0) Text(pluralStringResource(R.plurals.recipe_urgent_count, suggestion.urgentCount, suggestion.urgentCount), color = MaterialTheme.colorScheme.primary)
                                Text(if (suggestion.missingCount == 0) stringResource(R.string.recipe_all_present)
                                    else stringResource(R.string.recipe_missing_preview, suggestion.matches.filterNot { it.available }.joinToString(", ") { it.ingredient.label }))
                            }
                        }
                    }
                } else if (selected == null) {
                    item { Text(stringResource(R.string.recipe_not_found)) }
                } else {
                    item { Text(selected.recipe.title, style = MaterialTheme.typography.headlineMedium); RecipeMeta(selected.recipe) }
                    item { Text(stringResource(R.string.recipe_quantities_note), style = MaterialTheme.typography.bodySmall) }
                    item { Text(stringResource(R.string.recipe_ingredients), style = MaterialTheme.typography.titleLarge) }
                    items(selected.matches, key = { it.ingredient.id }) { match ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(R.string.recipe_ingredient_amount, match.ingredient.label, match.ingredient.amount), style = MaterialTheme.typography.titleMedium)
                            Text(if (match.available) stringResource(R.string.recipe_present, match.foods.joinToString(", ") { it.name })
                                else stringResource(R.string.recipe_missing), color = if (match.available) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    item { Text(stringResource(R.string.recipe_seasoning), style = MaterialTheme.typography.bodySmall) }
                    item { Text(stringResource(R.string.recipe_steps), style = MaterialTheme.typography.titleLarge) }
                    items(selected.recipe.steps.size) { index -> Text(stringResource(R.string.recipe_step, index + 1, selected.recipe.steps[index])) }
                    item { Text(stringResource(R.string.recipe_inventory_note), style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun RecipeMeta(recipe: Recipe) {
    Text(pluralStringResource(R.plurals.recipe_meta, recipe.servings, recipe.minutes, recipe.servings), style = MaterialTheme.typography.bodyMedium)
}
