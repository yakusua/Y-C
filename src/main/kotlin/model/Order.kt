package com.example.model


import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class Order(
    val id: Int,
    val orderItems: List<OrderItem>, // antes products : List<Products>
    val total: Double,
    val createdAt: Instant,
)

@Serializable
data class OrderItem(
    val product: Product,
    val quantity: Int,
    val subtotal: Double,
)

@Serializable
data class OrderItemRequest(val productId: Int, val quantity: Int)

@Serializable
data class OrderRequest(val items: List<OrderItemRequest>)