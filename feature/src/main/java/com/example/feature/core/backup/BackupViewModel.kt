package com.example.feature.core.backup

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class BackupEvent { SAVED, RESTORED, UNDONE }

@Immutable
data class BackupUiState(
    val busy: Boolean = false,
    val problem: BackupProblem? = null,
    val event: BackupEvent? = null,
    val preview: BackupSummary? = null,
    val canUndo: Boolean = false
)

class BackupViewModel(private val manager: BackupManager) : ViewModel() {
    private val _state = MutableStateFlow(BackupUiState(canUndo = manager.canUndoRestore()))
    val state = _state.asStateFlow()
    val lastBackupAt = manager.lastBackupAt.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Kept only in memory while the system file picker is open. */
    private var password: String? = null
    private var opened: BackupContent? = null

    fun choosePassword(value: String) { password = value }

    fun save(target: Uri?) {
        val secret = password.also { password = null }
        if (target == null) return
        if (secret == null) {
            // The app was closed while the file picker was open, so the password is gone: leave no empty file behind.
            run({ manager.discard(target); throw BackupException(BackupProblem.STORAGE) }) { it }
            return
        }
        run({ manager.save(target, secret) }) { it.copy(event = BackupEvent.SAVED) }
    }

    fun open(source: Uri, secret: String) = run({ opened = manager.open(source, secret) }) { it.copy(preview = opened?.summary()) }

    fun restore() {
        val content = opened ?: return
        run({ manager.restore(content); opened = null }) { it.copy(event = BackupEvent.RESTORED, preview = null) }
    }

    fun undoRestore() = run({ manager.undoRestore() }) { it.copy(event = BackupEvent.UNDONE) }

    fun cancelRestore() { opened = null; _state.update { it.copy(preview = null, problem = null) } }
    fun eventShown() = _state.update { it.copy(event = null) }
    fun problemShown() = _state.update { it.copy(problem = null) }

    private fun run(work: suspend () -> Unit, done: (BackupUiState) -> BackupUiState) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, problem = null, event = null) }
        viewModelScope.launch {
            try { work(); _state.update(done) }
            catch (error: BackupException) { _state.update { it.copy(problem = error.problem) } }
            finally { _state.update { it.copy(busy = false, canUndo = manager.canUndoRestore()) } }
        }
    }
}
