package com.example.service

import com.example.model.User
import com.example.repository.UserRepository


class UserService (
    private val userRepository: UserRepository
){
    suspend fun addUser(user: User) {

        val userFixed = user.copy( mail = user.mail.trim().lowercase() )

        if(userRepository.userByMail(userFixed.mail) != null ){
            throw Exception("User already registered!")
        }

        userRepository.addUser(userFixed)

    }

}