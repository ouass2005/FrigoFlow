package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.browseFoods
import fr.paris8.frigoflow.data.daysUntilExpiry
import java.time.LocalDate
import kotlinx.coroutines.launch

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
    prefillBrand: String? = null,
    onRestore: (suspend (Food) -> SaveResult)? = null,
    onBackup: (() -> Unit)? = null,
    lastAdded: () -> Food? = { null },
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var toolsOpen by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("all") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf("date") }
    var categoriesOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    LaunchedEffect(prefillName) { if (prefillName != null) adding = true }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    val snackbars = remember { SnackbarHostState() }
    val screenScope = rememberCoroutineScope()
    var consuming by remember { mutableStateOf(false) }
    val undoLabel = stringResource(R.string.undo_action)
    val storageError = stringResource(R.string.save_error)
    val correctLabel = stringResource(R.string.food_correct_now)
    val resources = LocalResources.current
    fun consumeFood(food: Food) {
        val restore = onRestore ?: return
        if (consuming) return
        consuming = true
        screenScope.launch {
            try {
                if (onDelete(food.id) == SaveResult.SAVED) {
                    val message = resources.getString(R.string.consume_done, food.name)
                    val result =
                        snackbars.showSnackbar(message, undoLabel, duration = SnackbarDuration.Long)
                    if (
                        result == SnackbarResult.ActionPerformed &&
                            restore(food) != SaveResult.SAVED
                    ) {
                        snackbars.showSnackbar(storageError)
                    }
                } else snackbars.showSnackbar(storageError)
            } finally {
                consuming = false
            }
        }
    }
    val ready = state as? InventoryState.Ready
    val urgent = ready?.foods?.count { daysUntilExpiry(it.expiry, ready.today) in 0L..2L } ?: 0
    val overdue = ready?.foods?.count { it.expiry.isBefore(ready.today) } ?: 0
    val shown =
        browseFoods(
            ready?.foods.orEmpty(),
            ready?.today ?: LocalDate.now(),
            query,
            filter,
            category,
            sort,
        )
    Scaffold(
        snackbarHost = { SnackbarHost(snackbars) },
        topBar = {
            TopAppBar(
                title = { fr.paris8.frigoflow.ui.theme.BrandWordmark() },
                actions = {
                    if (onScan != null)
                        TextButton(onClick = onScan) { Text(stringResource(R.string.scan_product)) }
                    if (onBackup != null)
                        IconButton(onClick = onBackup) {
                            Icon(
                                androidx.compose.ui.res.painterResource(R.drawable.ic_backup),
                                stringResource(R.string.backup_title),
                            )
                        }
                    if (onReminders != null)
                        IconButton(onClick = onReminders) {
                            Icon(Icons.Default.Notifications, stringResource(R.string.reminders))
                        }
                },
            )
        },
        floatingActionButton = {
            if (ready != null && ready.foods.isNotEmpty())
                ExtendedFloatingActionButton(
                    onClick = { adding = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_food))
                }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("inventory_list"),
            contentPadding =
                PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (ready == null || ready.foods.isEmpty())
                item {
                    Card(
                        colors =
                            CardDefaults.cardColors(
                                containerColor = fr.paris8.frigoflow.ui.theme.Forest,
                            ),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    stringResource(R.string.brand_eyebrow),
                                    color = fr.paris8.frigoflow.ui.theme.Apricot,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Text(
                                    stringResource(R.string.home_compact_headline),
                                    color = fr.paris8.frigoflow.ui.theme.Cream,
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                                Text(
                                    stringResource(R.string.home_subtitle),
                                    color = Color(0xFFCFDBCD),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            fr.paris8.frigoflow.ui.theme.PlateArt(Modifier.size(58.dp), 2)
                        }
                    }
                }
            if (ready != null)
                item {
                    Row(
                        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        InventoryStat(
                            ready.foods.size,
                            R.string.stat_products,
                            Modifier.weight(1f),
                        ) {
                            filter = "all"
                            category = null
                            query = ""
                        }
                        InventoryStat(urgent, R.string.stat_soon, Modifier.weight(1f)) {
                            filter = "urgent"
                            category = null
                            query = ""
                            toolsOpen = true
                        }
                        InventoryStat(overdue, R.string.stat_overdue, Modifier.weight(1f)) {
                            filter = "expired"
                            category = null
                            query = ""
                            toolsOpen = true
                        }
                    }
                }
            if (onRecipes != null)
                item {
                    Card(
                        onClick = onRecipes,
                        colors =
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            ) {
                                Icon(
                                    androidx.compose.ui.res.painterResource(R.drawable.ic_cooking),
                                    null,
                                    Modifier.padding(12.dp).size(24.dp),
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    stringResource(R.string.recipes_title),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    stringResource(R.string.home_recipes_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
                        }
                    }
                }
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.my_fridge),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (ready != null && ready.foods.isNotEmpty())
                        IconButton(
                            onClick = {
                                toolsOpen = !toolsOpen
                                if (!toolsOpen) {
                                    query = ""
                                    category = null
                                    filter = "all"
                                }
                            },
                        ) {
                            Icon(Icons.Default.Search, stringResource(R.string.inventory_tools))
                        }
                    if (ready != null)
                        Text(
                            pluralStringResource(
                                R.plurals.inventory_results,
                                ready.foods.size,
                                shown.size,
                                ready.foods.size,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                }
            }
            if (ready != null && ready.foods.isNotEmpty() && toolsOpen) {
                item {
                    OutlinedTextField(
                        query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.inventory_search)) },
                        trailingIcon = {
                            if (query.isNotEmpty())
                                IconButton(onClick = { query = "" }) {
                                    Icon(
                                        Icons.Default.Close,
                                        stringResource(R.string.inventory_clear_search),
                                    )
                                }
                        },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                    )
                }
                item {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                                "all" to R.string.filter_all,
                                "urgent" to R.string.filter_urgent,
                                "expired" to R.string.filter_expired,
                            )
                            .forEach { (id, label) ->
                                FilterChip(
                                    selected = filter == id,
                                    onClick = { filter = id },
                                    label = { Text(stringResource(label)) },
                                )
                            }
                    }
                }
            }
            if (ready != null && ready.foods.isNotEmpty() && toolsOpen)
                item {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(Modifier.weight(1f)) {
                            TextButton(onClick = { categoriesOpen = true }) {
                                Text(category ?: stringResource(R.string.inventory_categories))
                            }
                            DropdownMenu(
                                expanded = categoriesOpen,
                                onDismissRequest = { categoriesOpen = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.inventory_categories)) },
                                    onClick = {
                                        category = null
                                        categoriesOpen = false
                                    },
                                )
                                ready.foods
                                    .map { it.category }
                                    .distinct()
                                    .sorted()
                                    .forEach { label ->
                                        DropdownMenuItem(
                                            text = { Text(label) },
                                            onClick = {
                                                category = label
                                                categoriesOpen = false
                                            },
                                        )
                                    }
                            }
                        }
                        Box {
                            TextButton(onClick = { sortOpen = true }) {
                                Text(
                                    stringResource(
                                        if (sort == "date") R.string.inventory_sort_date
                                        else R.string.inventory_sort_name,
                                    ),
                                )
                            }
                            DropdownMenu(
                                expanded = sortOpen,
                                onDismissRequest = { sortOpen = false },
                            ) {
                                listOf(
                                        "date" to R.string.inventory_sort_date,
                                        "name" to R.string.inventory_sort_name,
                                    )
                                    .forEach { (id, label) ->
                                        DropdownMenuItem(
                                            text = { Text(stringResource(label)) },
                                            onClick = {
                                                sort = id
                                                sortOpen = false
                                            },
                                        )
                                    }
                            }
                        }
                    }
                    if (query.isNotBlank() || category != null || filter != "all")
                        TextButton(
                            onClick = {
                                query = ""
                                category = null
                                filter = "all"
                            },
                        ) {
                            Text(stringResource(R.string.inventory_reset))
                        }
                }
            when (state) {
                InventoryState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                InventoryState.ReadError ->
                    item {
                        Text(stringResource(R.string.read_error))
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                is InventoryState.Ready -> {
                    if (state.foods.isEmpty())
                        item {
                            Column(
                                Modifier.fillMaxWidth().padding(vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FoodEmblem("")
                                Text(
                                    stringResource(R.string.empty_fridge_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                FilledTonalButton(onClick = { adding = true }) {
                                    Text(stringResource(R.string.add_food))
                                }
                            }
                        }
                    else if (shown.isEmpty())
                        item { Text(stringResource(R.string.inventory_no_results)) }
                    items(shown, key = { it.id }) { food ->
                        InventoryFoodCard(
                            food = food,
                            today = state.today,
                            consuming = consuming,
                            onEdit = { editingId = food.id },
                            onConsume = if (onRestore != null) ({ consumeFood(food) }) else null,
                        )
                    }
                }
            }
        }
    }
    if (adding)
        FoodDialog(
            onDismiss = {
                adding = false
                onPrefillConsumed()
            },
            onSave = onAdd,
            prefillName = prefillName,
            prefillCategory = prefillCategory,
            prefillBrand = prefillBrand,
            ingredientOptions = ingredientOptions,
            onDetailed = onSaveDetailed,
            onAdded = {
                val food = lastAdded()
                if (food != null)
                    screenScope.launch {
                        snackbars.currentSnackbarData?.dismiss()
                        if (
                            snackbars.showSnackbar(
                                resources.getString(R.string.food_added_confirmation, food.name),
                                correctLabel,
                                duration = SnackbarDuration.Long,
                            ) == SnackbarResult.ActionPerformed
                        )
                            editingId = food.id
                    }
            },
        )
    val selected = ready?.foods?.find { it.id == editingId }
    if (selected != null)
        key(selected.id) {
            FoodDialog(
                initialFood = selected,
                onDismiss = { editingId = null },
                onSave = { name, category, quantity, expiry ->
                    onUpdate(selected.id, name, category, quantity, expiry)
                },
                onDelete = { onDelete(selected.id) },
                ingredientOptions = ingredientOptions,
                onDetailed = onSaveDetailed,
            )
        }
}
