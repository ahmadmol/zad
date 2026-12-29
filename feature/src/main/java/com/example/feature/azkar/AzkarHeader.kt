package com.example.feature.azkar

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.IhsanSearchBar
import com.example.feature.R

@Composable
internal fun AzkarSearchField(query: String, onQueryChange: (String) -> Unit) {
    val focus = LocalFocusManager.current
    IhsanSearchBar(
        query = query,
        onQueryChange = onQueryChange,
        onClear = { onQueryChange("") },
        placeholder = stringResource(R.string.azkar_search_placeholder),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
}
