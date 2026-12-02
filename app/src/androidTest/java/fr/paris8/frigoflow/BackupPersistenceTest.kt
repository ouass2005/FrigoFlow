package fr.paris8.frigoflow

import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.local.FrigoFlowDatabase
import fr.paris8.frigoflow.ui.backup.BackupViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

class BackupPersistenceTest {
    @Test fun automaticCopiesAreExcludedAndManualExportRemainsSeparate() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals(0, context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP)
        val expected = setOf("root", "file", "database", "sharedpref", "external")
        val exclusions = mutableMapOf<String, MutableSet<String>>()
        for (resource in listOf(R.xml.backup_rules, R.xml.data_extraction_rules)) {
            var group = ""
            context.resources.getXml(resource).use { parser ->
                while (parser.eventType != org.xmlpull.v1.XmlPullParser.END_DOCUMENT) {
                    if (parser.eventType == org.xmlpull.v1.XmlPullParser.START_TAG) {
                        if (parser.name in setOf("full-backup-content", "cloud-backup", "device-transfer")) group = parser.name
                        if (parser.name == "exclude") {
                            assertEquals(".", parser.getAttributeValue(null, "path"))
                            exclusions.getOrPut(group) { mutableSetOf() }.add(parser.getAttributeValue(null, "domain"))
                        }
                    }
                    parser.next()
                }
            }
        }
        for (group in listOf("full-backup-content", "cloud-backup", "device-transfer")) assertEquals(expected, exclusions[group])
    }
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun food(id: String = "backup-test") = Food(id, "Lait", "Produits laitiers", 2, LocalDate.of(2027, 1, 2), "milk", 0.5, "l", "Marque test")
    private fun rejects(block: () -> Unit) { assertTrue(runCatching(block).isFailure) }

    @Test fun codecPreservesAllFieldsAndRejectsMalformedInputs() {
        val rows = listOf(food(), food("unknown").copy(ingredientId = null, stockAmount = null, stockUnit = null, brand = null))
        val encoded = FoodBackupCodec.encode(rows)
        assertEquals(rows, FoodBackupCodec.decode(encoded))
        assertEquals(emptyList<Food>(), FoodBackupCodec.decode(FoodBackupCodec.encode(emptyList())))
        rejects { FoodBackupCodec.decode(JSONObject(encoded).put("version", 2).toString()) }
        rejects { FoodBackupCodec.decode(JSONObject(encoded).put("application", "Other").toString()) }
        rejects { FoodBackupCodec.encode(listOf(food(), food())) }
        rejects { FoodBackupCodec.encode(listOf(food().copy(stockAmount = Double.NaN))) }
        rejects { FoodBackupCodec.encode(listOf(food().copy(stockUnit = "density"))) }
        rejects { FoodBackupCodec.decode(" ".repeat(FoodBackupCodec.MAX_BYTES + 1)) }
        val fraction = JSONObject(encoded).apply { getJSONArray("foods").getJSONObject(0).put("quantity", 1.5) }
        rejects { FoodBackupCodec.decode(fraction.toString()) }
    }

    @Test fun restoreKeepsExistingRowsSkipsDuplicatesAndSurvivesReopen() = runBlocking {
        val name = "backup-${UUID.randomUUID()}.db"
        val original = food("keep").copy(name = "Produit actuel", stockAmount = 0.2)
        val incoming = listOf(food("keep"), food("new"))
        try {
            val db = FrigoFlowDatabase.create(context, name)
            try {
                val repo = RoomFoodRepository(db.foodDao())
                repo.add(original)
                assertEquals(1, repo.importBackup(FoodBackupCodec.decode(FoodBackupCodec.encode(incoming))))
                assertEquals(0, repo.importBackup(incoming))
                assertEquals(original, repo.foods.first().single { it.id == "keep" })
                assertTrue(runCatching { repo.importBackup(listOf(food("must-not-appear"), food("bad").copy(quantity = 0))) }.isFailure)
                assertEquals(2, repo.foods.first().size)
            } finally { db.close() }
            val reopened = FrigoFlowDatabase.create(context, name)
            try {
                val actual = RoomFoodRepository(reopened.foodDao()).foods.first().associateBy { it.id }
                assertEquals(original, actual["keep"])
                assertEquals(food("new"), actual["new"])
            } finally { reopened.close() }
        } finally { context.deleteDatabase(name) }
    }

    @Test fun filePreviewRequiresConfirmationAndReportsReadFailure() = runBlocking {
        val file = context.cacheDir.resolve("backup-test-${UUID.randomUUID()}.json")
        val rows = MutableStateFlow<List<Food>>(emptyList())
        var imports = 0
        val repo = object : FoodRepository {
            override val foods = rows
            override suspend fun add(food: Food) = error("Unexpected add")
            override suspend fun update(food: Food) = false
            override suspend fun delete(id: String) = false
            override suspend fun importBackup(foods: List<Food>): Int { imports++; rows.value = foods; return foods.size }
        }
        try {
            val files = BackupFiles(context)
            val uri = Uri.fromFile(file)
            files.write(uri, listOf(food()))
            assertEquals(listOf(food()), files.read(uri))
            val vm = BackupViewModel(repo, files)
            vm.preview(uri)
            withTimeout(10_000) { vm.state.first { !it.busy && it.previewCount == 1 } }
            assertEquals(0, imports)
            vm.cancelPreview()
            assertEquals(0, imports)
            vm.preview(uri)
            withTimeout(10_000) { vm.state.first { !it.busy && it.previewCount == 1 } }
            vm.confirm()
            withTimeout(10_000) { vm.state.first { it.imported == 1 } }
            assertEquals(1, imports)
            file.writeText("not a backup")
            vm.preview(uri)
            withTimeout(10_000) { vm.state.first { it.error && !it.busy } }
            assertEquals(1, imports)
        } finally { file.delete() }
    }
}
