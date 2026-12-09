package com.example.feature.duas

import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.feature.R
import com.example.feature.core.util.openExternalActivity
import com.example.feature.duas.domain.model.Dua
import com.example.feature.quran.util.OfficialRecitationLink

private val verseReference = Regex("""القرآن الكريم\s+(\d{1,3}):(\d{1,3})""")

internal fun Dua.verifiedVerseReference(): Pair<Int, Int>? =
    verseReference.find(reference)?.destructured?.let { (surah, ayah) -> surah.toInt() to ayah.toInt() }

@Composable
internal fun DuaReadAloud(dua: Dua, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val recitationPage = dua.verifiedVerseReference()?.let { (surah, ayah) -> OfficialRecitationLink.quranComVerse(surah, ayah) }
    if (recitationPage != null) {
        OutlinedButton(
            modifier = modifier,
            onClick = { openExternalActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(recitationPage))) }
        ) { Text(stringResource(R.string.dua_listen_verse)) }
        return
    }

    val main = remember { Handler(Looper.getMainLooper()) }
    var requested by remember(dua.id) { mutableStateOf(false) }
    var playing by remember(dua.id) { mutableStateOf(false) }
    var available by remember(dua.id) { mutableStateOf<Boolean?>(null) }
    var engine by remember(dua.id) { mutableStateOf<TextToSpeech?>(null) }

    if (requested) DisposableEffect(dua.id) {
        var active = true
        val player = TextToSpeech(context.applicationContext) { status ->
            main.post {
                if (!active) return@post
                val speech = engine
                available = status == TextToSpeech.SUCCESS && runCatching {
                    val voice = speech?.voices?.firstOrNull {
                        it.locale.language == "ar" && !it.isNetworkConnectionRequired &&
                            TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty()
                    }
                    voice != null && speech?.setVoice(voice) == TextToSpeech.SUCCESS
                }.getOrDefault(false)
            }
        }
        engine = player
        player.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { main.post { if (active) playing = false } }
            override fun onError(utteranceId: String?) {
                main.post { if (active) { playing = false; available = false } }
            }
        })
        onDispose {
            active = false
            player.stop()
            player.shutdown()
        }
    }

    fun speak() {
        playing = engine?.speak(dua.text, TextToSpeech.QUEUE_FLUSH, null, dua.id.toString()) == TextToSpeech.SUCCESS
        if (!playing) available = false
    }
    LaunchedEffect(available) {
        if (available == true && lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) speak()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        engine?.stop()
        playing = false
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedButton(
            enabled = !requested || available != null,
            onClick = {
                when {
                    playing -> { engine?.stop(); playing = false }
                    available == true -> speak()
                    available == false -> { available = null; requested = false }
                    else -> requested = true
                }
            }
        ) {
            Text(stringResource(when {
                playing -> R.string.dua_stop_reading
                requested && available == null -> R.string.dua_loading_voice
                available == false -> R.string.common_retry
                else -> R.string.dua_read_aloud
            }))
        }
        if (available == false) Text(stringResource(R.string.dua_voice_unavailable), style = MaterialTheme.typography.bodySmall)
    }
}
