package com.example.feature.ehsan.domain.repository

import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.ehsan.domain.model.DonationStatus
import kotlinx.coroutines.flow.Flow

/** The person's private record of good deeds on this device. */
interface ContributionsRepository {
    fun observe(): Flow<List<Donation>>
    suspend fun add(text: String, kind: String)
    suspend fun setDone(id: Long, done: Boolean)
    suspend fun remove(id: Long)
    /** Puts back exactly what [remove] took out. */
    suspend fun restore(contribution: Donation)
    /** Deletes image files that no record uses any more. Call it once a removal can no longer be undone. */
    suspend fun releaseImages(contribution: Donation)

    companion object {
        const val PRIVATE_ORIGIN = "PRIVATE"
        const val MAX_LENGTH = 60
        val kinds = listOf("صدقة", "مساعدة", "زيارة", "هدية")
    }
}

val Donation.isDone: Boolean get() = DonationStatus.fromStorage(status) == DonationStatus.FULFILLED
