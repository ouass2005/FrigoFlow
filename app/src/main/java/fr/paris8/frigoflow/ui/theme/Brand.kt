package fr.paris8.frigoflow.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R

@Composable
fun BrandWordmark() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Image(painterResource(R.drawable.frigoflow_mark), null, Modifier.size(38.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun PlateArt(modifier: Modifier = Modifier, seed: Int = 0) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawOval(
            Color(0xFF173F35).copy(alpha = 0.08f),
            Offset(w * .12f, h * .13f),
            Size(w * .76f, h * .78f),
        )
        drawCircle(Color(0xFFFFFCF5), w.coerceAtMost(h) * .39f, Offset(w * .5f, h * .48f))
        drawCircle(
            Color(0xFFE2DDCD),
            w.coerceAtMost(h) * .32f,
            Offset(w * .5f, h * .48f),
            style = Stroke(1.5.dp.toPx()),
        )
        val colors =
            listOf(Color(0xFFDF845A), Color(0xFF8FAD76), Color(0xFFE8C46A), Color(0xFF4E7654))
        repeat(7) { i ->
            val x = .30f + ((i * 17 + seed * 7) % 40) / 100f
            val y = .28f + ((i * 13 + seed * 3) % 36) / 100f
            drawOval(
                colors[(i + seed).mod(colors.size)],
                Offset(w * x, h * y),
                Size(w * .16f, h * .12f),
            )
        }
        drawLine(
            Color(0xFF173F35),
            Offset(w * .72f, h * .22f),
            Offset(w * .37f, h * .73f),
            2.dp.toPx(),
        )
    }
}
