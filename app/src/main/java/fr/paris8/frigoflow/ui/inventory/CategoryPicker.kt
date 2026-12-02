package fr.paris8.frigoflow.ui.inventory

import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodCategory

fun FoodCategory.labelResource(): Int =
    when (this) {
        FoodCategory.PRODUCE -> R.string.category_produce
        FoodCategory.DAIRY -> R.string.category_dairy
        FoodCategory.EGGS -> R.string.category_eggs
        FoodCategory.MEAT -> R.string.category_meat
        FoodCategory.SEAFOOD -> R.string.category_seafood
        FoodCategory.CHARCUTERIE -> R.string.category_charcuterie
        FoodCategory.BAKERY -> R.string.category_bakery
        FoodCategory.STAPLES -> R.string.category_staples
        FoodCategory.SAVOURY_GROCERY -> R.string.category_savoury
        FoodCategory.SWEET_GROCERY -> R.string.category_sweet
        FoodCategory.READY_MEALS -> R.string.category_meals
        FoodCategory.PLANT_ALTERNATIVES -> R.string.category_plant
        FoodCategory.DRINKS -> R.string.category_drinks
        FoodCategory.FROZEN -> R.string.category_frozen
        FoodCategory.OTHER -> R.string.category_other
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryPicker(value: String, onValueChange: (String) -> Unit, enabled: Boolean) {
    val options = FoodCategory.entries.map { stringResource(it.labelResource()) }
    SelectionPanel(
        stringResource(R.string.category),
        value,
        options,
        enabled,
        "category_picker",
        { onValueChange(it) },
        emblem = true,
    )
}
