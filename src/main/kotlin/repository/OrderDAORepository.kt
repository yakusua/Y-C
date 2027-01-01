package com.example.repository

import com.example.ResourceNotFoundException
import com.example.db.*
import com.example.model.Order
import com.example.model.User
import kotlinx.datetime.toJavaLocalDateTime
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import kotlin.time.Clock
import kotlin.time.Instant
import kotlin.time.toJavaInstant
import kotlin.time.toKotlinInstant


class OrderDAORepository : OrderRepository {

    override suspend fun allOrders(): List<Order> {
        return  OrderDAO.all().map(::daoToModel)
    }

    override suspend fun orderById(id: Int): Order? {
        return OrderDAO
                .find { (OrdersTable.id eq id) }
                .map(::daoToModel).firstOrNull()

    }

    override suspend fun orderByUser(user: User): List<Order> {
        return OrderDAO
                .find { OrdersTable.user eq user.id }
                .map(::daoToModel)

    }

    override suspend fun addOrder(order: Order, user: User): Order {
            val userDao = UserDAO.findById(user.id)
                ?: throw ResourceNotFoundException("Usuario con id ${user.id} no existe")
            val shippingLocation = requireNotNull(order.shippingLocation) {
                "Order must include a shipping location"
            }

            val orderDao = OrderDAO.new {
                this.user = userDao
                this.total = order.total.toBigDecimal()
                this.createdAt = OffsetDateTime.now()
            }

            order.orderItems.forEach { item ->
                val productId = item.product.id
                val price = item.product.price.toBigDecimal()
                OrderItemDAO.new {
                    this.order = orderDao
                    this.product = ProductDAO[productId]
                    this.quantity = item.quantity
                    this.subtotal = price * item.quantity.toBigDecimal()
                }
            }

            OrderShippingLocationDAO.new {
                this.order = orderDao
                recipientName = shippingLocation.recipientName
                addressLine = shippingLocation.addressLine
                neighborhood = shippingLocation.neighborhood
                city = shippingLocation.city
                department = shippingLocation.department
                postalCode = shippingLocation.postalCode
                referenceNotes = shippingLocation.referenceNotes
                latitude = shippingLocation.latitude
                longitude = shippingLocation.longitude
                placeId = shippingLocation.placeId
                locationAccuracyM = shippingLocation.locationAccuracyM
            }

            return daoToModel(orderDao)
    }

    override suspend fun removeOrder(id: Int): Boolean {
            val rowsDeleted = OrdersTable.deleteWhere {
                OrdersTable.id eq id
            }
            return rowsDeleted == 1

    }

    override suspend fun updateOrder(order: Order): Boolean {
            val existingOrder = OrderDAO.findById(order.id)
            if (existingOrder != null) {
                existingOrder.total = order.total.toBigDecimal()
                existingOrder.createdAt = OffsetDateTime.ofInstant(order.createdAt.toJavaInstant(), ZoneOffset.UTC)
                return true
            } else {
                return false
            }
    }

}