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
import com.example.feature.live.LiveStreamSources

@Composable
fun ContentAttributionsDialog(onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.ui_content_attributions_dialog_99f440eb)) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(stringResource(R.string.ui_content_attributions_dialog_89939285))
                Text(stringResource(R.string.ui_content_attributions_dialog_8d7233c2))
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_35381f50), "https://tanzil.net/docs/Text_License")
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_6b5de89c), "https://creativecommons.org/licenses/by/3.0/")
                Text(stringResource(R.string.ui_content_attributions_dialog_45c81b99))
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_420fd51a), "https://tanzil.net/docs/Quran_Metadata")
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_a54c6aa5), "https://github.com/aliftype/amiri")
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_d412513f), "https://github.com/IBM/plex")
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_99b1b52d), "https://github.com/ThomasJockin/readexpro")
                Text(stringResource(R.string.ui_content_attributions_dialog_216f7f7d))
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_20c38b3b), "https://hadeethenc.com/ar/")
                Text(stringResource(R.string.ui_content_attributions_dialog_0a0632a3))
                Text(stringResource(R.string.ui_content_attributions_dialog_777db8fa))
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_6512ed92), "https://github.com/batoulapps/adhan-kotlin")
                Text(stringResource(R.string.ui_content_attributions_dialog_c9c984b3))
                SourceLink("EveryAyah", "https://everyayah.com/")
                SourceLink(stringResource(R.string.ui_content_attributions_dialog_e9ed958d), LiveStreamSources.OFFICIAL_LIVE_PORTAL)
                SourceLink("صورة المسجد الحرام · Richard Mortel", LiveStreamSources.HARAM_PHOTO_SOURCE)
                SourceLink("ترخيص صورة المسجد الحرام · CC BY 2.0", "https://creativecommons.org/licenses/by/2.0/")
                SourceLink("صورة المسجد النبوي · TheHadiRahim · CC0", LiveStreamSources.NABAWI_PHOTO_SOURCE)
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
            .onFailure { com.example.feature.core.notification.UserMessageNotifier.notify(context, context.getString(R.string.ui_content_attributions_dialog_1724e53c)) }
    }) { Text(title) }
}
