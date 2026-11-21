package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodCategory

fun FoodCategory.labelResource(): Int = when (this) {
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
    var expanded by remember { mutableStateOf(false) }
    val options = FoodCategory.entries.map { stringResource(it.labelResource()) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (enabled) expanded = !expanded }) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, enabled = enabled, singleLine = true,
            label = { Text(stringResource(R.string.category)) },
            placeholder = { Text(stringResource(R.string.choose_category)) },
            textStyle = MaterialTheme.typography.bodyMedium,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().testTag("category_picker").menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 320.dp)) {
            if (value.isNotBlank() && value !in options) {
                DropdownMenuItem(text = { Text(value) }, onClick = { expanded = false })
            }
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { onValueChange(option); expanded = false })
            }
        }
    }
}
