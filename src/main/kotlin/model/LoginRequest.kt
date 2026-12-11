package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(val email: String, val password: String)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val phoneNumber: String,
    val password: String
)

object RequestValidation {
    private val emailRegex = Regex(
        "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@" +
                "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?" +
                "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$"
    )
    private val phoneRegex = Regex("^\\d{7,15}$")

    fun validateLogin(request: LoginRequest) {
        require(
            request.email.lowercase().trim().length <= 254 && emailRegex.matches(
                request.email.lowercase().trim()
            )
        ) {
            "Invalid email format"
        }
        require(request.password.isNotEmpty()) { "Password is required" }
    }

    fun validateRegister(request: RegisterRequest) {
        val name = request.name.trim()
        val email = request.email.lowercase().trim()
        val phone = request.phoneNumber.trim()

        require(name.length in 2..100) { "Name must contain between 2 and 100 characters" }
        require(email.length <= 254 && emailRegex.matches(email)) { "Invalid email format" }
        require(phoneRegex.matches(phone)) { "Phone number must contain 7 to 15 digits" }
        require(request.password.length >= 8) { "Password must contain at least 8 characters" }
        require(request.password.any { it.isUpperCase() }) { "Password must contain an uppercase letter" }
        require(request.password.any { it.isLowerCase() }) { "Password must contain a lowercase letter" }
        require(request.password.any { it.isDigit() }) { "Password must contain a digit" }
    }
}
