package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import android.app.DatePickerDialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import fr.paris8.frigoflow.data.FoodCategory
import fr.paris8.frigoflow.data.FoodPriority
import fr.paris8.frigoflow.data.foodPriority
import fr.paris8.frigoflow.data.daysUntilExpiry
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InventoryRoute(repository: FoodRepository, onScan: (() -> Unit)? = null, prefillName: String? = null, onPrefillConsumed: () -> Unit = {}, prefillCategory: String? = null, onReminders: (() -> Unit)? = null, onRecipes: (() -> Unit)? = null, recipes: fr.paris8.frigoflow.data.recipes.RecipeRepository? = null, onShopping: (() -> Unit)? = null) {
    val factory = remember(repository, recipes) { viewModelFactory { initializer { InventoryViewModel(repository, recipes = recipes) } } }
    val vm: InventoryViewModel = viewModel(factory = factory)
    val ingredientOptions by vm.ingredientOptions.collectAsStateWithLifecycle()
    var retry by remember { mutableIntStateOf(0) }
    key(retry) {
        val state by vm.state.collectAsStateWithLifecycle(initialValue = InventoryState.Loading)
        InventoryScreen(state, vm::add, vm::update, vm::delete, onRetry = { retry++ }, onScan, prefillName, onPrefillConsumed, prefillCategory, onReminders, onRecipes, onShopping, ingredientOptions, if (recipes != null) vm::saveDetailed else null)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(
    state: InventoryState,
    onAdd: suspend (String, String, String, String) -> SaveResult,
    onUpdate: suspend (String, String, String, String, String) -> SaveResult,
    onDelete: suspend (String) -> SaveResult,
    onRetry: () -> Unit,
    onScan: (() -> Unit)? = null,
    prefillName: String? = null,
    onPrefillConsumed: () -> Unit = {},
    prefillCategory: String? = null,
    onReminders: (() -> Unit)? = null,
    onRecipes: (() -> Unit)? = null,
    onShopping: (() -> Unit)? = null,
    ingredientOptions: IngredientOptions = IngredientOptions(),
    onSaveDetailed: (suspend (FoodDraft) -> SaveResult)? = null,
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    LaunchedEffect(prefillName) { if (prefillName != null) adding = true }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val ready = state as? InventoryState.Ready
    val urgent = ready?.foods?.count { daysUntilExpiry(it.expiry, ready.today) in 0L..2L } ?: 0
    val overdue = ready?.foods?.count { it.expiry.isBefore(ready.today) } ?: 0
    val shown = ready?.foods.orEmpty().filter { food ->
        val normalized = fr.paris8.frigoflow.data.recipes.ingredientName(query)
        (normalized.isBlank() || fr.paris8.frigoflow.data.recipes.ingredientName(food.name + " " + food.category).contains(normalized)) &&
            when (filter) {
                "urgent" -> daysUntilExpiry(food.expiry, ready!!.today) in 0L..2L
                "expired" -> food.expiry.isBefore(ready!!.today)
                else -> true
            }
    }
    Scaffold(
        topBar = { TopAppBar(title = { fr.paris8.frigoflow.ui.theme.BrandWordmark() }, actions = {
            if (onScan != null) TextButton(onClick = onScan) { Text(stringResource(R.string.scan_product)) }
            if (onReminders != null) IconButton(onClick = onReminders) { Icon(Icons.Default.Notifications, stringResource(R.string.reminders)) }
        }) },
        floatingActionButton = { ExtendedFloatingActionButton(onClick = { adding = true }, containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary) {
            Icon(Icons.Default.Add, null); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.add_food))
        } },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("inventory_list"),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = fr.paris8.frigoflow.ui.theme.Forest), shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp)) {
                    Row(Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.brand_eyebrow), color = fr.paris8.frigoflow.ui.theme.Apricot, style = MaterialTheme.typography.labelSmall)
                            Text(stringResource(R.string.home_headline), color = fr.paris8.frigoflow.ui.theme.Cream, style = MaterialTheme.typography.headlineMedium)
                            Text(stringResource(R.string.home_subtitle), color = Color(0xFFCFDBCD), style = MaterialTheme.typography.bodySmall)
                        }
                        fr.paris8.frigoflow.ui.theme.PlateArt(Modifier.size(92.dp), 2)
                    }
                }
            }
            if (ready != null) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    InventoryStat(ready.foods.size, R.string.stat_products, Modifier.weight(1f))
                    InventoryStat(urgent, R.string.stat_soon, Modifier.weight(1f))
                    InventoryStat(overdue, R.string.stat_overdue, Modifier.weight(1f))
                }
            }
            if (onRecipes != null) item {
                Card(onClick = onRecipes, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.recipes_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.home_recipes_subtitle), style = MaterialTheme.typography.bodySmall)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                    }
                }
            }
            if (onShopping != null) item { OutlinedButton(onClick = onShopping, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.shopping_title)) } }
            item { Text(stringResource(R.string.my_fridge), style = MaterialTheme.typography.headlineSmall) }
            if (ready != null && ready.foods.isNotEmpty()) {
                item { OutlinedTextField(query, onValueChange = { query = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(stringResource(R.string.inventory_search)) }, leadingIcon = { Icon(Icons.Default.Search, null) }, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp)) }
                item {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("all" to R.string.filter_all, "urgent" to R.string.filter_urgent, "expired" to R.string.filter_expired).forEach { (id, label) ->
                            FilterChip(selected = filter == id, onClick = { filter = id }, label = { Text(stringResource(label)) })
                        }
                    }
                }
            }
            when (state) {
                InventoryState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                InventoryState.ReadError -> item { Text(stringResource(R.string.read_error)); TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) } }
                is InventoryState.Ready -> {
                    if (state.foods.isEmpty()) item {
                        Column(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
                            Text(stringResource(R.string.empty_body))
                            FilledTonalButton(onClick = { adding = true }) { Text(stringResource(R.string.add_food)) }
                        }
                    } else if (shown.isEmpty()) item { Text(stringResource(R.string.inventory_no_results)) }
                    items(shown, key = { it.id }) { food ->
                        Card(onClick = { editingId = food.id }, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest), modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(R.drawable.frigoflow_mark), null, Modifier.padding(7.dp).size(37.dp))
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(food.name, style = MaterialTheme.typography.titleMedium)
                                    PriorityLabel(food.expiry, state.today)
                                    if (food.stockAmount != null && food.stockUnit != null) Text(stringResource(R.string.stock_summary, if (food.stockAmount == 0.0) "0 ${food.stockUnit}" else fr.paris8.frigoflow.data.recipes.formatRecipeAmount(food.stockAmount, food.stockUnit)), style = MaterialTheme.typography.bodySmall)
                                    Text(stringResource(R.string.food_summary, food.category, food.quantity), style = MaterialTheme.typography.bodySmall)
                                    Text(stringResource(R.string.expiry_summary, food.expiry.format(DateTimeFormatter.ofPattern("d MMM yyyy", java.util.Locale.FRANCE))), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (adding) FoodDialog(onDismiss = { adding = false; onPrefillConsumed() }, onSave = onAdd, prefillName = prefillName, prefillCategory = prefillCategory, ingredientOptions = ingredientOptions, onDetailed = onSaveDetailed)
    val selected = ready?.foods?.find { it.id == editingId }
    if (selected != null) key(selected.id) {
        FoodDialog(initialFood = selected, onDismiss = { editingId = null }, onSave = { name, category, quantity, expiry -> onUpdate(selected.id, name, category, quantity, expiry) }, onDelete = { onDelete(selected.id) }, ingredientOptions = ingredientOptions, onDetailed = onSaveDetailed)
    }
}

@Composable
private fun InventoryStat(count: Int, label: Int, modifier: Modifier) {
    Surface(modifier, shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(count.toString(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Text(stringResource(label), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PriorityLabel(expiry: LocalDate, today: LocalDate) {
    val priority = foodPriority(expiry, today)
    val label = stringResource(when (priority) {
        FoodPriority.OVERDUE -> R.string.priority_overdue
        FoodPriority.URGENT -> R.string.priority_urgent
        FoodPriority.SOON -> R.string.priority_soon
        FoodPriority.LATER -> R.string.priority_later
    })
    val days = daysUntilExpiry(expiry, today)
    val relative = when {
        days < 0 -> pluralStringResource(R.plurals.days_overdue, (-days).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), -days)
        days == 0L -> stringResource(R.string.expiry_today)
        days == 1L -> stringResource(R.string.expiry_tomorrow)
        else -> pluralStringResource(R.plurals.days_remaining, days.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), days)
    }
    val dark = isSystemInDarkTheme()
    val color = when (priority) {
        FoodPriority.OVERDUE, FoodPriority.URGENT -> MaterialTheme.colorScheme.error
        FoodPriority.SOON -> if (dark) Color(0xFFFFD180) else Color(0xFF765000)
        FoodPriority.LATER -> if (dark) Color(0xFFA5D6A7) else Color(0xFF245D40)
    }
    Text(stringResource(R.string.priority_summary, label, relative), style = MaterialTheme.typography.labelLarge, color = color)
}

@Composable
private fun FoodDialog(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String, String) -> SaveResult,
    initialFood: Food? = null,
    onDelete: (suspend () -> SaveResult)? = null,
    prefillName: String? = null,
    prefillCategory: String? = null,
    ingredientOptions: IngredientOptions = IngredientOptions(),
    onDetailed: (suspend (FoodDraft) -> SaveResult)? = null,
) {
    val suggestedCategory = FoodCategory.entries.find { it.name == prefillCategory }
    val suggestedLabel = suggestedCategory?.let { stringResource(it.labelResource()) }.orEmpty()
    var name by rememberSaveable { mutableStateOf(initialFood?.name ?: prefillName.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initialFood?.category ?: suggestedLabel) }
    var quantity by rememberSaveable { mutableStateOf(initialFood?.quantity?.toString() ?: "1") }
    var expiry by rememberSaveable { mutableStateOf((initialFood?.expiry ?: LocalDate.now()).toString()) }
    var ingredientId by rememberSaveable { mutableStateOf(initialFood?.ingredientId) }
    var stockAmount by rememberSaveable { mutableStateOf(initialFood?.stockAmount?.toString().orEmpty()) }
    var stockUnit by rememberSaveable { mutableStateOf(initialFood?.stockUnit ?: "g") }
    var confirmingDelete by rememberSaveable { mutableStateOf(false) }
    var result by remember { mutableStateOf<SaveResult?>(null) }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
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
                    if (result == SaveResult.STORAGE_ERROR) Text(stringResource(R.string.delete_error), color = MaterialTheme.colorScheme.error)
                    if (result == SaveResult.NOT_FOUND) Text(stringResource(R.string.food_not_found), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(enabled = !saving, onClick = {
                    saving = true
                    scope.launch {
                        try {
                            result = onDelete()
                            if (result == SaveResult.SAVED) onDismiss()
                        } finally { saving = false }
                    }
                }) { Text(stringResource(if (saving) R.string.deleting else R.string.delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { confirmingDelete = false; result = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(stringResource(if (initialFood == null) R.string.add_food else R.string.edit_food)) },
        text = {
            androidx.compose.foundation.rememberScrollState().let { scroll ->
                Column(
                    Modifier.fillMaxWidth().verticalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.food_name)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    CategoryPicker(category, onValueChange = { category = it }, enabled = !saving)
                    OutlinedTextField(quantity, { quantity = it }, label = { Text(stringResource(R.string.quantity)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        val date = LocalDate.parse(expiry)
                        DatePickerDialog(context, { _, year, month, day ->
                            expiry = LocalDate.of(year, month + 1, day).toString()
                        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.expiry_summary, LocalDate.parse(expiry).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))))
                    }
                    if (onDetailed != null) {
                        IngredientPicker(ingredientId, ingredientOptions, !saving) { ingredientId = it }
                        OutlinedTextField(stockAmount, { stockAmount = it }, label = { Text(stringResource(R.string.stock_remaining)) }, supportingText = { Text(stringResource(R.string.stock_amount_help)) }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
                        SimplePicker(stringResource(R.string.stock_unit), stockUnit, fr.paris8.frigoflow.data.recipes.stockUnits.map { it to it }, !saving) { stockUnit = it }
                        Text(stringResource(R.string.stock_total_hint), style = MaterialTheme.typography.bodySmall)
                    }
                    if (result == SaveResult.INVALID) Text(stringResource(R.string.invalid_food), color = MaterialTheme.colorScheme.error)
                    if (result == SaveResult.STORAGE_ERROR) Text(stringResource(R.string.save_error), color = MaterialTheme.colorScheme.error)
                    if (result == SaveResult.NOT_FOUND) Text(stringResource(R.string.food_not_found), color = MaterialTheme.colorScheme.error)
                    if (onDelete != null) {
                        TextButton(enabled = !saving, onClick = { result = null; confirmingDelete = true }) {
                            Text(stringResource(R.string.delete_food), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !saving, onClick = {
                saving = true
                scope.launch {
                    try {
                        result = if (onDetailed != null) onDetailed(FoodDraft(initialFood?.id, name, category, quantity, expiry, ingredientId, stockAmount, stockUnit)) else onSave(name, category, quantity, expiry)
                        if (result == SaveResult.SAVED) onDismiss()
                    } finally { saving = false }
                }
            }) { Text(stringResource(if (saving) R.string.saving else R.string.save)) }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
