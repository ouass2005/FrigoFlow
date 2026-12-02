package fr.paris8.frigoflow.ui.recipes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.recipes.*
import fr.paris8.frigoflow.ui.theme.PlateArt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeScreen(
    state: RecipeState,
    recipeId: String?,
    onBack: () -> Unit,
    onRecipe: (String) -> Unit,
    onRetry: () -> Unit,
    onFavorite: ((String) -> Unit)? = null,
    onPlan: ((ShoppingPlan) -> Unit)? = null,
    onShopping: (() -> Unit)? = null,
    action: CookingAction = CookingAction(),
) {
    val selected = (state as? RecipeState.Ready)?.suggestions?.find { it.recipe.id == recipeId }
    var query by rememberSaveable { mutableStateOf("") }
    var quick by rememberSaveable { mutableStateOf(false) }
    var vegetarian by rememberSaveable { mutableStateOf(false) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var urgentOnly by rememberSaveable { mutableStateOf(false) }
    var sufficientOnly by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    var matched by rememberSaveable { mutableStateOf(false) }
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
    val activeFilters =
        listOf(quick, vegetarian, favoritesOnly, urgentOnly, sufficientOnly, matched).count { it }
    var servings by rememberSaveable(recipeId) { mutableIntStateOf(2) }
    var overrides by
        rememberSaveable(recipeId, stateSaver = recipeAmountsSaver) {
            mutableStateOf<Map<String, Double>>(emptyMap())
        }
    var completedSteps by
        rememberSaveable(recipeId, stateSaver = recipeStepsSaver) {
            mutableStateOf<Set<Int>>(emptySet())
        }
    var cookingMode by rememberSaveable(recipeId) { mutableStateOf(false) }
    var cookingStep by rememberSaveable(recipeId) { mutableIntStateOf(0) }
    var editing by rememberSaveable(recipeId) { mutableStateOf<String?>(null) }
    var draft by rememberSaveable { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme
    fun changeServings(value: Int) {
        if (value in 1..12) {
            overrides = overrides.mapValues { it.value * value / servings }
            servings = value
        }
    }
    if (cookingMode && selected != null && selected.recipe.steps.isNotEmpty()) {
        RecipeCookingMode(
            selected.recipe,
            servings,
            cookingStep,
            completedSteps.size,
            onClose = { cookingMode = false },
            onPrevious = { cookingStep = (cookingStep - 1).coerceAtLeast(0) },
            onNext = {
                completedSteps = completedSteps + cookingStep
                cookingStep = (cookingStep + 1).coerceAtMost(selected.recipe.steps.size)
            },
        )
        return
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        stringResource(
                            if (recipeId == null) R.string.recipes_title
                            else R.string.recipe_detail_title,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (onShopping != null)
                        IconButton(onClick = onShopping) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                stringResource(R.string.shopping_title),
                            )
                        }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).imePadding().testTag("recipes_list"),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (action.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (action.failed)
                item { Text(stringResource(R.string.cooking_save_error), color = colors.error) }
            if (action.saved)
                item { Text(stringResource(R.string.shopping_added), color = colors.primary) }
            when (state) {
                RecipeState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                RecipeState.ReadError ->
                    item {
                        Text(stringResource(R.string.recipes_error))
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                is RecipeState.Ready ->
                    if (recipeId == null) {
                        item {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        stringResource(R.string.recipe_eyebrow),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.secondary,
                                    )
                                    Text(
                                        stringResource(R.string.recipe_compact_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                    Text(
                                        stringResource(
                                            R.string.recipe_collection_count,
                                            state.suggestions.size,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.onSurfaceVariant,
                                    )
                                }
                                PlateArt(Modifier.size(58.dp), 1)
                            }
                        }
                        item {
                            OutlinedTextField(
                                query,
                                onValueChange = { query = it },
                                label = { Text(stringResource(R.string.recipe_search)) },
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                                leadingIcon = { Icon(Icons.Default.Search, null) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                            )
                            OutlinedButton(
                                onClick = {
                                    filtersExpanded = !filtersExpanded
                                    keyboard?.hide()
                                },
                                modifier =
                                    Modifier.padding(top = 8.dp).testTag("recipe_filters_toggle"),
                            ) {
                                Icon(
                                    androidx.compose.ui.res.painterResource(R.drawable.ic_filters),
                                    null,
                                    Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    stringResource(
                                        if (activeFilters == 0) R.string.recipe_filters
                                        else R.string.recipe_filters_active,
                                        activeFilters,
                                    ),
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.ArrowDropDown,
                                    stringResource(
                                        if (filtersExpanded) R.string.recipe_filters_hide
                                        else R.string.recipe_filters_show,
                                    ),
                                    Modifier.rotate(if (filtersExpanded) 180f else 0f),
                                )
                            }
                            AnimatedVisibility(filtersExpanded) {
                                FlowRow(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    FilterChip(
                                        urgentOnly,
                                        onClick = { urgentOnly = !urgentOnly },
                                        label = { Text(stringResource(R.string.filter_urgent)) },
                                    )
                                    FilterChip(
                                        sufficientOnly,
                                        onClick = { sufficientOnly = !sufficientOnly },
                                        label = {
                                            Text(stringResource(R.string.recipe_sufficient_filter))
                                        },
                                    )
                                    FilterChip(
                                        quick,
                                        onClick = { quick = !quick },
                                        label = { Text(stringResource(R.string.recipe_quick)) },
                                    )
                                    FilterChip(
                                        vegetarian,
                                        onClick = { vegetarian = !vegetarian },
                                        label = {
                                            Text(stringResource(R.string.recipe_vegetarian))
                                        },
                                    )
                                    if (onFavorite != null)
                                        FilterChip(
                                            favoritesOnly,
                                            onClick = { favoritesOnly = !favoritesOnly },
                                            label = {
                                                Text(stringResource(R.string.recipe_favorites))
                                            },
                                        )
                                    FilterChip(
                                        matched,
                                        onClick = { matched = !matched },
                                        label = {
                                            Text(stringResource(R.string.recipe_with_fridge))
                                        },
                                    )
                                }
                            }
                        }
                        item {
                            Text(
                                stringResource(
                                    when {
                                        state.emptyFridge -> R.string.recipes_empty_fridge
                                        state.suggestions.none { it.availableCount > 0 } ->
                                            R.string.recipes_no_match
                                        else -> R.string.recipes_ranking
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        if (vegetarian)
                            item {
                                Text(
                                    stringResource(R.string.recipe_vegetarian_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        if (sufficientOnly)
                            item {
                                Text(
                                    stringResource(R.string.recipe_sufficient_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        if (
                            query.isNotBlank() ||
                                quick ||
                                matched ||
                                vegetarian ||
                                favoritesOnly ||
                                urgentOnly ||
                                sufficientOnly
                        )
                            item {
                                TextButton(
                                    onClick = {
                                        query = ""
                                        quick = false
                                        matched = false
                                        vegetarian = false
                                        favoritesOnly = false
                                        urgentOnly = false
                                        sufficientOnly = false
                                        keyboard?.hide()
                                    },
                                ) {
                                    Text(stringResource(R.string.recipe_clear_filters))
                                }
                            }
                        val shown =
                            filterRecipes(
                                state.suggestions,
                                RecipeFilters(
                                    query,
                                    quick,
                                    matched,
                                    vegetarian,
                                    favoritesOnly,
                                    urgentOnly,
                                    sufficientOnly,
                                ),
                                state.favorites,
                            )
                        if (shown.isEmpty())
                            item { Text(stringResource(R.string.recipe_no_results)) }
                        items(shown, key = { it.recipe.id }) { suggestion ->
                            RecipeSuggestionCard(
                                suggestion = suggestion,
                                favorite = suggestion.recipe.id in state.favorites,
                                busy = action.busy,
                                onOpen = {
                                    keyboard?.hide()
                                    onRecipe(suggestion.recipe.id)
                                },
                                onFavorite =
                                    onFavorite?.let { favorite ->
                                        { favorite(suggestion.recipe.id) }
                                    },
                            )
                        }
                    } else if (selected == null) {
                        item { Text(stringResource(R.string.recipe_not_found)) }
                    } else {
                        if (onFavorite != null)
                            item {
                                OutlinedButton(
                                    onClick = { onFavorite(selected.recipe.id) },
                                    enabled = !action.busy,
                                ) {
                                    Text(
                                        stringResource(
                                            if (selected.recipe.id in state.favorites)
                                                R.string.favorite_remove
                                            else R.string.favorite_add,
                                            selected.recipe.title,
                                        ),
                                    )
                                }
                            }
                        item {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = colors.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    RecipePhoto(
                                        selected.recipe.id,
                                        Modifier.fillMaxWidth().height(220.dp),
                                    )
                                    Column(
                                        Modifier.padding(20.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            selected.recipe.title,
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                        RecipeDescription(selected.recipe.id)
                                        Text(
                                            stringResource(
                                                R.string.recipe_minutes,
                                                selected.recipe.minutes,
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        RecipePhotoCredit(selected.recipe.id)
                                    }
                                }
                            }
                        }
                        item { RecipeReason(selected, detailed = true) }
                        if (selected.recipe.steps.isNotEmpty())
                            item {
                                FilledTonalButton(
                                    onClick = {
                                        cookingStep =
                                            selected.recipe.steps.indices.firstOrNull {
                                                it !in completedSteps
                                            } ?: selected.recipe.steps.size
                                        cookingMode = true
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .testTag("cooking_mode_start"),
                                ) {
                                    Icon(
                                        androidx.compose.ui.res.painterResource(
                                            R.drawable.ic_cooking,
                                        ),
                                        null,
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(stringResource(R.string.cooking_mode_start))
                                }
                            }
                        item {
                            RecipeServings(servings = servings, onChange = ::changeServings)
                        }
                        item {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    stringResource(R.string.recipe_ingredients),
                                    Modifier.weight(1f),
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                if (overrides.isNotEmpty())
                                    TextButton(onClick = { overrides = emptyMap() }) {
                                        Text(stringResource(R.string.recipe_reset_amounts))
                                    }
                            }
                        }
                        items(selected.matches, key = { it.ingredient.id }) { match ->
                            val ingredient = match.ingredient
                            val quantity =
                                overrides[ingredient.id]
                                    ?: ingredient.quantity?.let {
                                        scaledQuantity(
                                            ingredient,
                                            selected.recipe.servings,
                                            servings,
                                        )
                                    }
                            val amount =
                                quantity?.let {
                                    formatRecipeAmount(it, ingredient.unit, ingredient.note)
                                } ?: ingredient.amount
                            RecipeIngredientCard(
                                match = match,
                                quantity = quantity,
                                amount = amount,
                                onEdit = {
                                    editing = ingredient.id
                                    draft = quantity.toString()
                                },
                            )
                        }
                        if (onPlan != null)
                            item {
                                OutlinedButton(
                                    onClick = {
                                        onPlan(
                                            makeShoppingPlan(selected.recipe, servings, overrides),
                                        )
                                    },
                                    enabled = !action.busy,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(stringResource(R.string.shopping_add_recipe))
                                }
                            }
                        item {
                            Text(
                                stringResource(R.string.recipe_quantities_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        item {
                            Text(
                                stringResource(R.string.recipe_steps),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                stringResource(
                                    R.string.recipe_steps_progress,
                                    completedSteps.size,
                                    selected.recipe.steps.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                            LinearProgressIndicator(
                                progress = {
                                    completedSteps.size.toFloat() /
                                        selected.recipe.steps.size.coerceAtLeast(1)
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                            )
                            if (completedSteps.isNotEmpty())
                                TextButton(onClick = { completedSteps = emptySet() }) {
                                    Text(stringResource(R.string.recipe_steps_reset))
                                }
                        }
                        items(selected.recipe.steps.size) { index ->
                            val checked = index in completedSteps
                            val description =
                                stringResource(
                                    R.string.recipe_step_toggle,
                                    index + 1,
                                    selected.recipe.steps[index],
                                )
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color =
                                    if (checked) colors.primaryContainer
                                    else colors.surfaceContainerLowest,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { value ->
                                            completedSteps =
                                                if (value) completedSteps + index
                                                else completedSteps - index
                                        },
                                        modifier =
                                            Modifier.semantics { contentDescription = description },
                                    )
                                    Column(
                                        Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            (index + 1).toString().padStart(2, '0'),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.primary,
                                        )
                                        Text(
                                            selected.recipe.steps[index],
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                    }
                                }
                            }
                        }
                        if (
                            selected.recipe.steps.isNotEmpty() &&
                                completedSteps.size == selected.recipe.steps.size
                        )
                            item {
                                Text(
                                    stringResource(R.string.recipe_steps_done),
                                    color = colors.primary,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        item {
                            Text(
                                stringResource(R.string.recipe_seasoning),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        item {
                            Text(
                                stringResource(R.string.recipe_inventory_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                            )
                        }
                    }
            }
        }
    }
    val ingredient = selected?.recipe?.ingredients?.find { it.id == editing }
    if (ingredient != null) {
        val value = parseRecipeQuantity(draft)
        val valid = value != null
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(ingredient.label) },
            text = {
                OutlinedTextField(
                    draft,
                    onValueChange = { draft = it },
                    label = { Text(stringResource(R.string.recipe_quantity_label)) },
                    suffix = { if (ingredient.unit.isNotBlank()) Text(ingredient.unit) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = !valid,
                    supportingText = { Text(stringResource(R.string.recipe_amount_help)) },
                    modifier = Modifier.testTag("recipe_amount_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        overrides = overrides + (ingredient.id to requireNotNull(value))
                        editing = null
                    },
                    enabled = valid,
                ) {
                    Text(stringResource(R.string.recipe_apply))
                }
            },
            dismissButton = {
                TextButton(onClick = { editing = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

// Bundle-compatible snapshots keep immutable UI state across activity recreation.
private val recipeAmountsSaver =
    mapSaver<Map<String, Double>>(
        save = { it },
        restore = { values -> values.mapValues { (_, value) -> value as Double } },
    )
private val recipeStepsSaver =
    listSaver<Set<Int>, Int>(
        save = { it.toList() },
        restore = { it.toSet() },
    )
