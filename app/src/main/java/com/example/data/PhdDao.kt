package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PhdDao {
    @Query("SELECT * FROM phd_positions ORDER BY scrapedAt DESC")
    fun getAllPositions(): Flow<List<PhdPosition>>

    @Query("SELECT * FROM phd_positions WHERE isSaved = 1 OR applicationStatus != 'None' ORDER BY scrapedAt DESC")
    fun getSavedAndTrackedPositions(): Flow<List<PhdPosition>>

    @Query("SELECT * FROM phd_positions WHERE id = :id")
    suspend fun getPositionById(id: Int): PhdPosition?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPositions(positions: List<PhdPosition>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosition(position: PhdPosition)

    @Update
    suspend fun updatePosition(position: PhdPosition)

    @Query("UPDATE phd_positions SET isSaved = :isSaved WHERE id = :id")
    suspend fun setSaved(id: Int, isSaved: Boolean)

    @Query("UPDATE phd_positions SET applicationStatus = :status WHERE id = :id")
    suspend fun updateApplicationStatus(id: Int, status: String)

    @Query("DELETE FROM phd_positions WHERE isSaved = 0 AND applicationStatus = 'None'")
    suspend fun clearScrapedPositions()

    @Query("DELETE FROM phd_positions")
    suspend fun deleteAll()
}
