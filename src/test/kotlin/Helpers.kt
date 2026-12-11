package com.example

import com.example.db.withTransaction
import com.example.repository.UserDaoRepository
import com.example.service.AuthService

suspend fun getJWTToken(mail: String): String {
    System.setProperty("JWT_SECRET", "test-only-secret")
    val users = UserDaoRepository()
    val user = withTransaction { users.userByMail(mail) }
        ?: error("User $mail does not exist in the test database")
    val role = if (user is com.example.model.Admin) "ADMIN" else "USER"
    return AuthService.generateToken(userId = user.id, mail = mail, role = role)
}