package fr.paris8.frigoflow

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.RoomFoodRepository
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import java.util.UUID
import org.junit.Assert.*
import org.junit.Test

class BrandMigrationTest {
    @Test fun versionTwoStockAndAssociationsSurviveBrandMigrationAndReopening() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "brand-migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        try {
            SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
                db.execSQL("CREATE TABLE foods (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, quantity INTEGER NOT NULL, expiryEpochDay INTEGER NOT NULL, ingredientId TEXT, stockAmount REAL, stockUnit TEXT)")
                db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
                db.execSQL("INSERT INTO room_master_table VALUES(42,'465097ca30589e1ebf5d3fd1325da1cb')")
                db.execSQL("INSERT INTO foods VALUES('kept','Lait','Frais',2,20000,'milk',0.5,'l')")
                db.version = 2
            }
            val database = FrigoFlowDatabase.create(context, name)
            try {
                val repo = RoomFoodRepository(database.foodDao())
                val item = withTimeout(10_000) { repo.foods.first() }.single()
                assertEquals(0.5, item.stockAmount!!, 0.0); assertEquals("milk", item.ingredientId); assertEquals(2, item.quantity); assertNull(item.brand)
                assertTrue(repo.update(item.copy(brand = "Marque test")))
            } finally { database.close() }
            val reopened = FrigoFlowDatabase.create(context, name)
            try { assertEquals("Marque test", withTimeout(10_000) { RoomFoodRepository(reopened.foodDao()).foods.first() }.single().brand) }
            finally { reopened.close() }
        } finally { context.deleteDatabase(name) }
    }
}
