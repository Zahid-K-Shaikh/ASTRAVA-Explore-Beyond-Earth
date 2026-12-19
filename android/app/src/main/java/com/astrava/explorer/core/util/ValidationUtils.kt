package com.astrava.explorer.core.util

object ValidationUtils {
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return "Email address is required."
        if (!EMAIL_REGEX.matches(trimmed)) return "Please enter a valid email address."
        return null
    }

    fun validatePassword(password: String, isRegistration: Boolean): String? {
        if (password.isEmpty()) return "Password is required."
        if (isRegistration) {
            if (password.length < 8) return "Password must be at least 8 characters."
            if (!password.any { it.isLetter() } || !password.any { it.isDigit() }) {
                return "Password must include at least one letter and one number."
            }
        }
        return null
    }

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Full name is required."
        if (trimmed.length < 2) return "Name must be at least 2 characters."
        return null
    }
}

object Formatters {
    fun formatAltitudeAzimuth(altDeg: Double, azDeg: Double, compass: String): String {
        val sign = if (altDeg >= 0) "+" else ""
        return "$compass ${"%.0f".format(azDeg)}° • ALT $sign${"%.0f".format(altDeg)}°"
    }
}
