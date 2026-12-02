package fr.paris8.frigoflow.ui.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class BackupState(
    val busy: Boolean = false,
    val previewCount: Int? = null,
    val exported: Boolean = false,
    val imported: Int? = null,
    val skipped: Int = 0,
    val error: Boolean = false,
)

class BackupViewModel(private val foods: FoodRepository, private val files: BackupFiles) :
    ViewModel() {
    private val mutableState = MutableStateFlow(BackupState())
    val state = mutableState.asStateFlow()
    private var pending: List<Food>? = null

    private fun work(block: suspend () -> BackupState) {
        if (state.value.busy) return
        mutableState.value =
            state.value.copy(busy = true, error = false, exported = false, imported = null)
        viewModelScope.launch {
            try {
                mutableState.value = block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = state.value.copy(busy = false, error = true)
            }
        }
    }

    fun export(uri: Uri) = work {
        files.write(uri, foods.foods.first())
        BackupState(exported = true)
    }

    fun preview(uri: Uri) = work {
        val loaded = files.read(uri)
        pending = loaded
        BackupState(previewCount = loaded.size)
    }

    fun cancelPreview() {
        if (!state.value.busy) {
            pending = null
            mutableState.value = BackupState()
        }
    }

    fun confirm() = work {
        val rows = requireNotNull(pending)
        val count = foods.importBackup(rows)
        pending = null
        BackupState(imported = count, skipped = rows.size - count)
    }
}
