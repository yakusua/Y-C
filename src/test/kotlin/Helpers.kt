package com.example

import com.example.model.Admin
import com.example.model.Person
import com.example.repository.FakeUsersRepository
import com.example.service.AuthService

suspend fun getJWTToken(mail: String): String {
    System.setProperty("JWT_SECRET", "test-only-secret")
    val users = FakeUsersRepository()
    val user: Person = when (mail) {
        "admin1@gmail.com" -> Admin(4, "admin1", mail, "123456789", "111", "password123")
        else -> users.userByMail(mail) ?: error("Usuario no existe")
    }
    val role = if (user is Admin) "ADMIN" else "USER"
    return AuthService.generateToken(userId = user.id, mail = mail, role = role)
}