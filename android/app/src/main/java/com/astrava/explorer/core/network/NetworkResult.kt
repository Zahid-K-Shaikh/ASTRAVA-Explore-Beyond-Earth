package com.astrava.explorer.core.network

sealed class NetworkResult<out T> {
    data class Success<T>(val data: T, val isFromCache: Boolean = false) : NetworkResult<T>()
    data class Error(val message: String, val code: Int? = null) : NetworkResult<Nothing>()
}

fun Throwable.toUserFriendlyMessage(): String = when (this) {
    is java.net.UnknownHostException, is java.net.ConnectException ->
        "Unable to reach ASTRAVA server. Showing offline catalog and local sky calculations."
    is java.net.SocketTimeoutException ->
        "The request timed out. Please try again."
    is retrofit2.HttpException -> when (code()) {
        401 -> "Your session expired or credentials are incorrect. Please sign in again."
        403 -> "You do not have permission to perform this action."
        404 -> "The requested astronomical object was not found."
        409 -> "An account with this email already exists."
        422 -> "Please check your input fields and try again."
        429 -> "Too many requests. Please wait a moment."
        else -> "Server error (${code()}). Please try again later."
    }
    else -> "Something went wrong. Please check your connection and try again."
}
