package com.phishai.detector.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String,
    val subject: String?,
    val content: String,
    val messageType: MessageType,
    val riskLevel: RiskLevel,
    val confidence: Float,
    val timestamp: Long,
    val analyzed: Boolean = false,
    val flaggedKeywords: String? = null,
    val suspiciousLinks: String? = null,
    val aiExplanation: String? = null
)

enum class MessageType {
    EMAIL, SMS
}

enum class RiskLevel {
    SAFE, SUSPICIOUS, PHISHING
}
