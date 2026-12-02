package fr.paris8.frigoflow.ui.scan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.data.LookupResult
import fr.paris8.frigoflow.data.ProductLookupRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ScanState(val loading: Boolean = false, val result: LookupResult? = null)

class ScanViewModel(
    private val repository: ProductLookupRepository,
    private val saved: SavedStateHandle,
) : ViewModel() {
    val code = saved.getStateFlow("barcode", "")
    private val mutableState = MutableStateFlow(ScanState())
    val state = mutableState.asStateFlow()
    private var request: Job? = null

    init {
        if (saved.get<Boolean>("submitted") == true) lookup(code.value)
    }

    fun editCode(value: String) {
        request?.cancel()
        saved["barcode"] = value.take(32)
        saved["submitted"] = false
        mutableState.value = ScanState()
    }

    fun lookup(value: String = code.value) {
        if (mutableState.value.loading) return
        saved["barcode"] = value.trim()
        saved["submitted"] = true
        mutableState.value = ScanState(loading = true)
        request = viewModelScope.launch {
            mutableState.value = ScanState(result = repository.lookup(code.value))
        }
    }

    fun reset() {
        editCode("")
    }
}
