package com.example.usecase

import com.example.model.Admin
import com.example.model.LoginRequest
import com.example.model.RequestValidation
import com.example.db.withTransaction
import com.example.repository.UserRepository
import com.example.service.AuthService
import java.util.concurrent.ConcurrentHashMap

sealed interface LoginResult {
    data class Authenticated(val token: String) : LoginResult
    data object InvalidRequest : LoginResult
    data object InvalidCredentials : LoginResult
    data object TooManyAttempts : LoginResult
}

private data class LoginAttempt(val count: Int, val resetAtMillis: Long)

private class LoginAttemptLimiter {
    private companion object {
        const val MAX_ATTEMPTS = 5
        const val WINDOW_MILLIS = 15 * 60 * 1000L
    }

    private val attempts = ConcurrentHashMap<String, LoginAttempt>()

    fun isBlocked(email: String): Boolean {
        val now = System.currentTimeMillis()
        val attempt = attempts[email]
        return attempt != null && attempt.resetAtMillis > now && attempt.count >= MAX_ATTEMPTS
    }

    fun registerFailure(email: String) {
        val now = System.currentTimeMillis()
        attempts.compute(email) { _, current ->
            if (current == null || current.resetAtMillis <= now) {
                LoginAttempt(1, now + WINDOW_MILLIS)
            } else {
                LoginAttempt(current.count + 1, current.resetAtMillis)
            }
        }
    }

    fun reset(email: String) {
        attempts.remove(email)
    }
}

class LoginUseCase(
    private val usersRepository: UserRepository
) {
    private val attemptLimiter = LoginAttemptLimiter()

    suspend fun execute(request: LoginRequest): LoginResult {
        try {
            RequestValidation.validateLogin(request)
        } catch (_: IllegalArgumentException) {
            return LoginResult.InvalidRequest
        }

        val email = request.email.lowercase().trim()
        if (attemptLimiter.isBlocked(email)) {
            return LoginResult.TooManyAttempts
        }

        val user = withTransaction { usersRepository.userByMail(email) }
        if (user == null || !AuthService.verifyPassword(request.password, user.password)) {
            attemptLimiter.registerFailure(email)
            return LoginResult.InvalidCredentials
        }

        attemptLimiter.reset(email)
        val role = if (user is Admin) "ADMIN" else "USER"
        val token = AuthService.generateToken(user.id, user.mail, role)
        return LoginResult.Authenticated(token)
    }
}
