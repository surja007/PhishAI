package com.phishai.detector.utils

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.phishai.detector.MainActivity
import com.phishai.detector.R
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.RiskLevel

class NotificationHelper(private val context: Context) {
    
    private val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    
    fun showThreatNotification(message: MessageEntity) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("message_id", message.id)
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            message.id.toInt(),
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        
        // Delete action
        val deleteIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "DELETE_MESSAGE"
            putExtra("message_id", message.id)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            message.id.toInt() + 10000,
            deleteIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        // Mark Safe action
        val markSafeIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = "MARK_SAFE"
            putExtra("message_id", message.id)
        }
        val markSafePendingIntent = PendingIntent.getBroadcast(
            context,
            message.id.toInt() + 20000,
            markSafeIntent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        val (title, priority) = when (message.riskLevel) {
            RiskLevel.PHISHING -> "🚨 PHISHING DETECTED" to NotificationCompat.PRIORITY_MAX
            RiskLevel.SUSPICIOUS -> "⚠️ Suspicious Message" to NotificationCompat.PRIORITY_HIGH
            else -> return
        }
        
        val notification = NotificationCompat.Builder(context, "phishai_threat_channel")
            .setContentTitle(title)
            .setContentText("From: ${message.sender}")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("${message.content.take(200)}\n\n${message.aiExplanation}"))
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentIntent(pendingIntent)
            .setPriority(priority)
            .setAutoCancel(true)
            .addAction(
                android.R.drawable.ic_menu_delete,
                "Delete",
                deletePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_info_details,
                "Mark Safe",
                markSafePendingIntent
            )
            .addAction(
                android.R.drawable.ic_menu_view,
                "View Details",
                pendingIntent
            )
            .build()
        
        notificationManager.notify(message.id.toInt(), notification)
    }
    
    fun showScanCompleteNotification(scannedCount: Int, threatsFound: Int) {
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        val notification = NotificationCompat.Builder(context, "phishai_scan_channel")
            .setContentTitle("Scan Complete")
            .setContentText("Analyzed $scannedCount messages. Found $threatsFound threats.")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setAutoCancel(true)
            .build()
        
        notificationManager.notify(999, notification)
    }
}
