package com.example.feature.reminders

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/** No replay after a background or rotation event. The drawer entry remains available. */
@Composable
fun QuietReminderBanner(onOpen: (ReminderMessage) -> Unit) {
    val owner = LocalLifecycleOwner.current
    var visible by remember { mutableStateOf<Pair<AzkarReminderKind, ReminderMessage>?>(null) }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            try {
                ReminderNotifications.quietMessages.collectLatest {
                    visible = it
                    delay(7_000)
                    visible = null
                }
            } finally { visible = null }
        }
    }
    val (kind, message) = visible ?: return
    val colors = IhsanTheme.colors
    Surface(
        onClick = { visible = null; onOpen(message) },
        modifier = Modifier.statusBarsPadding().padding(12.dp).fillMaxWidth(),
        shape = RoundedCornerShape(20.dp), color = colors.surfaceElevated, shadowElevation = 6.dp
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(kind.art), null, Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(message.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                Text(message.body, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            IconButton(onClick = { visible = null }) {
                Icon(Icons.Default.Close, stringResource(R.string.notice_close), tint = colors.textPrimary)
            }
        }
    }
}
