package fr.paris8.frigoflow.ui.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.LookupResult
import fr.paris8.frigoflow.data.suggestFoodCategory
import fr.paris8.frigoflow.ui.inventory.labelResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanRoute(
    vm: ScanViewModel,
    onBack: () -> Unit,
    onUseName: (String, String?, String?) -> Unit,
) {
    val state by vm.state.collectAsStateWithLifecycle()
    val code by vm.code.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    fun finishInput() {
        focus.clearFocus()
        keyboard?.hide()
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraEnabled by rememberSaveable { mutableStateOf(false) }
    var requested by rememberSaveable { mutableStateOf(false) }
    var cameraError by rememberSaveable { mutableStateOf(false) }
    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
            granted = allowed
            if (allowed) vm.editCode(code)
            cameraEnabled = allowed
        }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME)
                granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.scan_title)) },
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
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                stringResource(R.string.scan_intro_title),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                stringResource(R.string.scan_intro_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (
                cameraEnabled && granted && !state.loading && state.result == null && !cameraError
            ) {
                BarcodeCamera(
                    Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                    onBarcode = {
                        cameraEnabled = false
                        vm.lookup(it)
                    },
                    onError = {
                        cameraError = true
                        cameraEnabled = false
                    },
                )
            }
            if (cameraError)
                Text(
                    stringResource(R.string.camera_unavailable),
                    color = MaterialTheme.colorScheme.error,
                )
            if (requested && !granted) Text(stringResource(R.string.camera_denied))
            OutlinedButton(
                enabled = !state.loading,
                onClick = {
                    finishInput()
                    cameraError = false
                    if (granted) {
                        vm.editCode(code)
                        cameraEnabled = true
                    } else if (
                        requested &&
                            (context as? Activity)?.shouldShowRequestPermissionRationale(
                                Manifest.permission.CAMERA,
                            ) == false
                    ) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ),
                        )
                    } else {
                        requested = true
                        launcher.launch(Manifest.permission.CAMERA)
                    }
                },
            ) {
                Text(stringResource(R.string.activate_camera))
            }
            OutlinedTextField(
                code,
                onValueChange = {
                    cameraEnabled = false
                    vm.editCode(it)
                },
                shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                colors = fr.paris8.frigoflow.ui.inventory.formFieldColors(),
                label = { Text(stringResource(R.string.barcode)) },
                singleLine = true,
                enabled = !state.loading,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = code.isNotBlank() && !state.loading,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                onClick = {
                    finishInput()
                    cameraEnabled = false
                    vm.lookup()
                },
            ) {
                Text(stringResource(R.string.search_product))
            }
            if (state.loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            when (val result = state.result) {
                is LookupResult.Found -> {
                    val suggested = suggestFoodCategory(result.product.categoryTags)
                    Text(result.product.name, style = MaterialTheme.typography.titleLarge)
                    if (result.product.brand.isNotBlank()) Text(result.product.brand)
                    if (result.cached) Text(stringResource(R.string.cached_product))
                    if (suggested != null)
                        Text(
                            stringResource(
                                R.string.category_suggestion,
                                stringResource(suggested.labelResource()),
                            ),
                        )
                    Button(
                        onClick = {
                            finishInput()
                            onUseName(
                                result.product.name,
                                suggested?.name,
                                result.product.brand.ifBlank { null },
                            )
                        },
                    ) {
                        Text(stringResource(R.string.use_product))
                    }
                    Text(stringResource(R.string.expiry_required))
                }
                LookupResult.NotFound -> Text(stringResource(R.string.product_not_found))
                LookupResult.NetworkError ->
                    Text(
                        stringResource(R.string.product_network_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                LookupResult.InvalidBarcode ->
                    Text(
                        stringResource(R.string.invalid_barcode),
                        color = MaterialTheme.colorScheme.error,
                    )
                null -> Unit
            }
            TextButton(
                onClick = {
                    finishInput()
                    onUseName("", null, null)
                },
            ) {
                Text(stringResource(R.string.manual_entry))
            }
            Text(
                stringResource(R.string.off_attribution),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
