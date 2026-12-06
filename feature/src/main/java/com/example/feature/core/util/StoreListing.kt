package com.example.feature.core.util

import android.content.Context
import android.content.Intent
import android.net.Uri

/** Public Play listing for this install's package (QA builds resolve to their own package id). */
fun storeListingWebUrl(packageName: String): String =
    "https://play.google.com/store/apps/details?id=$packageName"

/**
 * Opens the app's store listing, preferring the Play Store app and falling back to the browser.
 * Both targets are optional capabilities, so a missing handler shows the standard message instead of crashing.
 */
fun openStoreListing(context: Context) {
    val packageName = context.packageName
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
    val opened = openExternalActivity(context, market, onUnavailable = {})
    if (!opened) {
        openExternalActivity(context, Intent(Intent.ACTION_VIEW, Uri.parse(storeListingWebUrl(packageName))))
    }
}
