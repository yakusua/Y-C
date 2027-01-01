package com.example.repository

import com.example.ResourceNotFoundException
import com.example.db.*
import com.example.model.Cart
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere

class CartDAORepository : CartRepository {

    override suspend fun cartByUser(userId: Int): Cart? =
        CartDAO.find { CartsTable.user eq userId }
            .firstOrNull()
            ?.let(::daoToModel)

    override suspend fun createCart(userId: Int): Cart {
        val user = UserDAO.findById(userId)
            ?: throw ResourceNotFoundException("User $userId doesn't exist")
        return daoToModel(CartDAO.new { this.user = user })
    }

    override suspend fun addProduct(cartId: Int, productId: Int, quantity: Int): Cart {
        val cart = CartDAO.findById(cartId)
            ?: throw ResourceNotFoundException("Cart $cartId doesn't exist")
        val product = ProductDAO.findById(productId)
            ?: throw ResourceNotFoundException("Product $productId doesn't exist")
        val existingItem = CartItemDAO.find {
            (CartItemsTable.cart eq cartId) and (CartItemsTable.product eq productId)
        }.firstOrNull()

        if (existingItem == null) {
            CartItemDAO.new {
                this.cart = cart
                this.product = product
                this.quantity = quantity
            }
        } else {
            existingItem.quantity += quantity
        }

        return daoToModel(cart)
    }

    override suspend fun setProductQuantity(
        cartId: Int,
        productId: Int,
        quantity: Int,
    ): Boolean {
        val item = CartItemDAO.find {
            (CartItemsTable.cart eq cartId) and (CartItemsTable.product eq productId)
        }.firstOrNull() ?: return false
        item.quantity = quantity
        return true
    }

    override suspend fun removeProduct(cartId: Int, productId: Int): Boolean =
        CartItemsTable.deleteWhere {
            (CartItemsTable.cart eq cartId) and (CartItemsTable.product eq productId)
        } > 0

    override suspend fun clearCart(cartId: Int): Boolean {
        if (CartDAO.findById(cartId) == null) return false
        CartItemsTable.deleteWhere { CartItemsTable.cart eq cartId }
        return true
    }
}
