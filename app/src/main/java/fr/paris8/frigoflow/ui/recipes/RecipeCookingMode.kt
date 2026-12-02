package fr.paris8.frigoflow.ui.recipes

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.recipes.Recipe

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RecipeCookingMode(
    recipe: Recipe,
    servings: Int,
    step: Int,
    completed: Int,
    onClose: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val view = LocalView.current
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = previous }
    }
    val finished = step >= recipe.steps.size
    val colors = MaterialTheme.colorScheme
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.cooking_mode_title)) },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            stringResource(R.string.cooking_mode_close),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .testTag("cooking_mode"),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(recipe.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                pluralStringResource(R.plurals.recipe_people, servings, servings),
                color = colors.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { completed.toFloat() / recipe.steps.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
            )
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    if (finished) {
                        Icon(
                            Icons.Default.CheckCircle,
                            null,
                            Modifier.size(52.dp),
                            tint = colors.primary,
                        )
                        Text(
                            stringResource(R.string.cooking_mode_done),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            stringResource(R.string.cooking_mode_done_message),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    } else {
                        Text(
                            stringResource(R.string.cooking_mode_step, step + 1, recipe.steps.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                            modifier = Modifier.testTag("cooking_step_number"),
                        )
                        key(step) {
                            Text(
                                recipe.steps[step],
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.testTag("cooking_step_text"),
                            )
                        }
                    }
                }
            }
            if (finished) {
                Button(
                    onClick = onClose,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    Text(stringResource(R.string.cooking_mode_close))
                }
            } else {
                Button(
                    onClick = onNext,
                    modifier =
                        Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("cooking_next"),
                ) {
                    Text(
                        stringResource(
                            if (step == recipe.steps.lastIndex) R.string.cooking_mode_finish
                            else R.string.cooking_mode_next,
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onPrevious,
                    enabled = step > 0,
                    modifier =
                        Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("cooking_previous"),
                ) {
                    Text(stringResource(R.string.cooking_mode_previous))
                }
            }
            Text(
                stringResource(R.string.cooking_mode_saved),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
            if (!finished)
                Text(
                    stringResource(R.string.cooking_mode_light),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
        }
    }
}
