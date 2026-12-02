package fr.paris8.frigoflow.ui.inventory

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.paris8.frigoflow.R
import fr.paris8.frigoflow.data.FoodPriority
import fr.paris8.frigoflow.data.daysUntilExpiry
import fr.paris8.frigoflow.data.foodPriority
import java.time.LocalDate

@Composable
internal fun InventoryStat(count: Int, label: Int, modifier: Modifier, onClick: () -> Unit) {
    val accent =
        if (count > 0 && label == R.string.stat_overdue) MaterialTheme.colorScheme.error
        else if (count > 0 && label == R.string.stat_soon) MaterialTheme.colorScheme.secondary
        else MaterialTheme.colorScheme.primary
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxHeight(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                color = accent.copy(alpha = 0.75f),
                shape = RoundedCornerShape(2.dp),
                modifier = Modifier.width(24.dp).height(3.dp),
            ) {}
            Text(count.toString(), style = MaterialTheme.typography.headlineSmall, color = accent)
            Text(
                stringResource(label),
                modifier = Modifier.heightIn(min = 36.dp),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
internal fun PriorityLabel(expiry: LocalDate, today: LocalDate) {
    val priority = foodPriority(expiry, today)
    val label =
        stringResource(
            when (priority) {
                FoodPriority.OVERDUE -> R.string.priority_overdue
                FoodPriority.URGENT -> R.string.priority_urgent
                FoodPriority.SOON -> R.string.priority_soon
                FoodPriority.LATER -> R.string.priority_later
            },
        )
    val days = daysUntilExpiry(expiry, today)
    val relative =
        when {
            days < 0 ->
                pluralStringResource(
                    R.plurals.days_overdue,
                    (-days).coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    -days,
                )
            days == 0L -> stringResource(R.string.expiry_today)
            days == 1L -> stringResource(R.string.expiry_tomorrow)
            else ->
                pluralStringResource(
                    R.plurals.days_remaining,
                    days.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
                    days,
                )
        }
    val dark = isSystemInDarkTheme()
    val color =
        when (priority) {
            FoodPriority.OVERDUE,
            FoodPriority.URGENT -> MaterialTheme.colorScheme.error
            FoodPriority.SOON -> if (dark) Color(0xFFFFD180) else Color(0xFF765000)
            FoodPriority.LATER -> if (dark) Color(0xFFA5D6A7) else Color(0xFF245D40)
        }
    Text(
        stringResource(R.string.priority_summary, label, relative),
        style = MaterialTheme.typography.labelLarge,
        color = color,
    )
}
