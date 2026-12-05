package com.calisthenics.ai.data.remote.api

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

data class UploadTransferProgress(
    val bytesSent: Long,
    val totalBytes: Long
) {
    val fraction: Float
        get() = if (totalBytes > 0L) {
            (bytesSent.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
}

/**
 * Tracks byte-level upload progress keyed by request idempotency key so
 * UI ViewModels can observe live transfer progress without altering use-case signatures.
 */
@Singleton
class UploadProgressTracker @Inject constructor() {
    private val progressByKey = MutableStateFlow<Map<String, UploadTransferProgress>>(emptyMap())

    fun observe(key: String): Flow<UploadTransferProgress?> =
        progressByKey.map { it[key] }.distinctUntilChanged()

    fun update(key: String, bytesSent: Long, totalBytes: Long) {
        progressByKey.update { current ->
            current + (key to UploadTransferProgress(bytesSent = bytesSent, totalBytes = totalBytes))
        }
    }

    fun clear(key: String) {
        progressByKey.update { current ->
            if (current.containsKey(key)) current - key else current
        }
    }
}
