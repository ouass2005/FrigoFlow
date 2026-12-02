package fr.paris8.frigoflow.ui.recipes

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.recipes.*
import kotlinx.coroutines.flow.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShoppingScreen(
    state: ShoppingState,
    action: CookingAction,
    onBack: () -> Unit,
    onBrowse: () -> Unit,
    onRetry: () -> Unit,
    onCheck: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
    onShare: (() -> Unit)? = null,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    var hideChecked by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.shopping_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
                actions = {
                    if (onShare != null)
                        IconButton(onClick = onShare, enabled = !action.busy) {
                            Icon(Icons.Default.Share, stringResource(R.string.shopping_share))
                        }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).testTag("shopping_list"),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.shopping_headline),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    stringResource(R.string.shopping_hint),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (action.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (action.failed)
                item {
                    Text(
                        stringResource(R.string.cooking_save_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            when (state) {
                ShoppingState.Loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                ShoppingState.Failed ->
                    item {
                        Text(stringResource(R.string.shopping_load_error))
                        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
                    }
                is ShoppingState.Ready -> {
                    if (state.saved.plans.isEmpty())
                        item {
                            Text(stringResource(R.string.shopping_empty))
                            Button(onClick = onBrowse) {
                                Text(stringResource(R.string.shopping_choose_recipe))
                            }
                        }
                    else {
                        item {
                            Text(
                                stringResource(R.string.shopping_planned),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        items(state.saved.plans, key = { "plan_${it.recipeId}" }) { plan ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    stringResource(
                                        R.string.shopping_plan_summary,
                                        plan.title,
                                        plan.servings,
                                    ),
                                    Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemove(plan.recipeId) },
                                    enabled = !action.busy,
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        stringResource(R.string.shopping_remove_plan, plan.title),
                                    )
                                }
                            }
                        }
                        if (state.needs.isEmpty())
                            item { Text(stringResource(R.string.shopping_all_present)) }
                        if (state.needs.isNotEmpty())
                            item {
                                val completed = state.needs.count { it.key in state.saved.checked }
                                Text(
                                    stringResource(
                                        R.string.shopping_progress,
                                        completed,
                                        state.needs.size,
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                LinearProgressIndicator(
                                    progress = { completed.toFloat() / state.needs.size },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                )
                                FilterChip(
                                    hideChecked,
                                    onClick = { hideChecked = !hideChecked },
                                    label = {
                                        Text(stringResource(R.string.shopping_hide_checked))
                                    },
                                )
                            }
                        val shown =
                            state.needs.filter { !hideChecked || it.key !in state.saved.checked }
                        if (shown.isEmpty() && state.needs.isNotEmpty())
                            item { Text(stringResource(R.string.shopping_done)) }
                        items(shown, key = { it.key }) { need ->
                            val checkDescription =
                                stringResource(R.string.shopping_check_item, need.label)
                            Card(
                                colors =
                                    CardDefaults.cardColors(
                                        containerColor =
                                            MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                            ) {
                                Row(
                                    Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        need.key in state.saved.checked,
                                        onCheckedChange = { onCheck(need.key) },
                                        enabled = !action.busy,
                                        modifier =
                                            Modifier.testTag("check_${need.key}").semantics {
                                                contentDescription = checkDescription
                                            },
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            need.label,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(formatRecipeAmount(need.amount, need.unit))
                                        if (need.verifyStock)
                                            Text(
                                                stringResource(R.string.stock_verify_shopping),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                    }
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = { confirming = true },
                                enabled = !action.busy,
                            ) {
                                Text(stringResource(R.string.shopping_clear))
                            }
                        }
                    }
                }
            }
        }
    }
    if (confirming)
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.shopping_clear)) },
            text = { Text(stringResource(R.string.shopping_clear_confirm)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirming = false
                        onClear()
                    },
                ) {
                    Text(stringResource(R.string.shopping_clear))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
}
