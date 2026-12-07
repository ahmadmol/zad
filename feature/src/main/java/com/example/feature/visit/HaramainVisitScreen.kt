package com.example.feature.visit

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.designsystem.component.*
import com.example.designsystem.theme.IhsanTheme
import com.example.feature.core.util.openExternalActivity
import androidx.compose.ui.res.stringResource
import com.example.feature.R

object HaramainOfficialSources {
    const val NUSUK = "https://www.nusuk.sa/"
    const val SERVICES = "https://www.nusuk.sa/all-services"
}

@Composable
fun HaramainVisitScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    fun open(url: String) { openExternalActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    Column(Modifier.fillMaxSize()) {
        IhsanTopBar(stringResource(R.string.ui_haramain_visit_screen_ba851221), onNavigateBack = onBack)
        LazyColumn(
            Modifier.weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "visit_intro") {
                IhsanGlassCard(Modifier.fillMaxWidth()) {
                    IhsanIconContainer(Icons.Outlined.TravelExplore)
                    Text(stringResource(R.string.ui_haramain_visit_screen_3373606d), style = MaterialTheme.typography.headlineSmall)
                    Text(
                        stringResource(R.string.ui_haramain_visit_screen_a652fc04),
                        color = IhsanTheme.colors.textSecondary
                    )
                }
            }
            item(key = "visit_makkah") {
                IhsanGlassCard(Modifier.fillMaxWidth()) {
                    IhsanIllustration(IhsanScene.MAKKAH_KAABA, Modifier.fillMaxWidth().height(180.dp))
                    Text(stringResource(R.string.ui_haramain_visit_screen_f36d29ae), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.ui_haramain_visit_screen_ccc23fa5),
                        style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.textSecondary
                    )
                    IhsanActionCard(
                        stringResource(R.string.ui_haramain_visit_screen_0e6207b2),
                        stringResource(R.string.ui_haramain_visit_screen_75d5a26b),
                        Icons.Outlined.Mosque,
                        { open(HaramainOfficialSources.NUSUK) }
                    )
                }
            }
            item(key = "visit_madinah") {
                IhsanGlassCard(Modifier.fillMaxWidth()) {
                    IhsanIllustration(IhsanScene.MADINAH_NABAWI, Modifier.fillMaxWidth().height(180.dp))
                    Text(stringResource(R.string.ui_haramain_visit_screen_89aa7d6b), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.ui_haramain_visit_screen_c570b77d),
                        style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.textSecondary
                    )
                    IhsanActionCard(
                        stringResource(R.string.ui_haramain_visit_screen_0bdb44d5),
                        stringResource(R.string.ui_haramain_visit_screen_fdd3781b),
                        Icons.Outlined.LocationCity,
                        { open(HaramainOfficialSources.NUSUK) }
                    )
                }
            }
            item(key = "visit_rawdah") {
                IhsanActionCard(
                    stringResource(R.string.ui_haramain_visit_screen_6b4b0721),
                    stringResource(R.string.ui_haramain_visit_screen_2f0427b7),
                    Icons.Outlined.EventAvailable,
                    { open(HaramainOfficialSources.SERVICES) }
                )
            }
            item(key = "visit_aqsa") {
                IhsanGlassCard(Modifier.fillMaxWidth()) {
                    IhsanIllustration(IhsanScene.AQSA, Modifier.fillMaxWidth().height(180.dp))
                    Text(stringResource(R.string.ui_haramain_visit_screen_a1fdb476), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.ui_haramain_visit_screen_9bc2c6f5),
                        style = MaterialTheme.typography.bodySmall,
                        color = IhsanTheme.colors.textSecondary
                    )
                }
            }
            item(key = "visit_services") {
                IhsanPrimaryButton({ open(HaramainOfficialSources.SERVICES) }, Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.ui_haramain_visit_screen_1f1028e1))
                }
            }
            item(key = "visit_boundary") {
                Text(
                    stringResource(R.string.ui_haramain_visit_screen_60eafa3b),
                    style = MaterialTheme.typography.bodySmall,
                    color = IhsanTheme.colors.textSecondary
                )
            }
        }
    }
}
