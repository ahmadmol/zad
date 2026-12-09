package com.example.feature.live

import androidx.annotation.DrawableRes
import com.example.feature.R

/**
 * Official Saudi Broadcasting Authority live sources for the Two Holy Mosques.
 *
 * Primary: HTTPS HLS (ExoPlayer). Fallback: official YouTube channel live embed.
 * YouTube channel IDs are published on saudiatv.sba.sa.
 */
object LiveStreamSources {
    /** Stable publisher portal; external navigation only, never a rehosting grant. */
    const val OFFICIAL_LIVE_PORTAL = "https://haramain.prh.gov.sa/ar/live"
    const val HARAM_PHOTO_SOURCE = "https://commons.wikimedia.org/wiki/File:View_of_the_courtyard_of_the_Great_Mosque_of_Mecca,_Saudi_Arabia_(3).jpg"
    const val NABAWI_PHOTO_SOURCE = "https://commons.wikimedia.org/wiki/File:Medium_shot_of_the_Green_Dome_at_The_Prophet%27s_Mosque_(Al_Masjid-e-Nabawi).jpg"
    // In-app HLS enabled by the project owner on 2026-11-30 (YouTube embed is blocked by the publisher).
    // Falls back to the YouTube embed automatically if a stream fails. Confirm broadcast rights before store release.
    const val DIRECT_HLS_APPROVED = true
    /** قناة القرآن الكريم — live from Masjid al-Haram (Makkah) */
    const val HARAM_HLS =
        "https://cdn-globecast.akamaized.net/live/eds/saudi_quran/hls_roku/index.m3u8"
    const val HARAM_YOUTUBE_CHANNEL_ID = "UCos52azQNBgW63_9uDJoPDA"

    /** قناة السنة النبوية — live from Masjid an-Nabawi (Madinah) */
    const val NABAWI_HLS =
        "https://cdn-globecast.akamaized.net/live/eds/saudi_sunnah/hls_roku/index.m3u8"
    const val NABAWI_YOUTUBE_CHANNEL_ID = "UCROKYPep-UuODNwyipe6JMw"

    fun youtubeEmbedUrl(channelId: String): String =
        "https://www.youtube.com/embed/live_stream?channel=$channelId&autoplay=1&playsinline=1&rel=0"

    fun youtubeChannelLiveUrl(channelId: String): String =
        "https://www.youtube.com/channel/$channelId/live"
}

enum class LiveSourceType(
    val id: String,
    val tabTitle: String,
    val screenTitle: String,
    val sourceName: String,
    val description: String,
    val hlsUrl: String,
    val youtubeChannelId: String,
    val locationName: String,
    @DrawableRes val photo: Int
) {
    HARAM(
        id = "haram",
        tabTitle = "المسجد الحرام",
        screenTitle = "البث المباشر - المسجد الحرام",
        sourceName = "المسجد الحرام - مكة المكرمة",
        description = "شاهد البث المباشر من بيت الله الحرام",
        hlsUrl = LiveStreamSources.HARAM_HLS,
        youtubeChannelId = LiveStreamSources.HARAM_YOUTUBE_CHANNEL_ID,
        locationName = "مكة المكرمة",
        photo = R.drawable.ihsan_live_haram
    ),
    NABAWI(
        id = "nabawi",
        tabTitle = "المسجد النبوي",
        screenTitle = "البث المباشر - المسجد النبوي",
        sourceName = "المسجد النبوي - المدينة المنورة",
        description = "شاهد البث المباشر من المسجد النبوي الشريف",
        hlsUrl = LiveStreamSources.NABAWI_HLS,
        youtubeChannelId = LiveStreamSources.NABAWI_YOUTUBE_CHANNEL_ID,
        locationName = "المدينة المنورة",
        photo = R.drawable.ihsan_live_nabawi
    );

    companion object {
        fun fromUrlOrTitle(hlsUrl: String?, title: String?): LiveSourceType {
            return if (hlsUrl?.contains("saudi_sunnah") == true ||
                title?.contains("النبوي") == true ||
                title?.contains("nabawi", ignoreCase = true) == true) {
                NABAWI
            } else {
                HARAM
            }
        }
    }
}
