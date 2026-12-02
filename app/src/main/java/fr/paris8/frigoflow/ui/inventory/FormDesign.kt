package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodCategory

@Composable
internal fun formFieldColors() =
    OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    )

@Composable
internal fun FormDateField(summary: String, onClick: () -> Unit) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(
        onClick = {
            focus.clearFocus()
            keyboard?.hide()
            onClick()
        },
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
        modifier = Modifier.fillMaxWidth().testTag("form_date"),
    ) {
        Row(
            Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(
                androidx.compose.ui.res.painterResource(R.drawable.ic_calendar),
                null,
                tint = MaterialTheme.colorScheme.secondary,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(summary, style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(R.string.date_field_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Default.ArrowDropDown, null)
        }
    }
}

@Composable
internal fun FormSection(label: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        HorizontalDivider(Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SelectionPanel(
    label: String,
    selected: String,
    choices: List<String>,
    enabled: Boolean,
    tag: String = "",
    onSelect: (String) -> Unit,
    emblem: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    Surface(
        onClick = {
            focus.clearFocus()
            keyboard?.hide()
            open = true
        },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (emblem) FoodEmblem(selected)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    selected.ifBlank { stringResource(R.string.select_hint) },
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Icon(Icons.Default.ArrowDropDown, null, tint = MaterialTheme.colorScheme.primary)
        }
    }
    if (open)
        Dialog(onDismissRequest = { open = false }) {
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                stringResource(R.string.select_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { open = false }) {
                            Icon(Icons.Default.Close, stringResource(R.string.cancel))
                        }
                    }
                    Column(
                        Modifier.fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (if (selected.isNotBlank() && selected !in choices)
                                listOf(selected) + choices
                            else choices)
                            .distinct()
                            .forEach { option ->
                                Surface(
                                    onClick = {
                                        onSelect(option)
                                        open = false
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color =
                                        if (option == selected)
                                            MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        if (emblem) FoodEmblem(option)
                                        Text(
                                            option,
                                            Modifier.weight(1f),
                                            style = MaterialTheme.typography.bodyLarge,
                                        )
                                        if (option == selected)
                                            Icon(
                                                Icons.Default.Check,
                                                null,
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                    }
                                }
                            }
                    }
                }
            }
        }
}

@Composable
internal fun FoodEmblem(category: String) {
    val family = FoodCategory.entries.firstOrNull { stringResource(it.labelResource()) == category }
    val ink = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(48.dp),
    ) {
        Canvas(Modifier.padding(10.dp)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(2.dp.toPx())
            fun line(x: Float, y: Float, x2: Float, y2: Float) =
                drawLine(ink, Offset(w * x, h * y), Offset(w * x2, h * y2), 2.dp.toPx())
            when (family) {
                FoodCategory.DAIRY,
                FoodCategory.DRINKS,
                FoodCategory.PLANT_ALTERNATIVES -> {
                    val p =
                        Path().apply {
                            moveTo(w * .32f, h * .1f)
                            lineTo(w * .68f, h * .1f)
                            lineTo(w * .68f, h * .3f)
                            lineTo(w * .8f, h * .45f)
                            lineTo(w * .8f, h * .9f)
                            lineTo(w * .2f, h * .9f)
                            lineTo(w * .2f, h * .45f)
                            lineTo(w * .32f, h * .3f)
                            close()
                        }
                    drawPath(p, ink, style = stroke)
                    line(.32f, .3f, .68f, .3f)
                    line(.2f, .6f, .8f, .6f)
                }
                FoodCategory.PRODUCE -> {
                    drawOval(
                        ink,
                        Offset(w * .12f, h * .32f),
                        Size(w * .76f, h * .6f),
                        style = stroke,
                    )
                    line(.5f, .4f, .5f, .12f)
                    line(.5f, .22f, .75f, .08f)
                }
                FoodCategory.EGGS ->
                    drawOval(
                        ink,
                        Offset(w * .22f, h * .08f),
                        Size(w * .56f, h * .84f),
                        style = stroke,
                    )
                FoodCategory.FROZEN -> {
                    line(.5f, .05f, .5f, .95f)
                    line(.1f, .25f, .9f, .75f)
                    line(.1f, .75f, .9f, .25f)
                }
                FoodCategory.BAKERY,
                FoodCategory.STAPLES,
                FoodCategory.SWEET_GROCERY -> {
                    drawOval(
                        ink,
                        Offset(w * .08f, h * .25f),
                        Size(w * .84f, h * .5f),
                        style = stroke,
                    )
                    line(.35f, .3f, .27f, .52f)
                    line(.55f, .3f, .47f, .52f)
                    line(.75f, .3f, .67f, .52f)
                }
                FoodCategory.SEAFOOD -> {
                    drawOval(ink, Offset(w * .1f, h * .3f), Size(w * .6f, h * .4f), style = stroke)
                    line(.7f, .5f, .95f, .25f)
                    line(.95f, .25f, .95f, .75f)
                    line(.95f, .75f, .7f, .5f)
                    drawCircle(ink, 2.dp.toPx(), Offset(w * .26f, h * .47f))
                }
                else -> {
                    drawOval(
                        ink,
                        Offset(w * .12f, h * .12f),
                        Size(w * .76f, h * .76f),
                        style = stroke,
                    )
                    drawOval(
                        ink,
                        Offset(w * .28f, h * .28f),
                        Size(w * .44f, h * .44f),
                        style = stroke,
                    )
                }
            }
        }
    }
}
