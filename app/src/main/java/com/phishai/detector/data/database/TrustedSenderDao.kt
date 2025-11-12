package com.phishai.detector.data.database

import androidx.room.*
import com.phishai.detector.data.model.SenderType
import com.phishai.detector.data.model.TrustedSender
import kotlinx.coroutines.flow.Flow

@Dao
interface TrustedSenderDao {
    @Query("SELECT * FROM trusted_senders ORDER BY addedTimestamp DESC")
    fun getAllTrustedSenders(): Flow<List<TrustedSender>>
    
    @Query("SELECT * FROM trusted_senders WHERE type = :type")
    fun getSendersByType(type: SenderType): Flow<List<TrustedSender>>
    
    @Query("SELECT * FROM trusted_senders WHERE identifier = :identifier LIMIT 1")
    suspend fun getSenderByIdentifier(identifier: String): TrustedSender?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSender(sender: TrustedSender)
    
    @Delete
    suspend fun deleteSender(sender: TrustedSender)
    
    @Query("DELETE FROM trusted_senders WHERE identifier = :identifier")
    suspend fun deleteSenderByIdentifier(identifier: String)
}
