package com.example.feature.fahmanallah.presentation

import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.fahmanallah.presentation.components.FahmStationCard
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun FahmStationsScreen(
    viewModel: FahmViewModel,
    onBackClick: () -> Unit
) {
    val state by viewModel.mainState.collectAsStateWithLifecycle()
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding().padding(top = 10.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = IhsanTheme.colors.textPrimary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column {
                Text(
                    text = stringResource(R.string.ui_fahm_main_screen_ceb86bb3),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (IhsanTheme.isDark) IhsanTheme.colors.textPrimary else primary
                )

                Text(
                    text = stringResource(R.string.ui_fahm_stations_screen_9db0afb1),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = IhsanTheme.colors.textSecondaryMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        if (state.isLoading) {
            com.example.designsystem.component.IhsanLoadingState()
            return@Column
        }
        state.error?.let { message ->
            com.example.designsystem.component.IhsanErrorState(stringResource(R.string.ui_fahm_stations_screen_2350b488),message=message,onRetry=viewModel::reload)
            return@Column
        }
        if (state.stations.isEmpty()) {
            com.example.designsystem.component.IhsanEmptyState(title=stringResource(R.string.ui_fahm_stations_screen_c7952281),message=stringResource(R.string.ui_fahm_stations_screen_5e3cac84))
            return@Column
        }

        // Stations List
        LazyColumn(
            modifier = Modifier
                .fillMaxSize(),
                contentPadding = com.example.designsystem.component.ihsanListContentPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = state.stations,
                key = { station -> station.id }
            ) { station ->
                FahmStationCard(
                    station = station
                )
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
