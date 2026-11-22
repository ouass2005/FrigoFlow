package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SimplePicker(label: String, selected: String, choices: List<Pair<String, String>>, enabled: Boolean = true, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded, onExpandedChange = { if (enabled) expanded = !expanded }) {
        OutlinedTextField(selected, onValueChange = {}, label = { Text(label) }, readOnly = true, enabled = enabled, singleLine = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled))
        ExposedDropdownMenu(expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 300.dp)) {
            choices.forEach { (key, text) -> DropdownMenuItem(text = { Text(text) }, onClick = { onSelect(key); expanded = false }) }
        }
    }
}

@Composable
internal fun IngredientPicker(value: String?, options: IngredientOptions, enabled: Boolean, onSelect: (String?) -> Unit) {
    val automatic = stringResource(R.string.ingredient_auto)
    val none = stringResource(R.string.ingredient_none)
    val choices = listOf("" to automatic, "none" to none) + options.values.map { it.id to it.label }
    SimplePicker(stringResource(R.string.ingredient_for_recipes), choices.find { it.first == value.orEmpty() }?.second ?: value.orEmpty(), choices, enabled) { onSelect(it.ifBlank { null }) }
    if (options.failed) Text(stringResource(R.string.ingredient_load_error), style = MaterialTheme.typography.bodySmall)
}
