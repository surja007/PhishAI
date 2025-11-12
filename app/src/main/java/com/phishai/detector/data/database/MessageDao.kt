package com.phishai.detector.data.database

import androidx.room.*
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    fun getAllMessages(): Flow<List<MessageEntity>>
    
    @Query("SELECT * FROM messages WHERE riskLevel = :riskLevel ORDER BY timestamp DESC")
    fun getMessagesByRisk(riskLevel: RiskLevel): Flow<List<MessageEntity>>
    
    @Query("SELECT * FROM messages WHERE id = :id")
    suspend fun getMessageById(id: Long): MessageEntity?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long
    
    @Update
    suspend fun updateMessage(message: MessageEntity)
    
    @Delete
    suspend fun deleteMessage(message: MessageEntity)
    
    @Query("DELETE FROM messages")
    suspend fun deleteAll()
}
