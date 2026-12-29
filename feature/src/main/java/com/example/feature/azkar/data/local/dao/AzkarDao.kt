package com.example.feature.azkar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.feature.azkar.data.local.entity.DailyStatEntity
import com.example.feature.azkar.data.local.entity.ZikrEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AzkarDao {
    /** A rejected tap changes neither counter nor statistics; failure rolls both writes back. */
    @Transaction
    suspend fun incrementCounterAndStat(zikrId: Long, date: String): Boolean {
        val zikr = getZikrById(zikrId) ?: return false
        val current = if (zikr.category != "تسبيح" && zikr.lastUpdatedDate != date) 0 else zikr.currentCount
        // The tasbih counter runs in rounds, so it keeps counting past one goal.
        if (zikr.category != "تسبيح" && zikr.targetCount != 0 && current >= zikr.targetCount) return false
        incrementZikrCount(zikrId,date)
        if (getStatByDate(date) == null) insertOrUpdateDailyStat(DailyStatEntity(date=date,totalCount=1))
        else incrementDailyTotal(date)
        return true
    }

    /** Reverses one accepted tap. A count from an earlier day never lowers today's statistics. */
    @Transaction
    suspend fun decrementCounterAndStat(zikrId: Long, date: String): Boolean {
        val zikr = getZikrById(zikrId) ?: return false
        val countedToday = zikr.lastUpdatedDate == date
        if (zikr.currentCount <= 0 || (zikr.category != "تسبيح" && !countedToday)) return false
        decrementZikrCount(zikrId, date)
        if (countedToday && zikr.dailyProgress > 0) decrementDailyTotal(date)
        return true
    }

    @Query("""
        UPDATE azkar_table
        SET currentCount = currentCount - 1,
            dailyProgress = CASE WHEN lastUpdatedDate = :date THEN MAX(dailyProgress - 1, 0) ELSE dailyProgress END
        WHERE id = :zikrId AND currentCount > 0
    """)
    suspend fun decrementZikrCount(zikrId: Long, date: String)

    @Query("UPDATE daily_stats SET totalCount = totalCount - 1 WHERE id = (SELECT MIN(id) FROM daily_stats WHERE date = :date AND totalCount > 0)")
    suspend fun decrementDailyTotal(date: String)

    @Query("SELECT * FROM azkar_table ORDER BY id ASC")
    fun getAllAzkar(): Flow<List<ZikrEntity>>

    @Query("SELECT * FROM azkar_table WHERE category = :category ORDER BY id ASC")
    fun getAzkarByCategory(category: String): Flow<List<ZikrEntity>>

    @Query("SELECT * FROM azkar_table WHERE isFavorite = 1 ORDER BY id ASC")
    fun getFavoriteAzkar(): Flow<List<ZikrEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZikr(zikr: ZikrEntity)

    @Query("UPDATE azkar_table SET currentCount = :newCount, lastUpdatedDate = :date WHERE id = :zikrId")
    suspend fun updateZikrCount(zikrId: Long, newCount: Int, date: String)

    @Query("""
        UPDATE azkar_table 
        SET currentCount = CASE WHEN category <> 'تسبيح' AND lastUpdatedDate <> :date THEN 1 ELSE currentCount + 1 END, 
            dailyProgress = CASE WHEN lastUpdatedDate = :date THEN dailyProgress + 1 ELSE 1 END,
            lastUpdatedDate = :date
        WHERE id = :zikrId
    """)
    suspend fun incrementZikrCount(zikrId: Long, date: String)

    @Query("UPDATE azkar_table SET currentCount = 0 WHERE id = :zikrId")
    suspend fun resetZikrCount(zikrId: Long)

    @Query("UPDATE azkar_table SET currentCount = 0 WHERE category = :category")
    suspend fun resetCategoryCount(category: String)

    @Query("UPDATE azkar_table SET isFavorite = NOT isFavorite WHERE id = :zikrId")
    suspend fun toggleFavorite(zikrId: Long)

    @Query("DELETE FROM azkar_table")
    suspend fun deleteAllAzkar()

    @Query("DELETE FROM azkar_table WHERE id = :zikrId")
    suspend fun deleteZikrById(zikrId: Long)

    @Query("SELECT * FROM azkar_table WHERE id = :zikrId LIMIT 1")
    suspend fun getZikrById(zikrId: Long): ZikrEntity?

    @Query("SELECT COUNT(*) FROM azkar_table")
    suspend fun countZikr(): Int

    @Query("""
        SELECT COUNT(*) FROM azkar_table
        WHERE title = :title AND category = :category AND text = :text
    """)
    suspend fun countByContentKey(title: String, category: String, text: String): Int

    @Query("UPDATE azkar_table SET text = :newText, source = :source WHERE title = :title AND category = :category AND text = :oldText AND source = ''")
    suspend fun repairCanonicalText(title: String, category: String, oldText: String, newText: String, source: String)

    // Daily Stats
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateDailyStat(stat: DailyStatEntity)

    @Query("SELECT * FROM daily_stats WHERE date = :date LIMIT 1")
    suspend fun getStatByDate(date: String): DailyStatEntity?

    @Query("SELECT * FROM daily_stats ORDER BY date DESC LIMIT 7")
    fun getLast7DaysStats(): Flow<List<DailyStatEntity>>

    @Query("SELECT * FROM daily_stats ORDER BY date ASC")
    fun getAllDailyStats(): Flow<List<DailyStatEntity>>

    @Query("UPDATE daily_stats SET totalCount = totalCount + 1 WHERE id = (SELECT MIN(id) FROM daily_stats WHERE date = :date)")
    suspend fun incrementDailyTotal(date: String)
}
