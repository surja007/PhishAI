package com.phishai.detector.data.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.phishai.detector.MainActivity
import com.phishai.detector.R
import com.phishai.detector.data.database.PhishAIDatabase
import com.phishai.detector.data.model.MessageEntity
import com.phishai.detector.data.model.MessageType
import com.phishai.detector.data.model.RiskLevel
import com.phishai.detector.data.repository.MessageRepository
import com.phishai.detector.ml.PhishingDetector
import kotlinx.coroutines.*

class BackgroundScanService : Service() {
    
    private val serviceScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private lateinit var repository: MessageRepository
    private lateinit var detector: PhishingDetector
    
    companion object {
        const val CHANNEL_ID = "phishai_scan_channel"
        const val NOTIFICATION_ID = 1001
        const val THREAT_CHANNEL_ID = "phishai_threat_channel"
        
        fun start(context: Context) {
            val intent = Intent(context, BackgroundScanService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }
        
        fun stop(context: Context) {
            val intent = Intent(context, BackgroundScanService::class.java)
            context.stopService(intent)
        }
    }
    
    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        
        val database = PhishAIDatabase.getDatabase(applicationContext)
        repository = MessageRepository(database.messageDao())
        detector = PhishingDetector(applicationContext)
        
        startForeground(NOTIFICATION_ID, createForegroundNotification())
    }
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }
    
    override fun onBind(intent: Intent?): IBinder? = null
    
    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val scanChannel = NotificationChannel(
                CHANNEL_ID,
                "Background Scanning",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "PhishAI background scanning service"
            }
            
            val threatChannel = NotificationChannel(
                THREAT_CHANNEL_ID,
                "Threat Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Phishing threat notifications"
                enableVibration(true)
            }
            
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(scanChannel)
            notificationManager.createNotificationChannel(threatChannel)
        }
    }
    
    private fun createForegroundNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE
        )
        
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("PhishAI Protection Active")
            .setContentText("Monitoring messages for threats")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }
    
    fun showThreatNotification(message: MessageEntity) {
        val notificationHelper = com.phishai.detector.utils.NotificationHelper(this)
        notificationHelper.showThreatNotification(message)
    }
    
    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
