package com.phishai.detector.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "trusted_senders")
data class TrustedSender(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val identifier: String, // Email or phone number
    val name: String,
    val type: SenderType,
    val addedTimestamp: Long = System.currentTimeMillis()
)

enum class SenderType {
    WHITELIST, BLACKLIST
}
