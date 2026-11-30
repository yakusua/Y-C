package com.example.service

import com.example.db.OrderItemsTable.order
import com.example.model.Order
import com.example.model.OrderItemRequest
import com.example.model.OrderRequest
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
    suspend fun addOrder(orderRequest: OrderRequest, user : User) : Order {
        if (userRepository.userByMail(user.mail) == null){
            throw Exception("User doesn't exist")
        }
        val products = orderRequest.items.mapNotNull { item -> productsRepository.productById(item.productId) }

        if (!productsRepository.allProducts().containsAll(products)) {
            throw Exception("Product doesn't exist or products doesn't exist")
        }

        products.forEach { product -> if (product.stock <= 0){
            throw Exception("Product stock must be greater than zero")
            }
        }

        val total = 0.0
        products.forEach { product -> total + (product.price) }

        val order = Order(0, products ,total)

        orderRepository.addOrder(order, user)

        return order
    }

    suspend fun addOrder(orderItemRequest: OrderItemRequest, user : User) : Order {
        if (userRepository.userByMail(user.mail) == null){
            throw Exception("User doesn't exist")
        }
        val product = productsRepository.productById(orderItemRequest.productId)

        if (!productsRepository.allProducts().contains(product)) {
            throw Exception("Product doesn't exist or products doesn't exist")
        }

        if (product == null  ){
            throw Exception("Product doesn't exist")
        }

        if (product.stock >= 0){
            throw Exception("Product stock must be lower than 0")
        }

        val order = Order(0, listOf(product), product.price)
        orderRepository.addOrder(order, user)
        return order
    }

}