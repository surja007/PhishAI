package com.phishai.detector.data.service

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsService(private val context: Context) {
    
    suspend fun fetchRecentSms(limit: Int = 50): List<SmsData> = withContext(Dispatchers.IO) {
        val smsList = mutableListOf<SmsData>()
        
        try {
            val cursor: Cursor? = context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                arrayOf(
                    Telephony.Sms._ID,
                    Telephony.Sms.ADDRESS,
                    Telephony.Sms.BODY,
                    Telephony.Sms.DATE,
                    Telephony.Sms.TYPE
                ),
                null,
                null,
                "${Telephony.Sms.DATE} DESC LIMIT $limit"
            )
            
            cursor?.use {
                val idIndex = it.getColumnIndex(Telephony.Sms._ID)
                val addressIndex = it.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIndex = it.getColumnIndex(Telephony.Sms.BODY)
                val dateIndex = it.getColumnIndex(Telephony.Sms.DATE)
                val typeIndex = it.getColumnIndex(Telephony.Sms.TYPE)
                
                while (it.moveToNext()) {
                    val id = it.getLong(idIndex)
                    val address = it.getString(addressIndex) ?: "Unknown"
                    val body = it.getString(bodyIndex) ?: ""
                    val date = it.getLong(dateIndex)
                    val type = it.getInt(typeIndex)
                    
                    // Only process received messages
                    if (type == Telephony.Sms.MESSAGE_TYPE_INBOX) {
                        smsList.add(
                            SmsData(
                                id = id,
                                sender = address,
                                body = body,
                                timestamp = date
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            // Permission denied or other error
        }
        
        smsList
    }
}

data class SmsData(
    val id: Long,
    val sender: String,
    val body: String,
    val timestamp: Long
)
