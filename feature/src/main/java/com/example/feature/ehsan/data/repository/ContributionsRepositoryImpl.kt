package com.example.feature.ehsan.data.repository

import com.example.feature.ehsan.data.image.EhsanImageStore
import com.example.feature.ehsan.data.local.dao.DonationDao
import com.example.feature.ehsan.data.local.entity.DonationEntity
import com.example.feature.ehsan.data.local.entity.toDomain
import com.example.feature.ehsan.data.local.entity.toEntity
import com.example.feature.ehsan.domain.model.Donation
import com.example.feature.ehsan.domain.repository.ContributionsRepository
import com.example.feature.ehsan.domain.repository.ContributionsRepository.Companion.MAX_LENGTH
import com.example.feature.ehsan.domain.repository.ContributionsRepository.Companion.PRIVATE_ORIGIN
import com.example.feature.ehsan.domain.repository.ContributionsRepository.Companion.kinds
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Uses the existing table, so offers and requests written with earlier versions stay in the same record. */
class ContributionsRepositoryImpl(
    private val dao: DonationDao,
    private val images: EhsanImageStore? = null
) : ContributionsRepository {
    override fun observe(): Flow<List<Donation>> = dao.getAllDonations()
        .map { rows -> rows.filter { it.origin != "DEMO" }.map { it.toDomain() } }

    override suspend fun add(text: String, kind: String) {
        val title = text.trim()
        require(title.isNotEmpty() && title.length <= MAX_LENGTH && kind in kinds)
        dao.insertDonation(DonationEntity(title = title, description = "", category = kind, location = "", type = "OFFER",
            status = "AVAILABLE", donorName = "", phoneNumber = "", createdAt = System.currentTimeMillis(), origin = PRIVATE_ORIGIN))
    }

    override suspend fun setDone(id: Long, done: Boolean) = dao.updateDonationStatus(id, if (done) "COMPLETED" else "AVAILABLE")

    override suspend fun remove(id: Long) { dao.getDonationById(id)?.let { dao.deleteDonation(it) } }

    override suspend fun restore(contribution: Donation) = dao.insertDonation(contribution.toEntity())

    override suspend fun releaseImages(contribution: Donation) {
        if (contribution.imageUrl != null) images?.deleteUnreferenced(contribution.imageUrl, dao.getAllDonations().first().map { it.imageUrl })
    }
}
