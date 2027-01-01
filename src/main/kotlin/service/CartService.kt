package com.example.service

import com.example.InsufficientStockException
import com.example.ResourceNotFoundException
import com.example.ValidationException
import com.example.db.withTransaction
import com.example.model.Cart
import com.example.model.User
import com.example.repository.CartRepository
import com.example.repository.ProductsRepository

class CartService(
    private val cartRepository: CartRepository,
    private val productsRepository: ProductsRepository,
) {
    suspend fun getCart(user: User): Cart = withTransaction {

        cartRepository.cartByUser(user.id) ?: cartRepository.createCart(user.id)

    }

    suspend fun addProduct(user: User, productId: Int, quantity: Int): Cart = withTransaction {
        validateItem(productId, quantity)
        val product = productsRepository.productById(productId)
            ?: throw ResourceNotFoundException("Product $productId doesn't exist")
        val cart = cartRepository.cartByUser(user.id)
        val updatedQuantity = (cart?.items?.find { it.product.id == productId }?.quantity ?: 0) + quantity
        if (updatedQuantity > product.stock) {
            throw InsufficientStockException("Insufficient stock for product $productId")
        }
        cartRepository.addProduct(
            cartId = (cart ?: cartRepository.createCart(user.id)).id,
            productId = productId,
            quantity = quantity,
        )
    }

    suspend fun setProductQuantity(user: User, productId: Int, quantity: Int): Cart = withTransaction {

        validateItem(productId, quantity)

        val product = productsRepository.productById(productId)
            ?: throw ResourceNotFoundException("Product $productId doesn't exist")

        if (quantity > product.stock) {
            throw InsufficientStockException("Insufficient stock for product $productId")
        }

        val cart = cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")

        if (!cartRepository.setProductQuantity(cart.id, productId, quantity)) {
            throw ResourceNotFoundException("Product $productId isn't in the cart")
        }

        cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")

    }

    suspend fun removeProduct(user: User, productId: Int): Cart = withTransaction {
        if (productId <= 0) throw ValidationException("Product id must be positive")
        val cart = cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")
        if (!cartRepository.removeProduct(cart.id, productId)) {
            throw ResourceNotFoundException("Product $productId isn't in the cart")
        }
        cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")
    }

    suspend fun clearCart(user: User): Cart = withTransaction {
        val cart = cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")
        cartRepository.clearCart(cart.id)
        cartRepository.cartByUser(user.id)
            ?: throw ResourceNotFoundException("Cart doesn't exist")
    }

    private fun validateItem(productId: Int, quantity: Int) {
        if (productId <= 0 ) throw ValidationException("Product id must be positive")
        if (quantity <= 0) throw ValidationException("Quantity must be greater than zero")
    }
}
