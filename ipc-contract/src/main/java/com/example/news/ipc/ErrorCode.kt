package com.example.news.ipc

/**
 * Stable error codes delivered through [IArticlesCallback.onError].
 *
 * Numeric, not a Kotlin enum, because AIDL transports primitives most
 * cheaply and we want to be able to add codes without bumping the wire
 * version. Callers should treat unknown codes as [UNKNOWN].
 */
object ErrorCode {
    const val UNKNOWN: Int = 0
    const val INVALID_ARGUMENT: Int = 1
    const val DATA_UNAVAILABLE: Int = 2
    const val INTERNAL: Int = 3
    const val PERMISSION_DENIED: Int = 4
}
