package com.example

import com.example.model.Admin
import com.example.model.Person
import com.example.repository.FakeUsersRepository
import com.example.service.AuthService

suspend fun getJWTToken(mail: String): String {
    val repo = FakeUsersRepository()
    val user : Person = repo.userByMail(mail) ?: error("Usuario no existe")
    val role = if (user is Admin) "ADMIN" else "USER"
    return AuthService.generateToken(userId = user.id,mail = mail, role = role)
}