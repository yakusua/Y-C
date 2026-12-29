package com.example.repository

import com.example.model.Cart
import com.example.model.Order
import com.example.model.Person
import com.example.model.Product
import com.example.model.User

interface CartRepository {
    suspend fun cartByUser(userId: Int): Cart?
    suspend fun createCart(userId: Int): Cart
    suspend fun addProduct(cartId: Int, productId: Int, quantity: Int): Cart
    suspend fun setProductQuantity(cartId: Int, productId: Int, quantity: Int): Boolean
    suspend fun removeProduct(cartId: Int, productId: Int): Boolean
    suspend fun clearCart(cartId: Int): Boolean
}

interface ProductsRepository {
    suspend fun allProducts(): List<Product>
    suspend fun productById(id: Int): Product?
    suspend fun productByTitle(title: String): Product?
    suspend fun addProduct(product: Product): Product?
    suspend fun removeProduct(id: Int): Boolean
    suspend fun updateProduct(product: Product): Boolean
    suspend fun decrementStock(id: Int, quantity: Int): Boolean
    suspend fun incrementStock(id: Int, quantity: Int): Boolean
}

interface ProductImageRepository {
    suspend fun imagesForProduct(productId: Int): List<ProductImage>
    suspend fun appendAll(productId: Int, locations: List<String>)
    suspend fun reorder(productId: Int, orderedPositions: List<Int>)
}

data class ProductImage(val position: Int, val location: String)

interface UserRepository {
    suspend fun allUsers(): List<User>
    suspend fun userByMail(mail: String): Person?
    suspend fun usersByName(name: String): List<Person>?
    suspend fun addUser(user: User): Boolean
    suspend fun removeUser(mail: String): Boolean
    suspend fun updateUser(user: User): Boolean
}

interface OrderRepository {
    suspend fun allOrders(): List<Order>
    suspend fun orderById(id: Int): Order?
    suspend fun orderByUser(user: User): List<Order>
    suspend fun addOrder(order: Order, user: User): Order
    suspend fun removeOrder(id: Int): Boolean
    suspend fun updateOrder(order: Order): Boolean
}
