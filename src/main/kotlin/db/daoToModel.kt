package com.example.db

import com.example.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.dao.with
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.inTopLevelSuspendTransaction
import kotlin.time.toKotlinInstant


suspend fun <T> withTransaction(block: suspend JdbcTransaction.() -> T): T = withContext(Dispatchers.IO) {
    inTopLevelSuspendTransaction { block() }
}


// Users
fun daoToModel(dao: UserDAO) = User(
    dao.id.value,
    dao.name,
    dao.mail,
    dao.phoneNumber,
    dao.password
)

// Admins
fun daoToModel(dao: AdminDAO) = Admin(
    dao.id.value,
    dao.name,
    dao.mail,
    dao.phoneNumber,
    dao.adminId,
    dao.password
)

// Orders
fun daoToModel(dao: OrderDAO) = Order(
    id = dao.id.value,
    orderItems = orderItems(dao),
    total = dao.total.toDouble(),
    createdAt = dao.createdAt.toInstant().toKotlinInstant(),
    shippingLocation = OrderShippingLocationDAO.find {
        OrderShippingLocationsTable.order eq dao.id
    }.firstOrNull()?.let(::daoToModel),
)

fun daoToModel(dao: OrderShippingLocationDAO) = ShippingLocation(
    recipientName = dao.recipientName,
    addressLine = dao.addressLine,
    neighborhood = dao.neighborhood,
    city = dao.city,
    department = dao.department,
    postalCode = dao.postalCode,
    referenceNotes = dao.referenceNotes,
    latitude = dao.latitude,
    longitude = dao.longitude,
    placeId = dao.placeId,
    locationAccuracyM = dao.locationAccuracyM,
)

private fun orderItems(dao: OrderDAO): List<OrderItem> =
    OrderItemDAO.find {
        OrderItemsTable.order eq dao.id
    }
        .with(OrderItemDAO::product)
        .map { item ->
            OrderItem(
                product = daoToModel(item.product),
                quantity = item.quantity,
                subtotal = item.subtotal.toDouble(),
            )
        }


// Carts
fun daoToModel(dao: CartDAO): Cart = Cart(
    id = dao.id.value,
    user = UserResponse(
        id = dao.user.id.value,
        name = dao.user.name,
        mail = dao.user.mail,
    ),
    items = CartItemDAO.find { CartItemsTable.cart eq dao.id }
        .with(CartItemDAO::product)
        .map { item ->
            CartItem(
                product = daoToModel(item.product),
                quantity = item.quantity,
            )
        },
)

// Products
fun daoToModel(dao: ProductDAO) = Product(
    id = dao.id.value,
    title = dao.title,
    description = dao.description,
    stock = dao.stock,
    price = dao.price.toDouble()
)
