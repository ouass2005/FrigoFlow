package fr.paris8.frigoflow

import android.database.sqlite.SQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import fr.paris8.frigoflow.data.recipes.*
import java.io.File
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class CookingPersistenceTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun migratesRealVersionOneRowsWithoutInventingMeasuredStock() = runBlocking {
        val name = "migration-${UUID.randomUUID()}.db"
        val file = context.getDatabasePath(name)
        file.parentFile!!.mkdirs()
        try {
            SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
                db.execSQL("CREATE TABLE foods (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, category TEXT NOT NULL, quantity INTEGER NOT NULL, expiryEpochDay INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE room_master_table (id INTEGER PRIMARY KEY, identity_hash TEXT)")
                db.execSQL("INSERT INTO room_master_table (id,identity_hash) VALUES(42,'2aeedf35aa7722d745bb79849e1e3d18')")
                db.execSQL("INSERT INTO foods VALUES('old','Lait','Produits laitiers',2,20000)")
                db.version = 1
            }
            val database = FrigoFlowDatabase.create(context, name)
            try {
                val repo = RoomFoodRepository(database.foodDao())
                val original = withTimeout(10_000) { repo.foods.first() }.single()
                assertEquals("old", original.id); assertEquals(2, original.quantity); assertEquals(LocalDate.ofEpochDay(20000), original.expiry)
                assertNull(original.ingredientId); assertNull(original.stockAmount); assertNull(original.stockUnit)
                assertTrue(repo.update(original.copy(ingredientId = "milk", stockAmount = 0.5, stockUnit = "l")))
            } finally { database.close() }
            val reopened = FrigoFlowDatabase.create(context, name)
            try {
                val actual = withTimeout(10_000) { RoomFoodRepository(reopened.foodDao()).foods.first() }.single()
                assertEquals("milk", actual.ingredientId); assertEquals(0.5, actual.stockAmount!!, 0.0); assertEquals("l", actual.stockUnit)
            } finally { reopened.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun favoritesPlansChecksSurviveRecreationAndConcurrentUpdates() = runBlocking {
        val file = File(context.cacheDir, "cooking-${UUID.randomUUID()}.json")
        try {
            val repo = LocalCookingRepository(file)
            assertEquals(CookingState(), repo.state.first())
            coroutineScope { (1..12).map { number -> async { repo.update { it.copy(favorites = it.favorites + "r$number") } } }.awaitAll() }
            val plan = ShoppingPlan("r1", "Recette test", 4, listOf(PlannedIngredient("milk", 500.0, "ml")))
            repo.update { it.copy(plans = listOf(plan), checked = setOf("milk|ml|500.0|false")) }
            val reopened = LocalCookingRepository(file).state.first()
            assertEquals(12, reopened.favorites.size); assertEquals(listOf(plan), reopened.plans); assertTrue(reopened.checked.isNotEmpty())
            repo.update { it.copy(plans = it.plans.filterNot { old -> old.recipeId == plan.recipeId } + plan.copy(servings = 2), checked = emptySet()) }
            assertEquals(1, repo.state.first().plans.size)
            assertTrue(repo.state.first().checked.isEmpty())
        } finally { file.delete(); File(file.path + ".bak").delete() }
    }

    @Test fun corruptedCookingFileIsReportedAndNeverSilentlyOverwritten() = runBlocking {
        val file = File(context.cacheDir, "corrupt-${UUID.randomUUID()}.json")
        val text = "{invalid"
        file.writeText(text)
        try {
            val repo = LocalCookingRepository(file)
            var failed = false
            try { repo.update { CookingState(favorites = setOf("new")) } } catch (_: Exception) { failed = true }
            assertTrue(failed); assertEquals(text, file.readText())
        } finally { file.delete() }
    }

    @Test fun vegetarianTagsMatchTheExplicitCatalogueIngredients() = runBlocking {
        val catalogue = LocalRecipeRepository(context).load()
        assertEquals(30, catalogue.size)
        assertEquals(setOf("salade-riz-thon", "croque-monsieur"), catalogue.filterNot { it.vegetarian }.map { it.id }.toSet())
        catalogue.filter { it.vegetarian }.forEach { recipe -> assertTrue(recipe.ingredients.none { it.id in setOf("ham", "tuna") }) }
    }
}
