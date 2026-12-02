package fr.paris8.frigoflow.ui.recipes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.recipes.RecipeSuggestion

@Composable
internal fun RecipeReason(suggestion: RecipeSuggestion, detailed: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val matched =
        suggestion.matches.filter { it.available }.joinToString(", ") { it.ingredient.label }
    val urgent =
        suggestion.matches
            .filter { it.ingredient.id in suggestion.urgentIngredientIds }
            .joinToString(", ") { it.ingredient.label }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.primaryContainer.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (detailed)
                Text(
                    stringResource(R.string.suggestion_why),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.primary,
                )
            Text(
                stringResource(
                    R.string.recipe_available_count,
                    suggestion.availableCount,
                    suggestion.matches.size,
                ),
                style = MaterialTheme.typography.labelLarge,
                color = colors.primary,
            )
            if (matched.isNotBlank())
                Text(
                    stringResource(R.string.suggestion_ingredients, matched),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = if (detailed) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            else if (detailed)
                Text(
                    stringResource(R.string.suggestion_none),
                    style = MaterialTheme.typography.bodySmall,
                )
            if (urgent.isNotBlank())
                Text(
                    stringResource(R.string.suggestion_urgent, urgent),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.secondary,
                    maxLines = if (detailed) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            if (detailed)
                Text(
                    stringResource(R.string.suggestion_stock_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
        }
    }
}
