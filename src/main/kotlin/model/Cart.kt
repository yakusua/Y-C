package com.example.model


import kotlinx.serialization.Serializable

@Serializable
class Cart {
    private val products: MutableList<Product> = mutableListOf()


    fun addProduct(product: Product) {
        products.add(product)
    }

    fun removeProduct(product: Product) {
        products.remove(product)
    }

    fun getProducts(): List<Product> = products.toList()

    fun calculateTotal(): Double = products.sumOf { it.price }
}