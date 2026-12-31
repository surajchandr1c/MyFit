package com.myfitroutine.core.common

object ValidationUtils {
    private val emailRegex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun isValidPassword(password: String): Boolean = password.length >= 6

    fun validateAuthInput(email: String, password: String): String? {
        if (!isValidEmail(email)) return "Enter a valid email address."
        if (!isValidPassword(password)) return "Password must be at least 6 characters."
        return null
    }

    fun parseRepsDisplay(reps: String): Int {
        val cleaned = reps.trim()
        val firstNum = Regex("\\d+").find(cleaned)?.value?.toIntOrNull()
        return firstNum ?: 10
    }
}

object AppConstants {
    const val GUEST_USER_ID = "guest_local_user"
    const val DEFAULT_REST_SECONDS = 75
    const val MIN_REST_SECONDS = 10
    const val MAX_REST_SECONDS = 600
    const val APP_VERSION = "1.0.0"
}
