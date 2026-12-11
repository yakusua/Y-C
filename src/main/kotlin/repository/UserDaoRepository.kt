package com.example.repository

import com.example.db.AdminDAO
import com.example.db.AdminsTable
import com.example.db.UserDAO
import com.example.db.UsersTable
import com.example.db.daoToModel
import com.example.db.withTransaction
import com.example.model.Person
import com.example.model.User
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import java.time.LocalDateTime

class UserDaoRepository : UserRepository {
    override suspend fun allUsers(): List<User> {
        return withTransaction { UserDAO.all().map(::daoToModel) }
    }

    override suspend fun userByMail(mail: String): Person?  {
        return withTransaction {
            UserDAO
                .find { UsersTable.mail eq mail }
                .map(::daoToModel)
                .firstOrNull()
                ?: AdminDAO
                    .find { AdminsTable.mail eq mail }
                    .map(::daoToModel)
                    .firstOrNull()
        }
    }

    override suspend fun usersByName(name: String): List<Person> {
        return withTransaction {
            UserDAO
                .find { UsersTable.name eq name }
                .map(::daoToModel)
        }
    }

    override suspend fun addUser( user: User) : Boolean {
        return withTransaction {
            val userMails = UserDAO.find { UsersTable.mail eq user.mail }.empty()
            if (userMails) {
                UserDAO.new {
                    this.name = user.name
                    this.mail = user.mail
                    this.phoneNumber = user.phoneNumber
                    this.password = user.password
                }
                true
            } else {
                false
            }
        }
    }

    override suspend fun removeUser(mail: String) : Boolean {
        return withTransaction {
            val rowsDeleted = UsersTable.deleteWhere {
                UsersTable.mail eq mail
            }
            rowsDeleted == 1
        }
    }

    override suspend fun updateUser(user: User): Boolean {
        return withTransaction {
            val existingUser = UserDAO.findById(user.id)

            if (existingUser != null) {
                existingUser.name = user.name
                existingUser.mail = user.mail
                existingUser.phoneNumber = user.phoneNumber
                existingUser.password = user.password
                true
            } else {
                false
            }
        }
    }
}