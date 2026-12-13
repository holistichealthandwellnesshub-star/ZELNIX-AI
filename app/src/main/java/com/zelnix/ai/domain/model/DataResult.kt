package com.zelnix.ai.domain.model

/** Result of a local storage operation. [Failed.message] is safe to show on screen. */
sealed class DataResult<out T> {
    data class Ok<T>(val value: T) : DataResult<T>()
    data class Failed(val message: String) : DataResult<Nothing>()
}
