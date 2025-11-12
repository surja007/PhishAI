package com.phishai.detector.data.model

data class MessageStatistics(
    val totalMessages: Int,
    val safeCount: Int,
    val suspiciousCount: Int,
    val phishingCount: Int,
    val weeklyTrend: List<WeeklyData>,
    val topThreats: List<ThreatPattern>,
    val riskByType: Map<MessageType, RiskDistribution>
)

data class WeeklyData(
    val weekLabel: String,
    val phishingCount: Int,
    val suspiciousCount: Int,
    val timestamp: Long
)

data class ThreatPattern(
    val keyword: String,
    val count: Int,
    val riskLevel: RiskLevel
)

data class RiskDistribution(
    val safe: Int,
    val suspicious: Int,
    val phishing: Int
)
