package com.example.feature.dashboard

import com.example.feature.dashboard.presentation.SearchResultKind
import com.example.feature.dashboard.presentation.GlobalLearningSearchViewModel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import com.example.designsystem.theme.IhsanTheme
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.feature.R
import com.example.feature.asma.presentation.AsmaAction
import com.example.feature.asma.presentation.AsmaViewModel
import com.example.feature.azkar.presentation.AzkarAction
import com.example.feature.azkar.presentation.AzkarViewModel
import com.example.feature.duas.presentation.DuaAction
import com.example.feature.duas.presentation.DuaViewModel
import com.example.feature.ehsan.presentation.EhsanViewModel
import com.example.feature.hadith.presentation.HadithAction
import com.example.feature.hadith.presentation.HadithViewModel
import com.example.feature.quran.presentation.QuranAction
import com.example.feature.quran.presentation.QuranViewModel
import org.koin.androidx.compose.koinViewModel
import androidx.compose.ui.res.stringResource

/** Landing view shown while the query is blank: category grid, popular searches and a tip. Stateless. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GlobalSearchLanding(
    isDark: Boolean,
    onCategoryClick: (SearchCategory) -> Unit,
    onSuggestionClick: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Categories Title
        item {
            Text(
                text = stringResource(R.string.ui_global_search_landing_115f5c2e),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            )
        }

        // Keep complete category labels readable with larger accessibility fonts.
        item {
            val categories = SearchCategory.entries.toTypedArray()
            val columns = if (androidx.compose.ui.platform.LocalDensity.current.fontScale > 1.15f &&
                androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 500) 3 else 4
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (rowIndex in 0 until (categories.size + columns - 1) / columns) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (colIndex in 0 until columns) {
                            val catIndex = rowIndex * columns + colIndex
                            if (catIndex < categories.size) {
                                val category = categories[catIndex]
                                Surface(
                                    onClick = { onCategoryClick(category) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDark) IhsanTheme.colors.surfaceElevated else SoftMint,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = 1.dp,
                                        color = if (isDark) IhsanTheme.colors.borderSubtle else Color(0xFFE4EFEA)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 36.dp)
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 4.dp, vertical = 8.dp)
                                    ) {

                                        Text(
                                            text = category.title,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Popular Searches List Items
        val popularSearches = listOf(
            "سورة الكهف",
            "دعاء السفر",
            "أذكار الصباح",
            "أسماء الله الحسنى",
            "المسجد الحرام بث مباشر"
        )

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = if (isDark) IhsanTheme.colors.surfaceElevated else Color.White,
                border = BorderStroke(.5.dp, IhsanTheme.colors.borderSubtle), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(stringResource(R.string.ui_global_search_landing_c90c85fe), fontSize = 16.sp, fontWeight = FontWeight.Bold,
                        color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal, modifier = Modifier.padding(bottom = 8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        popularSearches.forEach { suggestion ->
                            Surface(onClick = { onSuggestionClick(suggestion) },
                                shape = RoundedCornerShape(14.dp), color = if (isDark) IhsanTheme.colors.surfaceBase else SoftMint) {
                                Row(Modifier.padding(horizontal = 10.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Search, null, tint = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal, modifier = Modifier.size(14.dp))
                                    Text(suggestion, Modifier.padding(start = 5.dp), fontSize = 11.sp,
                                        color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tip Card
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = if (isDark) IhsanTheme.colors.surfaceElevated else SoftMint,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (isDark) IhsanTheme.colors.borderSubtle else Color(0xFFE0ECE8)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (isDark) IhsanTheme.colors.surfaceMuted else Color(0xFFFEF3C7)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = "نصيحة",
                            tint = if (IhsanTheme.isDark) IhsanTheme.colors.warning else Color(0xFFF59E0B),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = stringResource(R.string.ui_global_search_landing_7f6eeca0),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) IhsanTheme.colors.textPrimary else DeepTeal
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.ui_global_search_landing_ce3178c5),
                            fontSize = 12.sp,
                            color = if (isDark) IhsanTheme.colors.textBody else Color(0xFF37474F),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}
