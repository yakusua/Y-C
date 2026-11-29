package com.example.repository

import com.example.model.Admin
import com.example.model.Person
import com.example.model.User


class FakeUsersRepository : UserRepository {
    private val users = mutableListOf(
        User(1, "Camilo", "camilo@mail.com", "123456789", "password123"),
        User(2, "Laura", "laura@mail.com", "987654321", "password456"),
        User(3, "Pedro", "pedro@mail.com", "555555555", "password789"),
        Admin(4,"admin1","admin1@gmail.com", "123456789", "111", "password123")
    )

    override suspend fun allUsers(): List<User> {
        return users.filterIsInstance<User>()
    }



    override suspend fun userByMail(mail: String): User? =
        users.find { it.mail.equals(mail, ignoreCase = true) } as User?

    override suspend fun usersByName(name: String): List<Person> =
        users.filter { it.name.equals(name, ignoreCase = true) }

    override suspend fun addUser(user: User) {
        if (userByMail(user.mail) != null) {
            throw IllegalStateException("Ya existe un usuario con el mismo correo!")
        }
        users.add(user)
    }

    override suspend fun removeUser(mail: String): Boolean =
        users.removeIf { it.mail.equals(mail, ignoreCase = true) }

    override suspend fun updateUser(user: User): Boolean {
        val index = users.indexOfFirst { it.mail == user.mail }
        return if (index != -1) {
            users[index] = user
            true
        } else false
    }
}