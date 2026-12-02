package fr.paris8.frigoflow.data.local

import android.content.Context
import androidx.room3.AutoMigration
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.driver.AndroidSQLiteDriver

@Database(
    entities = [FoodEntity::class],
    version = 3,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
)
abstract class FrigoFlowDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao

    companion object {
        fun create(context: Context, name: String = "frigoflow.db"): FrigoFlowDatabase =
            Room.databaseBuilder<FrigoFlowDatabase>(context.applicationContext, name)
                .setDriver(AndroidSQLiteDriver())
                .build()
    }
}
