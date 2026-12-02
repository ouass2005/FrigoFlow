package fr.paris8.frigoflow.ui.inventory

import android.content.res.Configuration
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodCategory
import fr.paris8.frigoflow.data.formatFoodDate
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
internal fun FoodDialog(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String, String) -> SaveResult,
    initialFood: Food? = null,
    onDelete: (suspend () -> SaveResult)? = null,
    prefillName: String? = null,
    prefillCategory: String? = null,
    prefillBrand: String? = null,
    ingredientOptions: IngredientOptions = IngredientOptions(),
    onDetailed: (suspend (FoodDraft) -> SaveResult)? = null,
    onAdded: () -> Unit = {},
) {
    val suggestedCategory = FoodCategory.entries.find { it.name == prefillCategory }
    val suggestedLabel = suggestedCategory?.let { stringResource(it.labelResource()) }.orEmpty()
    var name by rememberSaveable { mutableStateOf(initialFood?.name ?: prefillName.orEmpty()) }
    var brand by rememberSaveable { mutableStateOf(initialFood?.brand ?: prefillBrand.orEmpty()) }
    var selectingDate by rememberSaveable { mutableStateOf(false) }
    var detailsExpanded by rememberSaveable {
        mutableStateOf(initialFood?.ingredientId != null || initialFood?.stockAmount != null)
    }
    var category by rememberSaveable { mutableStateOf(initialFood?.category ?: suggestedLabel) }
    var quantity by rememberSaveable { mutableStateOf(initialFood?.quantity?.toString() ?: "1") }
    var expiry by rememberSaveable {
        mutableStateOf((initialFood?.expiry ?: LocalDate.now()).toString())
    }
    var ingredientId by rememberSaveable { mutableStateOf(initialFood?.ingredientId) }
    var stockAmount by rememberSaveable {
        mutableStateOf(initialFood?.stockAmount?.toString().orEmpty())
    }
    var stockUnit by rememberSaveable { mutableStateOf(initialFood?.stockUnit ?: "g") }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<SaveResult?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (confirmingDelete && initialFood != null && onDelete != null) {
        AlertDialog(
            onDismissRequest = {
                if (!saving) {
                    confirmingDelete = false
                    result = null
                }
            },
            title = { Text(stringResource(R.string.delete_food)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.delete_confirmation, initialFood.name))
                    if (result == SaveResult.STORAGE_ERROR)
                        Text(
                            stringResource(R.string.delete_error),
                            color = MaterialTheme.colorScheme.error,
                        )
                    if (result == SaveResult.NOT_FOUND)
                        Text(
                            stringResource(R.string.food_not_found),
                            color = MaterialTheme.colorScheme.error,
                        )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        saving = true
                        scope.launch {
                            try {
                                result = onDelete()
                                if (result == SaveResult.SAVED) onDismiss()
                            } finally {
                                saving = false
                            }
                        }
                    },
                ) {
                    Text(
                        stringResource(if (saving) R.string.deleting else R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        confirmingDelete = false
                        result = null
                    },
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
        return
    }
    var savedAnother by rememberSaveable { mutableStateOf(false) }
    fun submit(another: Boolean) {
        saving = true
        scope.launch {
            try {
                result =
                    if (onDetailed != null)
                        onDetailed(
                            FoodDraft(
                                initialFood?.id,
                                name,
                                category,
                                quantity,
                                expiry,
                                ingredientId,
                                stockAmount,
                                stockUnit,
                                brand,
                            ),
                        )
                    else onSave(name, category, quantity, expiry)
                if (result == SaveResult.SAVED) {
                    if (another) {
                        name = ""
                        brand = ""
                        category = ""
                        quantity = "1"
                        expiry = LocalDate.now().toString()
                        ingredientId = null
                        stockAmount = ""
                        stockUnit = "g"
                        detailsExpanded = false
                        savedAnother = true
                        result = null
                    } else {
                        onDismiss()
                        if (initialFood == null) onAdded()
                    }
                }
            } finally {
                saving = false
            }
        }
    }
    Dialog(
        onDismissRequest = { if (!saving) onDismiss() },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
                    .padding(horizontal = 22.dp, vertical = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().testTag("food_form_header").padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FoodEmblem(category)
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.form_eyebrow),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            stringResource(
                                if (initialFood == null) R.string.add_food else R.string.edit_food,
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    IconButton(enabled = !saving, onClick = onDismiss) {
                        Icon(Icons.Default.Close, stringResource(R.string.cancel))
                    }
                }
                Column(
                    Modifier.weight(1f)
                        .testTag("food_form_scroll")
                        .verticalScroll(rememberScrollState())
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        stringResource(R.string.form_intro),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (savedAnother)
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text(
                                stringResource(R.string.form_saved),
                                Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    FormSection(stringResource(R.string.form_identity))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        colors = formFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        label = { Text(stringResource(R.string.food_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (onDetailed != null)
                        OutlinedTextField(
                            value = brand,
                            onValueChange = { brand = it },
                            colors = formFieldColors(),
                            shape = RoundedCornerShape(16.dp),
                            label = { Text(stringResource(R.string.food_brand)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    FormSection(stringResource(R.string.form_storage))
                    CategoryPicker(category, onValueChange = { category = it }, enabled = !saving)
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it },
                        colors = formFieldColors(),
                        shape = RoundedCornerShape(16.dp),
                        label = { Text(stringResource(R.string.quantity)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FormDateField(
                        stringResource(
                            R.string.expiry_summary,
                            formatFoodDate(LocalDate.parse(expiry)),
                        ),
                    ) {
                        selectingDate = true
                    }
                    if (onDetailed != null)
                        TextButton(
                            onClick = { detailsExpanded = !detailsExpanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                stringResource(
                                    if (detailsExpanded) R.string.food_hide_details
                                    else R.string.food_show_details,
                                ),
                            )
                        }
                    if (onDetailed != null && detailsExpanded) {
                        FormSection(stringResource(R.string.form_details))
                        IngredientPicker(ingredientId, ingredientOptions, !saving) {
                            ingredientId = it
                        }
                        OutlinedTextField(
                            value = stockAmount,
                            onValueChange = { stockAmount = it },
                            colors = formFieldColors(),
                            shape = RoundedCornerShape(16.dp),
                            label = { Text(stringResource(R.string.stock_remaining)) },
                            supportingText = { Text(stringResource(R.string.stock_amount_help)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SimplePicker(
                            stringResource(R.string.stock_unit),
                            stockUnit,
                            fr.paris8.frigoflow.data.recipes.stockUnits.map { it to it },
                            !saving,
                        ) {
                            stockUnit = it
                        }
                        Text(
                            stringResource(R.string.stock_total_hint),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (result == SaveResult.INVALID)
                        Text(
                            stringResource(R.string.invalid_food),
                            color = MaterialTheme.colorScheme.error,
                        )
                    if (result == SaveResult.STORAGE_ERROR)
                        Text(
                            stringResource(R.string.save_error),
                            color = MaterialTheme.colorScheme.error,
                        )
                    if (result == SaveResult.NOT_FOUND)
                        Text(
                            stringResource(R.string.food_not_found),
                            color = MaterialTheme.colorScheme.error,
                        )
                    if (onDelete != null) {
                        TextButton(
                            enabled = !saving,
                            onClick = {
                                result = null
                                confirmingDelete = true
                            },
                        ) {
                            Text(
                                stringResource(R.string.delete_food),
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                }
                HorizontalDivider(
                    Modifier.padding(vertical = 10.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Button(
                    enabled = !saving,
                    onClick = { submit(false) },
                    modifier = Modifier.fillMaxWidth().testTag("food_form_save"),
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(16.dp),
                ) {
                    Text(stringResource(if (saving) R.string.saving else R.string.save))
                }
                if (initialFood == null)
                    TextButton(
                        enabled = !saving,
                        onClick = { submit(true) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(R.string.form_next))
                    }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
    if (selectingDate) {
        val config =
            Configuration(LocalConfiguration.current).apply { setLocale(java.util.Locale.FRANCE) }
        val localizedContext = LocalContext.current.createConfigurationContext(config)
        CompositionLocalProvider(
            LocalConfiguration provides config,
            LocalContext provides localizedContext,
        ) {
            val compact =
                with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } <
                    500.dp
            val picker =
                rememberDatePickerState(
                    initialSelectedDateMillis =
                        LocalDate.parse(expiry)
                            .atStartOfDay(java.time.ZoneOffset.UTC)
                            .toInstant()
                            .toEpochMilli(),
                    initialDisplayMode = if (compact) DisplayMode.Input else DisplayMode.Picker,
                )
            LaunchedEffect(compact) { if (compact) picker.displayMode = DisplayMode.Input }
            DatePickerDialog(
                onDismissRequest = { selectingDate = false },
                confirmButton = {
                    TextButton(
                        onClick = {
                            picker.selectedDateMillis?.let {
                                expiry =
                                    java.time.Instant.ofEpochMilli(it)
                                        .atZone(java.time.ZoneOffset.UTC)
                                        .toLocalDate()
                                        .toString()
                            }
                            selectingDate = false
                        },
                        enabled = picker.selectedDateMillis != null,
                    ) {
                        Text(stringResource(R.string.food_choose_date))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectingDate = false }) {
                        Text(stringResource(R.string.cancel))
                    }
                },
            ) {
                CompositionLocalProvider(
                    LocalContext provides localizedContext,
                    LocalConfiguration provides config,
                    LocalResources provides localizedContext.resources,
                ) {
                    DatePicker(picker)
                }
            }
        }
    }
}
