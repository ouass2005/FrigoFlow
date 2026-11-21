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
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.Food
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InventoryRoute(vm: InventoryViewModel = viewModel()) {
    val foods by vm.foods.collectAsStateWithLifecycle()
    InventoryScreen(foods, vm::add)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryScreen(foods: List<Food>, onAdd: (String, String, String, String) -> Boolean) {
    var adding by rememberSaveable { mutableStateOf(false) }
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
            if (foods.isEmpty()) {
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
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp),
                ) {
                    items(foods, key = { it.id }) { food ->
                        OutlinedCard(Modifier.fillMaxWidth()) {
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
    if (adding) FoodDialog(onDismiss = { adding = false }, onAdd = onAdd)
}

@Composable
private fun FoodDialog(onDismiss: () -> Unit, onAdd: (String, String, String, String) -> Boolean) {
    var name by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("1") }
    var expiry by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_food)) },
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
                    if (invalid) Text(stringResource(R.string.invalid_food), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (onAdd(name, category, quantity, expiry)) onDismiss() else invalid = true
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

