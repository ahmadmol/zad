package com.example.feature.core.presentation

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.example.feature.R

@Composable
fun ContentAttributionsDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.ui_content_attributions_dialog_99f440eb)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_content_attributions_dialog_89939285))
                Text(stringResource(R.string.ui_content_attributions_dialog_8d7233c2))
                SourceLink("مصدر القرآن", "https://tanzil.net/docs/Text_License")
                SourceLink("ترخيص CC BY 3.0", "https://creativecommons.org/licenses/by/3.0/")
                Text(stringResource(R.string.ui_content_attributions_dialog_45c81b99))
                SourceLink("بيانات Tanzil", "https://tanzil.net/docs/Quran_Metadata")
                SourceLink("خط Amiri وترخيصه", "https://github.com/aliftype/amiri")
                Text(stringResource(R.string.ui_content_attributions_dialog_216f7f7d))
                SourceLink("موسوعة الحديث وشروط النشر", "https://hadeethenc.com/ar/")
                Text(stringResource(R.string.ui_content_attributions_dialog_0a0632a3))
                Text(stringResource(R.string.ui_content_attributions_dialog_777db8fa))
                SourceLink("مكتبة حساب الصلاة", "https://github.com/batoulapps/adhan-kotlin")
                Text(stringResource(R.string.ui_content_attributions_dialog_c9c984b3))
                SourceLink("EveryAyah", "https://everyayah.com/")
                SourceLink("بوابة الحرمين الرسمية — مشاهدة خارج التطبيق", com.example.feature.live.LiveStreamSources.OFFICIAL_LIVE_PORTAL)
                Text(stringResource(R.string.ui_content_attributions_dialog_9aba11ae))
                Text(stringResource(R.string.ui_content_attributions_dialog_a1897a9f))
            }
        }, confirmButton = { TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = onDismiss) { Text(stringResource(R.string.common_close)) } })
}

@Composable
private fun SourceLink(title: String, url: String) {
    val context = LocalContext.current
    TextButton(colors = com.example.designsystem.theme.ihsanTextButtonColors(), onClick = {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, "تعذر فتح المصدر في المتصفح") }
    }) { Text(title) }
}
