package com.example.service

import com.auth0.jwt.JWT
import com.auth0.jwt.algorithms.Algorithm
import com.example.getEnv
import org.mindrot.jbcrypt.BCrypt
import java.util.Date

object AuthService {
    fun hashPassword(password: String): String =
        BCrypt.hashpw(password, BCrypt.gensalt())

    fun verifyPassword(password: String, hashed: String): Boolean =
        BCrypt.checkpw(password, hashed)

    fun generateToken(userId: Int,mail : String, role: String): String {
        return JWT.create()
            .withAudience("tienda_audience")
            .withIssuer("tienda_server")
            .withClaim("userId", userId)
            .withClaim("mail", mail)
            .withClaim("role", role)
            .withExpiresAt(Date(System.currentTimeMillis() + 3_600_000))
            .sign(Algorithm.HMAC256(getEnv("JWT_SECRET")))
    }
}