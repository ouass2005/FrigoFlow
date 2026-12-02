package fr.paris8.frigoflow.ui.backup

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupScreen(
    state: BackupState,
    onBack: () -> Unit,
    onExport: () -> Unit,
    onRestore: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.backup_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.backup_headline),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(stringResource(R.string.backup_intro), color = colors.onSurfaceVariant)
            Surface(shape = RoundedCornerShape(28.dp), color = colors.primaryContainer) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        stringResource(R.string.backup_export_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        stringResource(R.string.backup_export_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Button(
                        onClick = onExport,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    ) {
                        Text(stringResource(R.string.backup_export))
                    }
                }
            }
            Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerLowest) {
                Column(
                    Modifier.fillMaxWidth().padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        stringResource(R.string.backup_restore_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        stringResource(R.string.backup_restore_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = onRestore,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                    ) {
                        Text(stringResource(R.string.backup_restore))
                    }
                }
            }
            if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (state.exported)
                Text(stringResource(R.string.backup_exported), color = colors.primary)
            state.imported?.let {
                Text(
                    stringResource(R.string.backup_imported, it, state.skipped),
                    color = colors.primary,
                )
            }
            if (state.error) Text(stringResource(R.string.backup_error), color = colors.error)
            Text(
                stringResource(R.string.backup_scope),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
    }
    state.previewCount?.let { count ->
        AlertDialog(
            onDismissRequest = onCancel,
            title = { Text(stringResource(R.string.backup_confirm_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.backup_confirm, count))
                    if (state.error)
                        Text(stringResource(R.string.backup_error), color = colors.error)
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirm, enabled = !state.busy && count > 0) {
                    Text(stringResource(R.string.backup_import))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancel, enabled = !state.busy) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}
