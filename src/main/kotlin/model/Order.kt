package com.example.model

import kotlinx.serialization.Serializable

@Serializable
data class Order(
    val id: Int,
    val products: List<Product>,
    val total: Double
)

@Serializable
data class OrderItemRequest(val productId: Int, val quantity: Int)

@Serializable
data class OrderRequest(val items: List<OrderItemRequest>)