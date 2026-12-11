package com.example.usecase

import com.example.db.withTransaction
import com.example.model.User
import com.example.repository.OrderRepository
import com.example.repository.UserRepository
import com.example.service.OrderService

class DeleteUserUseCase (
    private val orderRepository: OrderRepository,
    private val userRepository: UserRepository,
    private val orderService: OrderService,
) {
    suspend fun deleteUserUseCase(mail: String) : Boolean = withTransaction{
        val user = userRepository.userByMail(mail)
        if (user !is User) {
            return@withTransaction false
        }
        val orders = orderRepository.orderByUser(user)

        orders.forEach { order ->
            orderService.deleteOrder(order.id)
        }

        userRepository.removeUser(user.mail)
    }
}