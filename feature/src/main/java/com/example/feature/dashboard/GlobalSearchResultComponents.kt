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
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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

@Composable
internal fun SearchCategoryHeader(title: String, iconRes: Int, isDark: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
    ) {
        SearchSymbol(iconRes, Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = if (isDark) IhsanTheme.colors.accentContent else DeepTeal
        )
    }
}

@Composable
internal fun SearchResultCard(
    tag: String,
    title: String,
    subtitle: String,
    iconRes: Int,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = IhsanTheme.colors.surfaceElevated,
        border = androidx.compose.foundation.BorderStroke(
            width = 1.dp,
            color = IhsanTheme.colors.borderSubtle
        ),
        shadowElevation = 0.5.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isDark) IhsanTheme.colors.surfaceMuted else SoftMint),
                contentAlignment = Alignment.Center
            ) {
                SearchSymbol(iconRes, Modifier.size(22.dp))
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tag,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isDark) IhsanTheme.colors.accentContent else DeepTeal.copy(alpha = 0.8f)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                    color = IhsanTheme.colors.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = IhsanTheme.colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = IhsanTheme.colors.textDisabled,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
internal fun SearchSymbol(iconRes: Int, modifier: Modifier = Modifier) {
    val symbol = when (iconRes) {
        R.drawable.ic_search_quran -> Icons.AutoMirrored.Filled.MenuBook
        R.drawable.ic_search_dua -> Icons.Default.VolunteerActivism
        R.drawable.ic_search_azkar -> Icons.Default.WbSunny
        R.drawable.ic_search_hadith -> Icons.Default.AutoStories
        R.drawable.ic_search_ehsan -> Icons.Default.FavoriteBorder
        R.drawable.ic_search_asma -> Icons.Default.TextFields
        R.drawable.ic_search_tasbih -> Icons.Default.TouchApp
        android.R.drawable.ic_media_play -> Icons.Default.PlayCircleOutline
        else -> Icons.Default.Mosque
    }
    Icon(symbol, null, modifier = modifier, tint = IhsanTheme.colors.accentContent)
}
