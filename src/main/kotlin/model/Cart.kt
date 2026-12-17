package com.example.model


import kotlinx.serialization.Serializable

@Serializable
data class Cart(
    val id: Int,
    val user: UserResponse,
    val items: List<CartItem> = emptyList(),
    ){
    val total: Double
        get() = items.sumOf { it.product.price * it.quantity }
}

@Serializable
data class CartItem(
    val product: Product,
    val quantity: Int,
)

@Serializable
data class CartItemRequest(val productId: Int, val quantity: Int)

@Serializable
data class CartItemQuantityRequest(val quantity: Int)