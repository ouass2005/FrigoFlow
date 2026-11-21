package fr.paris8.frigoflow.ui.inventory

import android.app.DatePickerDialog
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import fr.paris8.frigoflow.data.FoodRepository
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InventoryRoute(repository: FoodRepository) {
    val factory = remember(repository) { viewModelFactory { initializer { InventoryViewModel(repository) } } }
    val vm: InventoryViewModel = viewModel(factory = factory)
    var retry by remember { mutableIntStateOf(0) }
    key(retry) {
        val state by vm.state.collectAsStateWithLifecycle(initialValue = InventoryState.Loading)
        InventoryScreen(state, vm::add, vm::update, vm::delete, onRetry = { retry++ })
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
) {
    var adding by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { adding = true }) {
                Text(stringResource(R.string.add_food))
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.my_fridge), style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            if (state is InventoryState.Loading) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else if (state is InventoryState.ReadError) {
                Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center) {
                    Text(stringResource(R.string.read_error))
                    TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                }
            } else if (state is InventoryState.Ready && state.foods.isEmpty()) {
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.empty_body))
                    Spacer(Modifier.height(24.dp))
                    FilledTonalButton(onClick = { adding = true }) { Text(stringResource(R.string.add_food)) }
                }
            } else if (state is InventoryState.Ready) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
                ) {
                    items(state.foods, key = { it.id }) { food ->
                        OutlinedCard(onClick = { editingId = food.id }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text(food.name, style = MaterialTheme.typography.titleMedium)
                                Text(stringResource(R.string.food_summary, food.category, food.quantity))
                                Text(stringResource(R.string.expiry_summary, food.expiry.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))))
                            }
                        }
                    }
                }
            }
        }
    }
    if (adding) FoodDialog(onDismiss = { adding = false }, onSave = onAdd)
    val selected = (state as? InventoryState.Ready)?.foods?.find { it.id == editingId }
    if (selected != null) {
        key(selected.id) {
            FoodDialog(
                initialFood = selected,
                onDismiss = { editingId = null },
                onSave = { name, category, quantity, expiry -> onUpdate(selected.id, name, category, quantity, expiry) },
                onDelete = { onDelete(selected.id) },
            )
        }
    }
}

@Composable
private fun FoodDialog(
    onDismiss: () -> Unit,
    onSave: suspend (String, String, String, String) -> SaveResult,
    initialFood: Food? = null,
    onDelete: (suspend () -> SaveResult)? = null,
) {
    var name by rememberSaveable { mutableStateOf(initialFood?.name.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initialFood?.category.orEmpty()) }
    var quantity by rememberSaveable { mutableStateOf(initialFood?.quantity?.toString() ?: "1") }
    var expiry by rememberSaveable { mutableStateOf((initialFood?.expiry ?: LocalDate.now()).toString()) }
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
                    OutlinedTextField(category, { category = it }, label = { Text(stringResource(R.string.category)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(quantity, { quantity = it }, label = { Text(stringResource(R.string.quantity)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = {
                        val date = LocalDate.parse(expiry)
                        DatePickerDialog(context, { _, year, month, day ->
                            expiry = LocalDate.of(year, month + 1, day).toString()
                        }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.expiry_summary, LocalDate.parse(expiry).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))))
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
                        result = onSave(name, category, quantity, expiry)
                        if (result == SaveResult.SAVED) onDismiss()
                    } finally { saving = false }
                }
            }) { Text(stringResource(if (saving) R.string.saving else R.string.save)) }
        },
        dismissButton = { TextButton(enabled = !saving, onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

