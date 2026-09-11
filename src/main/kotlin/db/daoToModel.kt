package com.example.db

import com.example.model.Admin
import com.example.model.Cart
import com.example.model.Garment
import com.example.model.Order
import com.example.model.Product
import com.example.model.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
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
// Garments
// =======================
fun daoToModel(dao: GarmentDAO) = Garment(
    dao.product.id.value,
    dao.product.title,
    dao.product.description,
    dao.product.stock,
    dao.product.price.toDouble(),
    dao.materialTextile
)

// =======================
// Orders
// =======================
fun daoToModel(dao: OrderDAO) = Order(
    dao.id.value,
    orderProducts(dao),
    dao.total.toDouble()
)

private fun orderProducts(dao: OrderDAO): List<Product> =
    OrderItemDAO.find { OrderItemsTable.order eq dao.id }
        .flatMap { item -> List(item.quantity) { daoToModel(item.product) } }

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
fun daoToModel(dao: ProductDAO): Product =
    when (dao.type.lowercase()) {
        "garment" -> GarmentDAO.find { GarmentsTable.product eq dao.id }
            .singleOrNull()
            ?.let(::daoToModel)
            ?: error("No se encontró la prenda para el producto ${dao.id.value}")

        else -> error("Tipo de producto no soportado: ${dao.type}")
    }
