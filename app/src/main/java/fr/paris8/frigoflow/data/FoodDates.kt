package fr.paris8.frigoflow.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val frenchDateFormat = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRANCE)

fun formatFoodDate(date: LocalDate): String = date.format(frenchDateFormat)
