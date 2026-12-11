package com.example.service

import com.example.InsufficientStockException
import com.example.ResourceNotFoundException
import com.example.db.withTransaction
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.OrderItemRequest
import com.example.model.OrderRequest
import com.example.model.User
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserRepository
import kotlinx.datetime.toKotlinLocalDateTime
import java.time.LocalDateTime


class OrderService (
    private val orderRepository: OrderRepository,
    private val productsRepository: ProductsRepository,
    private val userRepository: UserRepository
){
     suspend fun addOrder(
         orderRequest: OrderRequest,
         user: User
     ): Order = withTransaction {

         val orderItems = mutableListOf<OrderItem>()
         var total = 0.0
          val quantitiesByProduct = mutableMapOf<Int, Int>()
                 orderRequest.items.forEach { item ->
                     require(item.productId > 0) { "Product id must be positive" }
                     require(item.quantity > 0) { "Quantity must be greater than zero" }
                     quantitiesByProduct[item.productId] =
                         (quantitiesByProduct[item.productId] ?: 0) + item.quantity
                 }

         quantitiesByProduct.forEach { (productId, quantity) ->

             val product = productsRepository.productById(productId)
                 ?: throw ResourceNotFoundException(
                     "Product $productId doesn't exist"
                 )

             val stockUpdated =
                 productsRepository.decrementStock(
                     productId,
                     quantity
                 )

             if (!stockUpdated) {
                 throw InsufficientStockException(
                     "Insufficient stock for product $productId"
                 )
             }

             total += product.price * quantity
             orderItems.add(OrderItem(product = product, quantity = quantity))
         }

         val order = Order(
             id = 0,
             orderItems = orderItems,
             total = total,
             createdAt = LocalDateTime.now().toKotlinLocalDateTime(),
         )

         orderRepository.addOrder(order, user)

         order
     }

    suspend fun addOrder(orderItemRequest: OrderItemRequest, user : User) : Order = withTransaction {

        var total = 0.0

        userRepository.userByMail(user.mail)
            ?: throw ResourceNotFoundException("User doesn't exist")
        require(orderItemRequest.productId > 0) { "Product id must be positive" }
        require(orderItemRequest.quantity > 0) { "Quantity must be greater than zero" }

        val product =
            productsRepository.productById(orderItemRequest.productId)
                ?: throw ResourceNotFoundException(
                    "Product ${orderItemRequest.productId} doesn't exist"
                )

        val productId = orderItemRequest.productId
        val quantity = orderItemRequest.quantity

        val stockUpdated =
            productsRepository.decrementStock(
                productId,
                quantity
            )

        if (!stockUpdated) {
            throw InsufficientStockException(
                "Insufficient stock for product $productId"
            )
        }

        total += product.price * quantity

        val order = Order(
            id = 0,
            orderItems = listOf(OrderItem(product = product, quantity = quantity)),
            total = total,
            createdAt = LocalDateTime.now().toKotlinLocalDateTime(),
        )

        orderRepository.addOrder(order, user)

        order
    }
    suspend fun deleteOrder(orderId: Int): Boolean = withTransaction {
        require(orderId > 0) { "Invalid order id" }

        val order = orderRepository.orderById(orderId) ?: return@withTransaction false
        if (!orderRepository.removeOrder(orderId)) {
            return@withTransaction false
        }

        order.orderItems
            .groupBy { it.product.id }
            .forEach { (productId, items) ->
                val quantity = items.sumOf { it.quantity }
                if (!productsRepository.incrementStock(productId, quantity)) {
                    throw ResourceNotFoundException(
                        "Product $productId doesn't exist"
                    )
                }
            }

        true
    }

}