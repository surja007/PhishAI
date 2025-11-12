package com.phishai.detector.ml

import android.content.Context
import org.tensorflow.lite.Interpreter
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * TensorFlow Lite classifier for phishing detection
 * Note: Requires a trained model file (phishing_model.tflite) in assets folder
 */
class TFLiteClassifier(context: Context) {
    
    private var interpreter: Interpreter? = null
    private val maxSequenceLength = 128
    
    init {
        try {
            val modelFile = loadModelFile(context, "phishing_model.tflite")
            interpreter = Interpreter(modelFile)
        } catch (e: Exception) {
            // Model file not found - will fall back to rule-based detection
            interpreter = null
        }
    }
    
    fun classify(text: String): FloatArray? {
        if (interpreter == null) return null
        
        try {
            val inputBuffer = preprocessText(text)
            val outputBuffer = Array(1) { FloatArray(3) } // [safe, suspicious, phishing]
            
            interpreter?.run(inputBuffer, outputBuffer)
            return outputBuffer[0]
        } catch (e: Exception) {
            return null
        }
    }
    
    private fun preprocessText(text: String): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(4 * maxSequenceLength)
        buffer.order(ByteOrder.nativeOrder())
        
        // Simple tokenization (in production, use proper tokenizer)
        val tokens = text.lowercase().split(" ").take(maxSequenceLength)
        tokens.forEach { token ->
            buffer.putFloat(token.hashCode().toFloat())
        }
        
        // Pad remaining
        repeat(maxSequenceLength - tokens.size) {
            buffer.putFloat(0f)
        }
        
        buffer.rewind()
        return buffer
    }
    
    private fun loadModelFile(context: Context, modelName: String): MappedByteBuffer {
        val fileDescriptor = context.assets.openFd(modelName)
        val inputStream = FileInputStream(fileDescriptor.fileDescriptor)
        val fileChannel = inputStream.channel
        val startOffset = fileDescriptor.startOffset
        val declaredLength = fileDescriptor.declaredLength
        return fileChannel.map(FileChannel.MapMode.READ_ONLY, startOffset, declaredLength)
    }
    
    fun close() {
        interpreter?.close()
    }
}
