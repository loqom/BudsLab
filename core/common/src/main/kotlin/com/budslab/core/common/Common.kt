package com.budslab.core.common

import kotlinx.coroutines.CoroutineDispatcher

/**
 * Provides standard coroutine dispatchers for dependency injection.
 */
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

/**
 * Domain-friendly result wrapper avoiding swallowed exceptions.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val message: String, val cause: Throwable? = null) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}

/**
 * Audio math and formatting helpers.
 */
object AudioFormatters {
    fun formatHz(hz: Float): String = when {
        hz >= 1000f -> {
            val k = hz / 1000f
            if (k == k.toInt().toFloat()) "${k.toInt()} kHz" else String.format("%.1f kHz", k)
        }
        else -> "${hz.toInt()} Hz"
    }

    fun formatDb(db: Float): String = if (db > 0f) String.format("+%.1f dB", db) else String.format("%.1f dB", db)

    fun formatDuration(ms: Long): String {
        val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        return String.format("%d:%02d", minutes, seconds)
    }

    fun dbToLinear(db: Float): Float = Math.pow(10.0, db / 20.0).toFloat()

    fun linearToDb(linear: Float): Float =
        if (linear <= 1e-7f) -140f else (20.0 * Math.log10(linear.toDouble())).toFloat()
}
