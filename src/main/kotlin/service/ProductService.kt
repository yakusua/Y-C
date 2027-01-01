package com.example.service

import com.example.ValidationException
import com.example.db.withTransaction
import com.example.model.Product
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository

class ProductService(
    private val productsRepository: ProductsRepository,
    private val productImageService: ProductImageService,
    private val orderRepository: OrderRepository,
) {
    suspend fun addProduct(product: Product) {
        if(product.price <= 0) {
            throw ValidationException("Product has no valid price")
        }
        if(product.stock < 0) {
            throw ValidationException("Product has invalid stock" )
        }
        withTransaction { productsRepository.addProduct(product) }
    }

    suspend fun deleteProduct(product: Product): Boolean = withTransaction {
        val imageLocations = productImageService.imageLocationsForProduct(product.id)
        orderRepository.allOrders().forEach { order ->
            if (order.orderItems.any { it.product.id == product.id }) {
                throw ValidationException("Product ${product.id} is already in use, please use the protocol")
            }
        }

        imageLocations.forEach { productImageService.deleteStoredImage(it) }
        productsRepository.removeProduct(product.id)
    }

}