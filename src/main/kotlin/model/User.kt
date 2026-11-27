package com.example.model

import kotlinx.serialization.Serializable


interface Person {
    val id: Int
    val name: String
    val mail: String
    val phoneNumber: String
    val password: String
}

@Serializable
data class User(
    override val id: Int,
    override val name: String,
    override val mail: String,
    override val phoneNumber: String,
    override val password: String
) : Person
fun User.toResponse() = UserResponse(
    id = id,
    name = name,
    mail = mail,
    phoneNumber = phoneNumber
)
@Serializable
data class UserResponse(
     val id: Int,
     val name: String,
     val mail: String,
     val phoneNumber: String,
)

@Serializable
data class Admin(
    override val id: Int,
    override val name: String,
    override val mail: String,
    override val phoneNumber: String,
    val adminId: String,
    override val password: String
) : Person

