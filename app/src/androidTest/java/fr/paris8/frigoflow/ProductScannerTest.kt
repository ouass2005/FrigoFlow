package fr.paris8.frigoflow

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import fr.paris8.frigoflow.data.*
import fr.paris8.frigoflow.data.local.JsonProductCache
import java.io.File
import java.util.UUID
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProductScannerTest {
    @Test fun decodesGeneratedEan13WithBundledModel() {
        val code = "3017620422003"
        val matrix = MultiFormatWriter().encode(code, BarcodeFormat.EAN_13, 1000, 500)
        val pixels = IntArray(1000 * 500) { index -> if (matrix[index % 1000, index / 1000]) Color.BLACK else Color.WHITE }
        val bitmap = Bitmap.createBitmap(pixels, 1000, 500, Bitmap.Config.ARGB_8888)
        val scanner = BarcodeScanning.getClient()
        try {
            val results = Tasks.await(scanner.process(InputImage.fromBitmap(bitmap, 0)), 30, TimeUnit.SECONDS)
            assertTrue(results.any { it.rawValue == code })
        } finally { scanner.close(); bitmap.recycle() }
    }

    @Test fun cachedProductSurvivesRepositoryRecreation() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.cacheDir, "product-test-${UUID.randomUUID()}")
        val product = ProductInfo("3017620422003", "Produit test", "Marque", listOf("en:sweet-spreads"))
        try {
            val online = CachedProductLookupRepository(ProductApi { product }, JsonProductCache(directory))
            assertEquals(LookupResult.Found(product, false), online.lookup(product.barcode))
            val offline = CachedProductLookupRepository(ProductApi { error("Offline") }, JsonProductCache(directory))
            assertEquals(LookupResult.Found(product, true), offline.lookup(product.barcode))
        } finally { directory.deleteRecursively() }
    }
}
