package com.example.repository

import com.example.model.Product


class FakeProductsRepository : ProductsRepository {
    private val products : MutableList<Product> = mutableListOf(
        Product(1, "Camisa Oxford", "Camisa formal blanca", 10,20.0),
        Product(2, "Pantalón Jeans", "Jeans azul clásico", 15,15.5),
        Product(3, "Chaqueta de cuero", "Chaqueta negra elegante", 5,30.0)
    )

    override suspend fun allProducts(): List<Product> = products

    override suspend fun productById(id: Int): Product? = products.find { it.id == id }

    override suspend fun productByTitle(title: String): Product? =
        products.find { it.title.equals(title, ignoreCase = true) }

    override suspend fun addProduct(product: Product) : Product {
        if (productById(product.id) != null) {
            throw IllegalStateException("Ya existe un producto con el mismo ID")
        }
        products.add(product)
        return product
    }

    override suspend fun removeProduct(id: Int): Boolean = products.removeIf { it.id == id }

    override suspend fun updateProduct(product: Product): Boolean {
        val index = products.indexOfFirst { it.id == product.id }
        return if (index != -1) {
            products[index] = product
            true
        } else false
    }
}


