package com.phishai.detector.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.phishai.detector.data.database.PhishAIDatabase
import com.phishai.detector.data.model.RiskLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        val messageId = intent.getLongExtra("message_id", -1)
        if (messageId == -1L) return
        
        val database = PhishAIDatabase.getDatabase(context)
        
        CoroutineScope(Dispatchers.IO).launch {
            when (intent.action) {
                "DELETE_MESSAGE" -> {
                    val message = database.messageDao().getMessageById(messageId)
                    message?.let {
                        database.messageDao().deleteMessage(it)
                    }
                }
                "MARK_SAFE" -> {
                    val message = database.messageDao().getMessageById(messageId)
                    message?.let {
                        val updated = it.copy(
                            riskLevel = RiskLevel.SAFE,
                            aiExplanation = "Marked as safe by user. ${it.aiExplanation}"
                        )
                        database.messageDao().updateMessage(updated)
                    }
                }
            }
        }
    }
}
