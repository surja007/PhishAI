package com.phishai.detector.data.repository

import com.phishai.detector.data.database.MessageDao
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel
import kotlinx.coroutines.flow.Flow

class MessageRepository(private val messageDao: MessageDao) {
    
    fun getAllMessages(): Flow<List<MessageEntity>> = messageDao.getAllMessages()
    
    fun getMessagesByRisk(riskLevel: RiskLevel): Flow<List<MessageEntity>> = 
        messageDao.getMessagesByRisk(riskLevel)
    
    suspend fun getMessageById(id: Long): MessageEntity? = messageDao.getMessageById(id)
    
    suspend fun insertMessage(message: MessageEntity): Long = messageDao.insertMessage(message)
    
    suspend fun updateMessage(message: MessageEntity) = messageDao.updateMessage(message)
    
    suspend fun deleteMessage(message: MessageEntity) = messageDao.deleteMessage(message)
    
    suspend fun deleteAll() = messageDao.deleteAll()
}
