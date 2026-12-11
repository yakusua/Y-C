package com.example.service

import com.example.ValidationException
import com.example.model.Product
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository

class ProductService (
    private val productsRepository: ProductsRepository,
    private val orderRepository: OrderRepository,
){
    suspend fun addProduct(product: Product) {
        require(product.price >= 0) { "Product has no valid price" }
        require(product.stock >= 0) { "Product has invalid stock" }
        productsRepository.addProduct(product)
    }

    suspend fun deleteProduct(product: Product) : Boolean {
        orderRepository.allOrders().forEach { order ->
            if (order.orderItems.any { it.product.id == product.id }){
                throw ValidationException("Product ${product.id} is already in use, please use the protocol")
            }
        }
        return productsRepository.removeProduct(product.id)
    }

}