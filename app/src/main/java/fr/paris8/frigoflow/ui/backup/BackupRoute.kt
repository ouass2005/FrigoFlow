package fr.paris8.frigoflow.ui.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.data.BackupFiles
import fr.paris8.frigoflow.data.FoodRepository
import java.time.LocalDate

@Composable
fun BackupRoute(repository: FoodRepository, onBack: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val factory =
        remember(repository, context) {
            viewModelFactory { initializer { BackupViewModel(repository, BackupFiles(context)) } }
        }
    val vm: BackupViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val export =
        rememberLauncherForActivityResult(
            ActivityResultContracts.CreateDocument("application/json"),
        ) {
            it?.let(vm::export)
        }
    val restore =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            it?.let(vm::preview)
        }
    BackupScreen(
        state,
        onBack,
        { export.launch("FrigoFlow-${LocalDate.now()}.json") },
        { restore.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
        vm::confirm,
        vm::cancelPreview,
    )
}
