package com.example.feature.sanhya.presentation.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.designsystem.component.IhsanEmptyState
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun StoryEmptyState(title: String, message: String, modifier: Modifier = Modifier,
    onRetryClick: (() -> Unit)? = null) {
    IhsanEmptyState(title = title, message = message, modifier = modifier,
        primaryActionLabel = if (onRetryClick != null) stringResource(R.string.ui_ehsan_advanced_filters_93b11346) else null, onPrimaryAction = onRetryClick)
}
