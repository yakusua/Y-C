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
    suspend fun addOrder(orderRequest: OrderRequest, user: User): Order {

        userRepository.userByMail(user.mail)
            ?: throw IllegalArgumentException("User doesn't exist")

        if (orderRequest.items.isEmpty()) {
            throw IllegalArgumentException("Order must contain at least one item")
        }

        val quantitiesByProduct = mutableMapOf<Int, Int>()
        orderRequest.items.forEach { item ->
            require(item.productId > 0) { "Product id must be positive" }
            require(item.quantity > 0) { "Quantity must be greater than zero" }
            quantitiesByProduct[item.productId] =
                (quantitiesByProduct[item.productId] ?: 0) + item.quantity
        }

        val products = mutableListOf<Product>()
        var total = 0.0
        quantitiesByProduct.forEach { (productId, quantity) ->
            val product = productsRepository.productById(productId)
                ?: throw IllegalArgumentException("Product $productId doesn't exist")
            if (product.stock < quantity) {
                throw IllegalStateException(
                    "Insufficient stock for product ${product.id}"
                )
            }
            total += product.price * quantity
            repeat(quantity) { products.add(product) }
            productsRepository.updateProduct(
                product.copy(stock = product.stock - quantity)
            )
        }

        val order = Order(
            id = 0,
            products = products,
            total = total
        )

        orderRepository.addOrder(order, user)

        return order
    }

    suspend fun addOrder(orderItemRequest: OrderItemRequest, user : User) : Order {

        userRepository.userByMail(user.mail)
            ?: throw IllegalArgumentException("User doesn't exist")
        require(orderItemRequest.productId > 0) { "Product id must be positive" }
        require(orderItemRequest.quantity > 0) { "Quantity must be greater than zero" }

        val product =
            productsRepository.productById(orderItemRequest.productId)
                ?: throw IllegalArgumentException(
                    "Product ${orderItemRequest.productId} doesn't exist"
                )


        if (product.stock < orderItemRequest.quantity) {
            throw IllegalStateException(
                "Insufficient stock for product ${product.id}"
            )
        }

        val total = product.price * orderItemRequest.quantity
        val products = MutableList(orderItemRequest.quantity) { product }
        productsRepository.updateProduct(
            product.copy(stock = product.stock - orderItemRequest.quantity)
        )

        val order = Order(
            id = 0,
            products = products,
            total = total
        )

        orderRepository.addOrder(order, user)

        return order
    }

}