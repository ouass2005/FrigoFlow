package fr.paris8.frigoflow.ui.recipes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.recipes.*

@Composable
internal fun RecipeSuggestionCard(
    suggestion: RecipeSuggestion,
    favorite: Boolean,
    busy: Boolean,
    onOpen: () -> Unit,
    onFavorite: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        onClick = { onOpen() },
        colors = CardDefaults.cardColors(containerColor = colors.surfaceContainerLowest),
        modifier = Modifier.fillMaxWidth().testTag("recipe_${suggestion.recipe.id}"),
    ) {
        RecipePhoto(suggestion.recipe.id, Modifier.fillMaxWidth().height(156.dp), compact = true)
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        suggestion.recipe.title,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (onFavorite != null)
                        IconButton(onClick = onFavorite, enabled = !busy) {
                            Icon(
                                if (favorite) Icons.Default.Favorite
                                else Icons.Default.FavoriteBorder,
                                stringResource(
                                    if (favorite) R.string.favorite_remove
                                    else R.string.favorite_add,
                                    suggestion.recipe.title,
                                ),
                            )
                        }
                }
                RecipeDescription(suggestion.recipe.id, compact = true)
                if (suggestion.hasSufficientStock())
                    Text(
                        stringResource(R.string.recipe_sufficient_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primary,
                    )
                RecipeMeta(suggestion.recipe)
                RecipeReason(suggestion)
                if (suggestion.urgentCount > 0)
                    Text(
                        pluralStringResource(
                            R.plurals.recipe_urgent_count,
                            suggestion.urgentCount,
                            suggestion.urgentCount,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.secondary,
                    )
            }
        }
    }
}

@Composable
internal fun RecipeServings(servings: Int, onChange: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(22.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.recipe_servings_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalIconButton(
                    onClick = { onChange(servings - 1) },
                    enabled = servings > 1,
                ) {
                    Icon(
                        androidx.compose.ui.res.painterResource(R.drawable.ic_minus),
                        stringResource(R.string.recipe_remove_person),
                    )
                }
                Text(
                    pluralStringResource(R.plurals.recipe_people, servings, servings),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
                FilledTonalIconButton(
                    onClick = { onChange(servings + 1) },
                    enabled = servings < 12,
                    modifier = Modifier.testTag("servings_increase"),
                ) {
                    Icon(Icons.Default.Add, stringResource(R.string.recipe_add_person))
                }
            }
            Text(
                stringResource(R.string.recipe_scaling_hint),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun RecipeIngredientCard(
    match: IngredientMatch,
    quantity: Double?,
    amount: String,
    onEdit: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ingredient = match.ingredient
    Surface(color = colors.surfaceContainerLowest, shape = RoundedCornerShape(18.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.recipe_ingredient_amount, ingredient.label, amount),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (quantity != null)
                    IconButton(onClick = { onEdit() }) {
                        Icon(
                            Icons.Default.Edit,
                            stringResource(R.string.recipe_edit_amount, ingredient.label),
                            Modifier.size(19.dp),
                        )
                    }
            }
            if (quantity != null) {
                val balance = stockBalance(match, quantity)
                Text(
                    when {
                        balance.sufficient -> stringResource(R.string.stock_sufficient)
                        !balance.canQuantifyMissing -> stringResource(R.string.stock_unknown)
                        else ->
                            stringResource(
                                R.string.stock_missing,
                                formatRecipeAmount(balance.missing, balance.required.unit),
                            )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (balance.sufficient) colors.primary else colors.secondary,
                )
            }
            Text(
                if (match.available)
                    stringResource(
                        R.string.recipe_present,
                        match.foods.joinToString(", ") { it.name },
                    )
                else stringResource(R.string.recipe_missing),
                style = MaterialTheme.typography.bodySmall,
                color = if (match.available) colors.primary else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun RecipeMeta(recipe: Recipe) {
    Text(
        pluralStringResource(
            R.plurals.recipe_meta,
            recipe.servings,
            recipe.minutes,
            recipe.servings,
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
