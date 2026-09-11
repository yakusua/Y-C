package com.example.repository

import com.example.model.Garment
import com.example.model.Order
import com.example.model.User

class FakeOrdersRepository : OrderRepository {
    private val orders = mutableListOf(
        Order(1, listOf(Garment(1, "Camisa Oxford", "Camisa formal blanca", 10,20.0,"algodon")),100.0),
        Order(2, listOf(Garment(2, "Pantalón Jeans", "Jeans azul clásico", 15,15.5,"ceda")),100.0)
    )

    override suspend fun allOrders(): List<Order> = orders

    override suspend fun orderById(id: Int): Order? = orders.find { it.id == id }

    override suspend fun orderByUser(user: User): List<Order> =
        orders.filter { p -> orders.contains(p) }

    override suspend fun addOrder(order: Order, user: User) : Order{
        if (orderById(order.id) != null) {
            throw IllegalStateException("Ya existe un pedido con el mismo ID")
        }
        orders.add(order)
        return order
    }

    override suspend fun removeOrder(id: Int): Boolean = orders.removeIf { it.id == id }

    override suspend fun updateOrder(order: Order): Boolean {
        val index = orders.indexOfFirst { it.id == order.id }
        return if (index != -1) {
            orders[index] = order
            true
        } else false
    }
}
