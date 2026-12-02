package fr.paris8.frigoflow.ui.recipes

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import fr.paris8.frigoflow.R

internal data class RecipeVisual(
    val image: Int,
    val description: Int,
    val credit: Int,
    val source: String,
)

@Composable
internal fun RecipePhoto(id: String, modifier: Modifier = Modifier, compact: Boolean = false) {
    val resources = LocalResources.current
    recipeVisuals[id]?.let { visual ->
        val key = RecipeImageKey(visual.image, compact)
        val bitmap by
            produceState(RecipeImageLoader.cached(key), key, resources) {
                value = RecipeImageLoader.load(resources, key)
            }
        Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh)) {
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.matchParentSize().testTag("recipe_photo_$id"),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

@Composable
internal fun RecipeDescription(id: String, compact: Boolean = false) {
    recipeVisuals[id]?.let {
        Text(
            stringResource(it.description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = if (compact) 2 else Int.MAX_VALUE,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun RecipePhotoCredit(id: String) {
    val uri = LocalUriHandler.current
    recipeVisuals[id]?.let {
        Text(
            stringResource(R.string.recipe_photo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { uri.openUri(it.source) }) {
            Text(stringResource(it.credit), style = MaterialTheme.typography.labelSmall)
        }
    }
}
