package com.phishai.detector.data.repository

import com.phishai.detector.data.database.TrustedSenderDao
import com.phishai.detector.data.model.SenderType
import com.phishai.detector.data.model.TrustedSender
import kotlinx.coroutines.flow.Flow

class TrustedSenderRepository(private val trustedSenderDao: TrustedSenderDao) {
    
    fun getAllTrustedSenders(): Flow<List<TrustedSender>> = 
        trustedSenderDao.getAllTrustedSenders()
    
    fun getSendersByType(type: SenderType): Flow<List<TrustedSender>> = 
        trustedSenderDao.getSendersByType(type)
    
    suspend fun getSenderByIdentifier(identifier: String): TrustedSender? = 
        trustedSenderDao.getSenderByIdentifier(identifier)
    
    suspend fun addSender(sender: TrustedSender) = 
        trustedSenderDao.insertSender(sender)
    
    suspend fun removeSender(sender: TrustedSender) = 
        trustedSenderDao.deleteSender(sender)
    
    suspend fun removeSenderByIdentifier(identifier: String) = 
        trustedSenderDao.deleteSenderByIdentifier(identifier)
    
    suspend fun isWhitelisted(identifier: String): Boolean {
        val sender = getSenderByIdentifier(identifier)
        return sender?.type == SenderType.WHITELIST
    }
    
    suspend fun isBlacklisted(identifier: String): Boolean {
        val sender = getSenderByIdentifier(identifier)
        return sender?.type == SenderType.BLACKLIST
    }
}
