package fr.paris8.frigoflow.ui.reminders

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.notifications.ReminderSettings
import kotlin.math.roundToInt

@Composable
fun ReminderRoute(
    controller: ReminderController,
    onBack: () -> Unit,
    providedViewModel: ReminderViewModel? = null,
) {
    val factory =
        remember(controller) { viewModelFactory { initializer { ReminderViewModel(controller) } } }
    val vm: ReminderViewModel = providedViewModel ?: viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var available by remember { mutableStateOf(controller.available()) }
    var denied by rememberSaveable { mutableStateOf(false) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            available = controller.available()
            denied = !allowed
            state.settings?.let { vm.save(it.copy(enabled = allowed)) }
        }
    val openSettings = {
        context.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
        )
    }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                available = controller.available()
                if (available) denied = false
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    ReminderScreen(
        state,
        available,
        denied,
        onBack,
        onToggle = { enabled ->
            val settings = state.settings
            if (settings != null) {
                if (
                    enabled &&
                        Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS,
                        ) != PackageManager.PERMISSION_GRANTED
                ) {
                    if (
                        requested &&
                            (context as? Activity)?.shouldShowRequestPermissionRationale(
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) == false
                    )
                        openSettings()
                    else {
                        requested = true
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                } else {
                    denied = false
                    vm.save(settings.copy(enabled = enabled))
                }
            }
        },
        onDays = { days -> state.settings?.let { vm.save(it.copy(daysBefore = days)) } },
        onTest = vm::sendTest,
        onRetry = vm::reload,
        onSettings = openSettings,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    state: ReminderUiState,
    available: Boolean,
    denied: Boolean,
    onBack: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDays: (Int) -> Unit,
    onTest: () -> Unit,
    onRetry: () -> Unit,
    onSettings: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reminders)) },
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
                .testTag("reminder_content")
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                stringResource(R.string.reminder_intro_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.reminder_intro_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.reminder_timing_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Box(Modifier.fillMaxWidth().height(4.dp)) {
                if (state.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            if (state.failed) {
                Text(
                    stringResource(R.string.reminder_save_error),
                    color = MaterialTheme.colorScheme.error,
                )
                TextButton(onClick = onRetry, enabled = !state.busy) {
                    Text(stringResource(R.string.retry))
                }
            }
            val settings = state.settings ?: ReminderSettings()
            val settingsLoaded = state.settings != null
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.reminder_enable),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Switch(
                        settings.enabled,
                        onCheckedChange = onToggle,
                        enabled = settingsLoaded && !state.busy,
                        modifier = Modifier.testTag("reminder_switch"),
                    )
                }
                HorizontalDivider()
                var days by
                    remember(settings.daysBefore) {
                        mutableFloatStateOf(settings.daysBefore.toFloat())
                    }
                Text(
                    pluralStringResource(
                        R.plurals.reminder_days,
                        days.roundToInt(),
                        days.roundToInt(),
                    ),
                )
                Slider(
                    days,
                    onValueChange = { days = it },
                    onValueChangeFinished = { onDays(days.roundToInt()) },
                    valueRange = 1f..7f,
                    steps = 5,
                    enabled = settingsLoaded && settings.enabled && !state.busy,
                    modifier = Modifier.testTag("reminder_days"),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        stringResource(R.string.reminder_frequency),
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(16.dp))
                    Text(
                        stringResource(R.string.reminder_daily),
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    )
                }
                if (denied)
                    Text(
                        stringResource(R.string.reminder_denied),
                        color = MaterialTheme.colorScheme.error,
                    )
                else if (settings.enabled && !available)
                    Text(
                        stringResource(R.string.reminder_blocked),
                        color = MaterialTheme.colorScheme.error,
                    )
                if (denied || settings.enabled && !available) {
                    TextButton(onClick = onSettings) {
                        Text(stringResource(R.string.reminder_system_settings))
                    }
                }
                HorizontalDivider()
                OutlinedButton(
                    onClick = onTest,
                    enabled = settingsLoaded && settings.enabled && available && !state.busy,
                ) {
                    Text(stringResource(R.string.reminder_test))
                }
                if (state.testSent == true) Text(stringResource(R.string.reminder_test_sent))
                else if (state.testSent == false)
                    Text(
                        stringResource(R.string.reminder_blocked),
                        color = MaterialTheme.colorScheme.error,
                    )
            }
        }
    }
}
