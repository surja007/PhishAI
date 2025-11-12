package com.phishai.detector.data.model

data class AnalysisResult(
    val riskLevel: RiskLevel,
    val confidence: Float,
    val flaggedKeywords: List<String>,
    val suspiciousLinks: List<String>,
    val explanation: String,
    val intentAnalysis: String? = null
)

data class LinkAnalysis(
    val url: String,
    val isSafe: Boolean,
    val reason: String,
    val redirectChain: List<String> = emptyList()
)
