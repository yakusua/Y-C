package com.example.repository

import com.example.db.OrderDAO
import com.example.db.OrdersTable
import com.example.db.UserDAO
import com.example.db.UsersTable
import com.example.db.daoToModel
import com.example.db.withTransaction
import com.example.model.Order
import com.example.model.User
import com.sun.org.apache.xalan.internal.lib.ExsltDatetime.dateTime
import org.jetbrains.exposed.v1.core.eq
import kotlin.time.Clock
import org.jetbrains.exposed.v1.javatime.datetime
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import java.time.LocalDateTime


class OrderDAORepository : OrderRepository {
    override suspend fun allOrders(): List<Order> = withTransaction {
        OrderDAO.all().map(::daoToModel)
    }

    override suspend fun orderById(id: Int): Order? = withTransaction {
        OrderDAO
            .find { (OrdersTable.id eq id) }
            .map(::daoToModel).firstOrNull()
    }

    override suspend fun orderByUser(user: User): List<Order> = withTransaction {
        OrderDAO
            .find { OrdersTable.user eq user.id }
            .map(::daoToModel)
    }

    override suspend fun addOrder(order: Order, user: User) = withTransaction {
        val userDao = UserDAO.findById(user.id)
            ?: throw IllegalArgumentException("Usuario con id ${user.id} no existe")

        val orderDao = OrderDAO.new {
            this.user = userDao
            this.total = order.total.toBigDecimal()
            this.createdAt = LocalDateTime.now()
        }

        daoToModel(orderDao)
    }

    override suspend fun removeOrder(id: Int): Boolean = withTransaction {
        val rowsDeleted = OrdersTable.deleteWhere {
            OrdersTable.id eq id
        }
        rowsDeleted == 1
    }

    override suspend fun updateOrder(order: Order): Boolean = withTransaction {
        val existingOrder = OrderDAO.findById(order.id)
        if (existingOrder != null) {
            existingOrder.total = order.total.toBigDecimal()
            existingOrder.createdAt = LocalDateTime.now()
            true
        } else {
            false
        }
    }

}