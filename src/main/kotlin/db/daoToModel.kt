package com.example.db

import com.example.model.Admin
import com.example.model.Cart
import com.example.model.Order
import com.example.model.OrderItem
import com.example.model.Product
import com.example.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.toKotlinLocalDateTime
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SizedIterable
import org.jetbrains.exposed.v1.jdbc.transactions.inTopLevelSuspendTransaction


suspend fun <T> withTransaction(block: suspend JdbcTransaction.() -> T): T = withContext(Dispatchers.IO) {
    inTopLevelSuspendTransaction { block() }
}

// =======================
// Users
// =======================
fun daoToModel(dao: UserDAO) = User(
    dao.id.value,
    dao.name,
    dao.mail,
    dao.phoneNumber,
    dao.password
)

// =======================
// Admins
// =======================
fun daoToModel(dao: AdminDAO) = Admin(
    dao.id.value,
    dao.name,
    dao.mail,
    dao.phoneNumber,
    dao.adminId,
    dao.password
)

// =======================
// Orders
// =======================
fun daoToModel(dao: OrderDAO) = Order(
    id = dao.id.value,
    orderItems = orderItems(dao),
    total = dao.total.toDouble(),
    createdAt = dao.createdAt.toKotlinLocalDateTime()
)

private fun orderItems(dao: OrderDAO): List<OrderItem> =
    OrderItemDAO.find {
        OrderItemsTable.order eq dao.id
    }
        .with(OrderItemDAO::product)
        .map { item ->
            OrderItem(
                product = daoToModel(item.product),
                quantity = item.quantity
            )
        }

// =======================
// Carts
// =======================
fun daoToModel(dao: CartDAO): Cart =
    Cart().also { cart ->
        cartProducts(dao).forEach(cart::addProduct)
    }

private fun cartProducts(dao: CartDAO): List<Product> =
    CartItemDAO.find { CartItemsTable.cart eq dao.id }
        .flatMap { item -> List(item.quantity) { daoToModel(item.product) } }

// =======================
// Products
// =======================
fun daoToModel(dao: ProductDAO) = Product(
    id = dao.id.value,
    title = dao.title,
    description = dao.description,
    stock = dao.stock,
    price = dao.price.toDouble()
)
