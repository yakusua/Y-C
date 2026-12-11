package com.example.repository

import com.example.ResourceNotFoundException
import com.example.db.OrderDAO
import com.example.db.OrderItemDAO
import com.example.db.OrdersTable
import com.example.db.ProductDAO
import com.example.db.UserDAO
import com.example.db.daoToModel
import com.example.db.withTransaction
import com.example.model.Order
import com.example.model.User
import kotlinx.datetime.toJavaLocalDateTime
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import java.time.LocalDateTime


class OrderDAORepository : OrderRepository {
    override suspend fun allOrders(): List<Order>  {
        return withTransaction { OrderDAO.all().map(::daoToModel) }
    }

    override suspend fun orderById(id: Int): Order? {
        return withTransaction {
            OrderDAO
                .find { (OrdersTable.id eq id) }
                .map(::daoToModel).firstOrNull()
        }
    }

    override suspend fun orderByUser(user: User): List<Order> {
        return withTransaction {
            OrderDAO
                .find { OrdersTable.user eq user.id }
                .map(::daoToModel)
        }
    }

    override suspend fun addOrder(order: Order, user: User): Order  {
        return withTransaction {
            val userDao = UserDAO.findById(user.id)
                ?: throw ResourceNotFoundException("Usuario con id ${user.id} no existe")

            val orderDao = OrderDAO.new {
                this.user = userDao
                this.total = order.total.toBigDecimal()
                this.createdAt = LocalDateTime.now()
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

            daoToModel(orderDao)
        }
    }

    override suspend fun removeOrder(id: Int): Boolean  {
        return withTransaction {
            val rowsDeleted = OrdersTable.deleteWhere {
                OrdersTable.id eq id
            }
            rowsDeleted == 1
        }
    }

    override suspend fun updateOrder(order: Order): Boolean {
        return withTransaction {
            val existingOrder = OrderDAO.findById(order.id)
            if (existingOrder != null) {
                existingOrder.total = order.total.toBigDecimal()
                existingOrder.createdAt = order.createdAt.toJavaLocalDateTime()
                true
            } else {
                false
            }
        }
    }

}