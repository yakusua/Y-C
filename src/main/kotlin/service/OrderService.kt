package com.example.service

import com.example.model.Order
import com.example.model.Product
import com.example.model.User
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserRepository

class OrderService (
    private val orderRepository: OrderRepository,
    private val productsRepository: ProductsRepository,
    private val userRepository: UserRepository
){
    suspend fun addOrder(products: List<Product>, user : User) : Order {
        if (userRepository.userByMail(user.mail) == null){
            throw Exception("User doesn't exist")
        }
        if (!productsRepository.allProducts().containsAll(products)) {
            throw Exception("Product doesn't exist or products doesn't exist")
        }
        val total = 0.0
        products.forEach { product -> total + product.price}
        val order = Order(0,products,total)
        orderRepository.addOrder(order, user)
        return order
    }
}