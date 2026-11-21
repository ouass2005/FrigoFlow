package fr.paris8.frigoflow.data.local

import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val quantity: Int,
    val expiryEpochDay: Long,
)
