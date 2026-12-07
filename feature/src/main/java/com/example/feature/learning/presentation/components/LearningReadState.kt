package com.example.feature.learning.presentation.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanErrorState
import com.example.designsystem.component.IhsanLoadingState
import androidx.compose.ui.res.stringResource
import com.example.feature.R

/** Prevents a storage failure or initial read being rendered as an empty saved library. */
@Composable
fun LearningReadState(loading: Boolean, error: String?, onRetry: () -> Unit): Boolean {
    when {
        loading -> {
            // Local reads usually finish in a few frames; only show a spinner if this one is genuinely slow.
            var showSpinner by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            androidx.compose.runtime.LaunchedEffect(Unit) { kotlinx.coroutines.delay(300); showSpinner = true }
            if (showSpinner) IhsanLoadingState(message = stringResource(R.string.ui_learning_read_state_fb143b26), modifier = Modifier.fillMaxWidth().padding(16.dp))
        }
        error != null -> IhsanErrorState(stringResource(R.string.ui_learning_read_state_c19e997e), message = error,
            retryLabel = "إعادة المحاولة", onRetry = onRetry, modifier = Modifier.fillMaxWidth().padding(16.dp))
    }
    return loading || error != null
}

@Composable
fun LearningActionError(error: String?, onRetry: () -> Unit) {
    if (error != null) Column(Modifier.fillMaxWidth().padding(16.dp)) {
        Text(error, color = MaterialTheme.colorScheme.error)
        TextButton(onClick = onRetry) { Text(stringResource(R.string.ui_learning_read_state_3dfdd4a5)) }
    }
}
