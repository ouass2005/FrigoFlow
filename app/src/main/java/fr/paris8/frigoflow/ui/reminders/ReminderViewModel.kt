package fr.paris8.frigoflow.ui.reminders

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.paris8.frigoflow.notifications.ReminderController
import fr.paris8.frigoflow.notifications.ReminderSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ReminderUiState(
    val settings: ReminderSettings? = null,
    val busy: Boolean = false,
    val failed: Boolean = false,
    val testSent: Boolean? = null,
)

class ReminderViewModel(private val controller: ReminderController) : ViewModel() {
    private val mutableState = MutableStateFlow(ReminderUiState())
    val state = mutableState.asStateFlow()
    private var operation: Job? = null

    init {
        reload()
    }

    suspend fun awaitInitialRead() {
        state.first { !it.busy && (it.settings != null || it.failed) }
    }

    fun reload() {
        if (!mutableState.value.busy) perform { ReminderUiState(settings = controller.read()) }
    }

    fun save(settings: ReminderSettings) {
        operation?.cancel()
        perform {
            controller.update(settings)
            ReminderUiState(settings = controller.read())
        }
    }

    fun sendTest() {
        if (!mutableState.value.busy)
            perform {
                val sent = controller.sendTest()
                ReminderUiState(settings = controller.read(), testSent = sent)
            }
    }

    private fun perform(action: suspend () -> ReminderUiState) {
        mutableState.value = mutableState.value.copy(busy = true, failed = false, testSent = null)
        operation = viewModelScope.launch {
            try {
                mutableState.value = action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(busy = false, failed = true)
            }
        }
    }
}
