package com.jobguardai.jobguardai.utils

import android.util.Patterns

data class ValidationResult(
    val isValid: Boolean,
    val error: String? = null
)

object ValidationHelper {

    /**
     * Analyzes a phone number and flags invalid lengths, fake/repeated digits,
     * invalid country/local prefixes (e.g. 13-digit "3158524159676"), or bad characters.
     */
    fun validatePhoneNumber(rawPhone: String): ValidationResult {
        val trimmed = rawPhone.trim()
        if (trimmed.isEmpty()) {
            return ValidationResult(false, "Phone number is required.")
        }

        // Reject letters or unexpected characters
        if (!trimmed.matches(Regex("^[+]?[0-9\\s\\-()]+$"))) {
            return ValidationResult(false, "Invalid phone number: only digits and +, -, () allowed.")
        }

        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }

        // Reject all-same digits (e.g. 0000000000, 9999999999) or sequential test digits
        if (digits.toSet().size <= 1 || digits == "1234567890" || digits == "0123456789") {
            return ValidationResult(false, "Invalid phone number: please enter a real mobile number.")
        }

        if (!hasPlus) {
            // Without '+', only 10-digit local numbers (or 12-digit 91+10 / 11-digit 1+10) are valid
            return when (digits.length) {
                10 -> {
                    if (digits.startsWith("0")) {
                        ValidationResult(false, "Invalid phone number: cannot start with 0.")
                    } else {
                        ValidationResult(true)
                    }
                }
                11 -> {
                    if (digits.startsWith("1")) ValidationResult(true)
                    else ValidationResult(false, "Invalid phone number: enter a valid 10-digit number or +country code.")
                }
                12 -> {
                    if (digits.startsWith("91") && digits[2] in '6'..'9') ValidationResult(true)
                    else ValidationResult(false, "Invalid phone number: 12 digits only valid with 91 prefix.")
                }
                else -> ValidationResult(false, "Invalid phone number: must be 10 digits (entered ${digits.length} digits).")
            }
        } else {
            // E.164 with '+'
            if (digits.length < 10 || digits.length > 13) {
                return ValidationResult(false, "Invalid phone number: international numbers must have 10–13 digits.")
            }
            if (digits.startsWith("91") && (digits.length != 12 || digits[2] !in '6'..'9')) {
                return ValidationResult(false, "Invalid phone number: +91 numbers must be 10 digits starting with 6–9.")
            }
            if (digits.startsWith("1") && digits.length != 11) {
                return ValidationResult(false, "Invalid phone number: +1 numbers must have 10 local digits.")
            }
            return ValidationResult(true)
        }
    }

    fun validateEmail(rawEmail: String): ValidationResult {
        val trimmed = rawEmail.trim()
        if (trimmed.isEmpty()) return ValidationResult(false, "Email address is required.")
        return if (Patterns.EMAIL_ADDRESS.matcher(trimmed).matches()) {
            ValidationResult(true)
        } else {
            ValidationResult(false, "Invalid email address.")
        }
    }
}
