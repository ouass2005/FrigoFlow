package fr.paris8.frigoflow.data.remote

import fr.paris8.frigoflow.data.ProductApi
import fr.paris8.frigoflow.data.ProductInfo
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ProductResponse(val status: Int = 0, val product: ProductFields? = null)

@Serializable
private data class ProductFields(
    @SerialName("product_name") val name: String? = null,
    @SerialName("product_name_fr") val frenchName: String? = null,
    val brands: String? = null,
    @SerialName("categories_hierarchy") val categoryHierarchy: List<String> = emptyList(),
    @SerialName("categories_tags") val categoryTags: List<String> = emptyList(),
)

private val productJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

internal fun parseProductResponse(barcode: String, body: String): ProductInfo? {
    val response = productJson.decodeFromString<ProductResponse>(body)
    if (response.status != 1) return null
    val fields = response.product ?: return null
    val name =
        fields.frenchName?.trim()?.takeIf { it.isNotBlank() }
            ?: fields.name?.trim()?.takeIf { it.isNotBlank() }
            ?: return null
    return ProductInfo(
        barcode,
        name.take(300),
        fields.brands.orEmpty().trim().take(200),
        (fields.categoryHierarchy + fields.categoryTags).distinct().take(256),
    )
}

class OpenFoodFactsApi : ProductApi {
    override suspend fun find(barcode: String): ProductInfo? =
        withContext(Dispatchers.IO) {
            val connection =
                URL(
                        "https://world.openfoodfacts.org/api/v2/product/$barcode.json?fields=product_name,product_name_fr,brands,categories_hierarchy,categories_tags",
                    )
                    .openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 6_000
                connection.readTimeout = 6_000
                connection.setRequestProperty(
                    "User-Agent",
                    "FrigoFlow/1.0 (Android; fr.paris8.frigoflow)",
                )
                connection.setRequestProperty("Accept", "application/json")
                val status = connection.responseCode
                if (status == 404) return@withContext null
                if (status != 200) throw IOException("Product endpoint returned $status")
                val body =
                    connection.inputStream.bufferedReader().use { reader ->
                        val buffer = CharArray(262_145)
                        var total = 0
                        while (total < buffer.size) {
                            val count = reader.read(buffer, total, buffer.size - total)
                            if (count < 0) break
                            total += count
                        }
                        if (total == buffer.size) throw IOException("Product response too large")
                        String(buffer, 0, total)
                    }
                parseProductResponse(barcode, body)
            } finally {
                connection.disconnect()
            }
        }
}
