package com.example.service

import com.example.model.Product
import com.example.repository.ProductsRepository

class ProductService (
    private val productsRepository: ProductsRepository
){
    suspend fun addProduct(product: Product) {
        if (product.price < 0){
            throw Exception("Product has no valid price!")
        }
        if (product.stock < 0){
            throw Exception("Product has invalid stock!")
        }
        productsRepository.addProduct(product)
    }

}