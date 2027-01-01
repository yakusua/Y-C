package com.example.repository

import com.example.db.*
import com.example.model.Person
import com.example.model.User
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere

class UserDaoRepository : UserRepository {

    override suspend fun allUsers(): List<User> {
        return UserDAO.all().map(::daoToModel)
    }

    override suspend fun userByMail(mail: String): Person? {
        return UserDAO
            .find { UsersTable.mail eq mail }
            .map(::daoToModel)
            .firstOrNull()
            ?: AdminDAO
                .find { AdminsTable.mail eq mail }
                .map(::daoToModel)
                .firstOrNull()
    }

    override suspend fun usersByName(name: String): List<Person> {
        return UserDAO
            .find { UsersTable.name eq name }
            .map(::daoToModel)
    }

    override suspend fun addUser(user: User): Boolean {
        val userMails = UserDAO.find { UsersTable.mail eq user.mail }.empty()
        if (userMails) {
            UserDAO.new {
                this.name = user.name
                this.mail = user.mail
                this.phoneNumber = user.phoneNumber
                this.password = user.password
            }
            return true
        } else {
            return false
        }
    }

    override suspend fun removeUser(mail: String): Boolean {
        val rowsDeleted = UsersTable.deleteWhere {
            UsersTable.mail eq mail
        }
        return rowsDeleted == 1
    }

    override suspend fun updateUser(user: User): Boolean {
        val existingUser = UserDAO.findById(user.id)

        if (existingUser != null) {
            existingUser.name = user.name
            existingUser.mail = user.mail
            existingUser.phoneNumber = user.phoneNumber
            existingUser.password = user.password
            return true
        } else {
            return false
        }
    }
}