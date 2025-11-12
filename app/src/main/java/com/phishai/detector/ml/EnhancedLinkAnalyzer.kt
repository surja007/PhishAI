package com.phishai.detector.ml

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URL
import java.security.cert.X509Certificate
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class EnhancedLinkAnalyzer {
    
    private val client = OkHttpClient.Builder()
        .followRedirects(true)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()
    
    private val knownPhishingDomains = setOf(
        "bit.ly", "tinyurl.com", "goo.gl", "ow.ly", "t.co",
        "secure-login", "verify-account", "account-update",
        "paypal-secure", "amazon-verify", "apple-id-verify"
    )
    
    suspend fun analyzeLink(url: String): LinkAnalysisResult = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = normalizeUrl(url)
            val domain = extractDomain(normalizedUrl)
            
            val threats = mutableListOf<String>()
            var riskScore = 0f
            
            // Check against known phishing domains
            if (isKnownPhishingDomain(domain)) {
                threats.add("Known phishing domain pattern")
                riskScore += 0.5f
            }
            
            // Check for suspicious patterns
            if (hasSuspiciousPatterns(normalizedUrl)) {
                threats.add("Suspicious URL pattern detected")
                riskScore += 0.3f
            }
            
            // Follow redirects
            val redirectChain = followRedirects(normalizedUrl)
            if (redirectChain.size > 3) {
                threats.add("Multiple redirects detected (${redirectChain.size})")
                riskScore += 0.2f
            }
            
            // Check SSL certificate
            if (normalizedUrl.startsWith("https://")) {
                val sslInfo = checkSSLCertificate(normalizedUrl)
                if (!sslInfo.isValid) {
                    threats.add("Invalid or expired SSL certificate")
                    riskScore += 0.4f
                }
                if (sslInfo.isSelfSigned) {
                    threats.add("Self-signed certificate")
                    riskScore += 0.3f
                }
            } else {
                threats.add("No HTTPS encryption")
                riskScore += 0.2f
            }
            
            // Check domain age (simplified - would need external API in production)
            if (isNewDomain(domain)) {
                threats.add("Recently registered domain")
                riskScore += 0.2f
            }
            
            LinkAnalysisResult(
                url = url,
                finalUrl = redirectChain.lastOrNull() ?: url,
                redirectChain = redirectChain,
                isSafe = riskScore < 0.3f,
                riskScore = riskScore.coerceIn(0f, 1f),
                threats = threats,
                domain = domain
            )
        } catch (e: Exception) {
            LinkAnalysisResult(
                url = url,
                finalUrl = url,
                redirectChain = emptyList(),
                isSafe = false,
                riskScore = 0.5f,
                threats = listOf("Unable to analyze link: ${e.message}"),
                domain = extractDomain(url)
            )
        }
    }
    
    private fun normalizeUrl(url: String): String {
        var normalized = url.trim()
        if (!normalized.startsWith("http://") && !normalized.startsWith("https://")) {
            normalized = "https://$normalized"
        }
        return normalized
    }
    
    private fun extractDomain(url: String): String {
        return try {
            val urlObj = URL(url)
            urlObj.host.lowercase()
        } catch (e: Exception) {
            url
        }
    }
    
    private fun isKnownPhishingDomain(domain: String): Boolean {
        return knownPhishingDomains.any { domain.contains(it) }
    }
    
    private fun hasSuspiciousPatterns(url: String): Boolean {
        val suspiciousPatterns = listOf(
            "@", // Username in URL
            Regex("\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}"), // IP address
            Regex("[a-z0-9]{20,}"), // Very long random strings
            "login", "verify", "secure", "account", "update", "confirm"
        )
        
        return suspiciousPatterns.any { pattern ->
            when (pattern) {
                is String -> url.lowercase().contains(pattern)
                is Regex -> pattern.containsMatchIn(url)
                else -> false
            }
        }
    }
    
    private fun followRedirects(url: String): List<String> {
        val chain = mutableListOf<String>()
        var currentUrl = url
        var redirectCount = 0
        
        try {
            while (redirectCount < 10) {
                chain.add(currentUrl)
                
                val request = Request.Builder()
                    .url(currentUrl)
                    .head()
                    .build()
                
                val response = client.newCall(request).execute()
                
                if (response.isRedirect) {
                    val location = response.header("Location")
                    if (location != null) {
                        currentUrl = if (location.startsWith("http")) {
                            location
                        } else {
                            val baseUrl = URL(currentUrl)
                            "${baseUrl.protocol}://${baseUrl.host}$location"
                        }
                        redirectCount++
                    } else {
                        break
                    }
                } else {
                    break
                }
                
                response.close()
            }
        } catch (e: Exception) {
            // Return what we have so far
        }
        
        return chain
    }
    
    private fun checkSSLCertificate(url: String): SSLInfo {
        return try {
            val urlObj = URL(url)
            val connection = urlObj.openConnection() as HttpsURLConnection
            connection.connect()
            
            val certificates = connection.serverCertificates
            if (certificates.isNotEmpty()) {
                val cert = certificates[0] as X509Certificate
                
                val now = System.currentTimeMillis()
                val isValid = now >= cert.notBefore.time && now <= cert.notAfter.time
                val isSelfSigned = cert.issuerDN == cert.subjectDN
                
                connection.disconnect()
                
                SSLInfo(
                    isValid = isValid,
                    isSelfSigned = isSelfSigned,
                    issuer = cert.issuerDN.name,
                    expiryDate = cert.notAfter.time
                )
            } else {
                SSLInfo(isValid = false, isSelfSigned = false, issuer = "Unknown", expiryDate = 0)
            }
        } catch (e: Exception) {
            SSLInfo(isValid = false, isSelfSigned = false, issuer = "Error", expiryDate = 0)
        }
    }
    
    private fun isNewDomain(domain: String): Boolean {
        // Simplified check - in production, use WHOIS API
        // Check for patterns common in new phishing domains
        return domain.matches(Regex(".*\\d{4,}.*")) || // Many numbers
                domain.split(".").any { it.length > 20 } // Very long subdomain
    }
}

data class LinkAnalysisResult(
    val url: String,
    val finalUrl: String,
    val redirectChain: List<String>,
    val isSafe: Boolean,
    val riskScore: Float,
    val threats: List<String>,
    val domain: String
)

data class SSLInfo(
    val isValid: Boolean,
    val isSelfSigned: Boolean,
    val issuer: String,
    val expiryDate: Long
)
