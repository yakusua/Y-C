package com.example.model


import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class Order(
    val id: Int,
    val orderItems: List<OrderItem>, // antes products : List<Products>
    val total: Double,
    val createdAt: LocalDateTime
)

@Serializable
data class OrderItem(
    val product: Product,
    val quantity: Int
)

@Serializable
data class OrderItemRequest(val productId: Int, val quantity: Int)

@Serializable
data class OrderRequest(val items: List<OrderItemRequest>)