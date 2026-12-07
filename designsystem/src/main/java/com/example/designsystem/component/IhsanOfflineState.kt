package com.example.designsystem.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.res.stringResource
import com.example.designsystem.R

/** Screen state; retry must reconnect to the caller's real operation. */
@Composable
fun IhsanOfflineState(modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null, compact: Boolean = false) {
    if (compact) {
        Surface(modifier.fillMaxSize(), color = IhsanTheme.colors.surfaceElevated) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.SignalWifiOff, null, Modifier.size(28.dp), tint = IhsanTheme.colors.accentContent)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.ui_ihsan_offline_state_ef4fb64d), style = MaterialTheme.typography.titleSmall, color = IhsanTheme.colors.textPrimary)
                Text(stringResource(R.string.ui_ihsan_offline_state_2e7317c4), style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                if (onRetry != null) TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = onRetry) { Text(stringResource(R.string.ui_ihsan_offline_state_12e1f7e2)) }
            }
        }
        return
    }
    IhsanEmptyState(
        title = stringResource(R.string.ui_ihsan_offline_state_ef4fb64d),
        message = stringResource(R.string.ui_ihsan_offline_state_16dff8fc),
        icon = Icons.Default.SignalWifiOff,
        primaryActionLabel = if (onRetry != null) "تجربة مرة أخرى" else null,
        onPrimaryAction = onRetry,
        modifier = modifier
    )
}
