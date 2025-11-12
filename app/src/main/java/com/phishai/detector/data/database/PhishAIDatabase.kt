package com.phishai.detector.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.phishai.detector.data.model.MessageEntity

@Database(
    entities = [MessageEntity::class, com.phishai.detector.data.model.TrustedSender::class],
    version = 2,
    exportSchema = false
)
abstract class PhishAIDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun trustedSenderDao(): TrustedSenderDao
    
    companion object {
        @Volatile
        private var INSTANCE: PhishAIDatabase? = null
        
        fun getDatabase(context: Context): PhishAIDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PhishAIDatabase::class.java,
                    "phishai_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
