package fr.paris8.frigoflow.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BackupFiles(context: Context) {
    private val resolver = context.applicationContext.contentResolver

    suspend fun write(uri: Uri, foods: List<Food>) =
        withContext(Dispatchers.IO) {
            val text = FoodBackupCodec.encode(foods)
            requireNotNull(resolver.openOutputStream(uri, "wt"))
                .bufferedWriter(Charsets.UTF_8)
                .use { it.write(text) }
        }

    suspend fun read(uri: Uri): List<Food> =
        withContext(Dispatchers.IO) {
            val bytes =
                requireNotNull(resolver.openInputStream(uri)).use { input ->
                    val output = java.io.ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        require(output.size() + count <= FoodBackupCodec.MAX_BYTES)
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
            require(bytes.size <= FoodBackupCodec.MAX_BYTES)
            FoodBackupCodec.decode(bytes.toString(Charsets.UTF_8))
        }
}
