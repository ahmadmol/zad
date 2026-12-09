package com.example.feature.quran.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.feature.quran.data.download.PermanentQuranDownloadException
import com.example.feature.quran.data.download.QuranAudioDownloader
import com.example.feature.quran.data.download.TransientQuranDownloadException
import com.example.feature.quran.domain.repository.QuranRepository
import com.example.feature.quran.util.QuranAudioSourceResolver
import java.io.File

class QuranDownloadWorker(
    context: Context,
    workerParams: WorkerParameters,
    private val repository: QuranRepository,
    private val downloader: QuranAudioDownloader
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        // Also block work that was queued by an older installation.
        if (!com.example.feature.quran.util.RecitationAvailability.RECORDINGS_APPROVED) {
            return Result.failure(workDataOf("error" to com.example.feature.quran.util.RecitationAvailability.MESSAGE))
        }
        val surahId = inputData.getInt("surah_id", -1)
        val readerId = inputData.getString("reader_id")
            ?: com.example.feature.quran.util.RecitationAvailability.DEFAULT_READER_ID
        
        if (surahId == -1) {
            return Result.failure(workDataOf("error" to "Missing surah id"))
        }

        val ayahs = repository.getAyahsBySurah(surahId)
        val total = ayahs.size
        if (total == 0) {
            return Result.failure(workDataOf("error" to "Surah has no ayahs"))
        }

        var downloadedCount = 0

        ayahs.forEach { verse ->
            val urlString = QuranAudioSourceResolver.remoteUrl(readerId, surahId, verse.verseNumber)
            try {
                val surahStr = surahId.toString().padStart(3, '0')
                val ayahStr = verse.verseNumber.toString().padStart(3, '0')
                val fileName = "${readerId}_${surahStr}_${ayahStr}.mp3"
                val file = File(applicationContext.filesDir, "quran_audio/$fileName")
                
                downloader.download(urlString, file)
                repository.saveDownloadedAyah(surahId, verse.verseNumber, readerId, file.absolutePath)
                downloadedCount++
                setProgress(workDataOf("progress" to (downloadedCount * 100 / total)))
            } catch (error: TransientQuranDownloadException) {
                // Bounded: an endlessly re-enqueued job would show "waiting for network" forever while online.
                return if (runAttemptCount + 1 >= MAX_ATTEMPTS) {
                    Result.failure(workDataOf("error" to "تعذر تنزيل التلاوة بعد عدة محاولات؛ أعد المحاولة لاحقًا"))
                } else {
                    Result.retry()
                }
            } catch (error: PermanentQuranDownloadException) {
                return Result.failure(workDataOf("error" to (error.message ?: "Download failed")))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                return Result.failure(workDataOf("error" to "تعذر حفظ ملف التلاوة على الجهاز"))
            }
        }

        return Result.success(workDataOf("progress" to 100))
    }

    private companion object {
        const val MAX_ATTEMPTS = 5
    }
}
