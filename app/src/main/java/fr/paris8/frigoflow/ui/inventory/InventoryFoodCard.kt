package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.daysUntilExpiry
import fr.paris8.frigoflow.data.formatFoodDate
import java.time.LocalDate

@Composable
internal fun InventoryFoodCard(
    food: Food,
    today: LocalDate,
    consuming: Boolean,
    onEdit: () -> Unit,
    onConsume: (() -> Unit)? = null,
) {
    Card(
        onClick = onEdit,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(18.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            FoodEmblem(food.category)

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(food.name, style = MaterialTheme.typography.titleMedium)
                if (!food.brand.isNullOrBlank())
                    Text(
                        food.brand,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color =
                        if (daysUntilExpiry(food.expiry, today) <= 2)
                            MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                ) {
                    Box(Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) {
                        PriorityLabel(food.expiry, today)
                    }
                }
                if (food.stockAmount != null && food.stockUnit != null)
                    Text(
                        stringResource(
                            R.string.stock_summary,
                            if (food.stockAmount == 0.0) "0 ${food.stockUnit}"
                            else
                                fr.paris8.frigoflow.data.recipes.formatRecipeAmount(
                                    food.stockAmount,
                                    food.stockUnit,
                                ),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                Text(
                    stringResource(R.string.food_summary, food.category, food.quantity),
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    stringResource(R.string.expiry_summary, formatFoodDate(food.expiry)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onConsume != null) {
                    val description = stringResource(R.string.consume_food, food.name)
                    TextButton(
                        enabled = !consuming,
                        modifier = Modifier.semantics { contentDescription = description },
                        onClick = { onConsume() },
                    ) {
                        Icon(Icons.Default.Check, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.consume_label))
                    }
                }
            }
        }
    }
}
