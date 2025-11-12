package com.phishai.detector.data.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.phishai.detector.data.database.PhishAIDatabase
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.MessageType
import com.phishai.detector.data.model.RiskLevel
import com.phishai.detector.ml.PhishingDetector
import com.phishai.detector.voice.VoiceAssistant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
            
            messages.forEach { smsMessage ->
                val sender = smsMessage.displayOriginatingAddress
                val content = smsMessage.messageBody
                
                CoroutineScope(Dispatchers.IO).launch {
                    analyzeSms(context, sender, content)
                }
            }
        }
    }
    
    private suspend fun analyzeSms(context: Context, sender: String, content: String) {
        try {
            val detector = PhishingDetector(context)
            val database = PhishAIDatabase.getDatabase(context)
            val trustedSenderRepo = com.phishai.detector.data.repository.TrustedSenderRepository(
                database.trustedSenderDao()
            )
            
            // Check whitelist/blacklist
            val isWhitelisted = trustedSenderRepo.isWhitelisted(sender)
            val isBlacklisted = trustedSenderRepo.isBlacklisted(sender)
            
            var result = detector.analyzeMessage(sender, null, content)
            
            // Override based on whitelist/blacklist
            result = when {
                isWhitelisted -> result.copy(
                    riskLevel = RiskLevel.SAFE,
                    explanation = "✅ Trusted sender (whitelisted). ${result.explanation}"
                )
                isBlacklisted -> result.copy(
                    riskLevel = RiskLevel.PHISHING,
                    confidence = 1.0f,
                    explanation = "❌ Known malicious sender (blacklisted). ${result.explanation}"
                )
                else -> result
            }
            
            // Store in database
            val message = MessageEntity(
                sender = sender,
                subject = null,
                content = content,
                messageType = MessageType.SMS,
                riskLevel = result.riskLevel,
                confidence = result.confidence,
                timestamp = System.currentTimeMillis(),
                analyzed = true,
                flaggedKeywords = result.flaggedKeywords.joinToString(","),
                suspiciousLinks = result.suspiciousLinks.joinToString(","),
                aiExplanation = result.explanation
            )
            val messageId = database.messageDao().insertMessage(message)
            
            // Show notification if suspicious or phishing
            if (result.riskLevel != RiskLevel.SAFE) {
                val notificationHelper = com.phishai.detector.utils.NotificationHelper(context)
                notificationHelper.showThreatNotification(message.copy(id = messageId))
                
                val voiceAssistant = VoiceAssistant(context)
                voiceAssistant.speakAlert(result.riskLevel.name, content)
            }
            
            Log.d("SmsReceiver", "SMS analyzed: ${result.riskLevel}")
        } catch (e: Exception) {
            Log.e("SmsReceiver", "Error analyzing SMS", e)
        }
    }
}
