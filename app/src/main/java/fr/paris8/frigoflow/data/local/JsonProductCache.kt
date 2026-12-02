package fr.paris8.frigoflow.data.local

import android.util.AtomicFile
import fr.paris8.frigoflow.data.ProductCache
import fr.paris8.frigoflow.data.ProductInfo
import fr.paris8.frigoflow.data.validProductBarcode
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class JsonProductCache(private val directory: File) : ProductCache {
    override suspend fun get(barcode: String): ProductInfo? =
        withContext(Dispatchers.IO) {
            require(validProductBarcode(barcode))
            val file = AtomicFile(File(directory, "$barcode.json"))
            runCatching {
                Json.decodeFromString<ProductInfo>(String(file.readFully(), Charsets.UTF_8))
            }
                .getOrNull()
        }

    override suspend fun put(product: ProductInfo) =
        withContext(Dispatchers.IO) {
            require(validProductBarcode(product.barcode))
            if (!directory.isDirectory && !directory.mkdirs())
                throw IOException("Cannot create product cache")
            val file = AtomicFile(File(directory, "${product.barcode}.json"))
            val stream = file.startWrite()
            try {
                stream.write(Json.encodeToString(product).toByteArray(Charsets.UTF_8))
                file.finishWrite(stream)
            } catch (error: Exception) {
                file.failWrite(stream)
                throw error
            }
        }
}
