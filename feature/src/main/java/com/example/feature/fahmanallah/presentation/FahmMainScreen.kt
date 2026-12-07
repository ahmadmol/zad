package com.example.feature.fahmanallah.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.fahmanallah.presentation.components.FahmHeroHeader
import com.example.feature.fahmanallah.presentation.components.FahmStationChipTile
import java.util.Locale
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun FahmMainScreen(
    viewModel: FahmViewModel,
    onNavigateToEpisodes: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToStations: () -> Unit,
    onNavigateToJourney: () -> Unit,
    onNavigateToSearch: () -> Unit,
    onNavigateToSaved: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val state by viewModel.mainState.collectAsStateWithLifecycle()
    val primaryColor = if (IhsanTheme.isDark) IhsanTheme.colors.accentContent else MaterialTheme.colorScheme.primary

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = com.example.designsystem.component.ihsanListContentPadding(horizontal = 0.dp, top = 0.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
            // Hero Header
            item {
                FahmHeroHeader(
                    onBackClick = onBackClick,
                    onSearchClick = onNavigateToSearch,
                    onSavedClick = onNavigateToSaved,
                    onSettingsClick = onNavigateToSettings
                )
            }

            if(state.isLoading) { item { com.example.designsystem.component.IhsanLoadingState() }; return@LazyColumn }
            if(state.error != null) {
                item {com.example.designsystem.component.IhsanErrorState(stringResource(R.string.ui_fahm_main_screen_231f1e90),message=state.error!!,onRetry=viewModel::reload)}
                return@LazyColumn
            }
            state.actionError?.let { message -> item {Text(message,color=MaterialTheme.colorScheme.error)} }
            // Journey Progress Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { onNavigateToJourney() },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(0.8.dp, IhsanTheme.colors.borderSubtle.copy(alpha = 0.5f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Map,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(28.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.ui_fahm_main_screen_3366d1b9),
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IhsanTheme.colors.textPrimary
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = stringResource(R.string.ui_fahm_main_screen_5810cd19, state.journeyProgress.completedCount),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = IhsanTheme.colors.textSecondaryMuted
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { state.journeyProgress.percentage / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                                color = primaryColor,
                                trackColor = primaryColor.copy(alpha = 0.15f),
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = "${state.journeyProgress.percentage}%",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryColor
                        )

                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = null,
                            tint = IhsanTheme.colors.textSecondaryMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Continue Lesson Card (if available)
            state.continueEpisode?.let { ep ->
                item {
                    val formattedNumber = String.format(Locale.getDefault(), "%02d", ep.number)

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable { onNavigateToDetail(ep.id) },
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (IhsanTheme.isDark) IhsanTheme.colors.surfaceMuted else primaryColor.copy(alpha = 0.08f)
                        ),
                        border = BorderStroke(1.dp, if (IhsanTheme.isDark) IhsanTheme.colors.borderSubtle else primaryColor.copy(alpha = 0.3f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayCircle,
                                contentDescription = stringResource(R.string.ui_fahm_main_screen_bb70bb19),
                                tint = primaryColor,
                                modifier = Modifier.size(36.dp)
                            )

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.ui_fahm_main_screen_91c68d25),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryColor
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Text(
                                    text = "الدرس $formattedNumber: ${ep.title}",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IhsanTheme.colors.textPrimary
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = null,
                                tint = primaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Stations Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ui_fahm_main_screen_ceb86bb3),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )

                    Text(
                        text = stringResource(R.string.correction_view_all),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        modifier = Modifier.clickable { onNavigateToStations() }
                    )
                }
            }

            // Stations Grid / Row
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.stations.chunked(4).forEach { rowStations ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowStations.forEach { station ->
                                FahmStationChipTile(
                                    station = station,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // View All Lessons Primary CTA Button
            item {
                Button(
                    onClick = onNavigateToEpisodes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ListAlt,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.ui_fahm_main_screen_15f24d93),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // About Program link
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clickable { onNavigateToAbout() },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.ui_fahm_main_screen_237939bb),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
}
