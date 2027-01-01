package com.example.service

import com.example.InsufficientStockException
import com.example.ResourceNotFoundException
import com.example.db.withTransaction
import com.example.model.*
import com.example.repository.OrderRepository
import com.example.repository.ProductsRepository
import com.example.repository.UserRepository
import kotlinx.datetime.toKotlinLocalDateTime
import java.time.LocalDateTime
import kotlin.time.Clock


class OrderService(
    private val orderRepository: OrderRepository,
    private val productsRepository: ProductsRepository,
    private val userRepository: UserRepository
) {
    suspend fun addOrder(
        orderRequest: OrderRequest,
        user: User
    ): Order = withTransaction {

        val shippingLocation = orderRequest.shippingLocation.toShippingLocation(user.name)
        val orderItems = mutableListOf<OrderItem>()
        var total = 0.0
        val quantitiesByProduct = mutableMapOf<Int, Int>()
        orderRequest.items.forEach { item ->
            require(item.productId > 0) { "Product id must be positive" }
            require(item.quantity > 0) { "Quantity must be greater than zero" }
            quantitiesByProduct[item.productId] =
                (quantitiesByProduct[item.productId] ?: 0) + item.quantity
        }

        quantitiesByProduct.forEach { (productId, quantity) ->

            val product = productsRepository.productById(productId)
                ?: throw ResourceNotFoundException(
                    "Product $productId doesn't exist"
                )

            val stockUpdated =
                productsRepository.decrementStock(
                    productId,
                    quantity
                )

            if (!stockUpdated) {
                throw InsufficientStockException(
                    "Insufficient stock for product $productId"
                )
            }

            total += product.price * quantity
            orderItems.add(OrderItem(product = product, quantity = quantity, subtotal =  product.price * quantity))
        }

        val order = Order(
            id = 0,
            orderItems = orderItems,
            total = total,
            createdAt = Clock.System.now(),
            shippingLocation = shippingLocation,
        )

        orderRepository.addOrder(order, user)
    }

    suspend fun addOrder(
        orderItemRequest: OrderItemRequest,
        shippingLocationRequest: ShippingLocationRequest,
        user: User
    ): Order = withTransaction {

        val shippingLocation = shippingLocationRequest.toShippingLocation(user.name)
        var total = 0.0

        userRepository.userByMail(user.mail)
            ?: throw ResourceNotFoundException("User doesn't exist")
        require(orderItemRequest.productId > 0) { "Product id must be positive" }
        require(orderItemRequest.quantity > 0) { "Quantity must be greater than zero" }

        val product =
            productsRepository.productById(orderItemRequest.productId)
                ?: throw ResourceNotFoundException(
                    "Product ${orderItemRequest.productId} doesn't exist"
                )

        val productId = orderItemRequest.productId
        val quantity = orderItemRequest.quantity

        val stockUpdated =
            productsRepository.decrementStock(
                productId,
                quantity
            )

        if (!stockUpdated) {
            throw InsufficientStockException(
                "Insufficient stock for product $productId"
            )
        }

        total += product.price * quantity

        val order = Order(
            id = 0,
            orderItems = listOf(OrderItem(product = product, quantity = quantity, subtotal = product.price * quantity)),
            total = total,
            createdAt = Clock.System.now(),
            shippingLocation = shippingLocation,
        )

        orderRepository.addOrder(order, user)
    }

    suspend fun deleteOrder(orderId: Int): Boolean  {
        require(orderId > 0) { "Invalid order id" }

        val order = orderRepository.orderById(orderId) ?: return false
        if (!orderRepository.removeOrder(orderId)) {
            return false
        }

        order.orderItems
            .groupBy { it.product.id }
            .forEach { (productId, items) ->
                val quantity = items.sumOf { it.quantity }
                if (!productsRepository.incrementStock(productId, quantity)) {
                    throw ResourceNotFoundException(
                        "Product $productId doesn't exist"
                    )
                }
            }

        return true
    }

}

private fun ShippingLocationRequest.toShippingLocation(defaultRecipientName: String): ShippingLocation {
    val resolvedRecipientName = recipientName?.trim()?.takeIf(String::isNotEmpty) ?: defaultRecipientName
    require(resolvedRecipientName.length <= 100) { "Recipient name is too long" }
    require(addressLine.isNotBlank() && addressLine.length <= 255) { "Invalid address line" }
    require(neighborhood.isNotBlank() && neighborhood.length <= 100) { "Invalid neighborhood" }
    require(city.isNotBlank() && city.length <= 100) { "Invalid city" }
    require(department.isNotBlank() && department.length <= 100) { "Invalid department" }
    require(postalCode == null || postalCode.length <= 20) { "Postal code is too long" }
    require(placeId == null || placeId.length <= 255) { "Place id is too long" }
    require((latitude == null) == (longitude == null)) {
        "Latitude and longitude must be provided together"
    }
    require(latitude == null || latitude in -90.0..90.0) { "Latitude is out of range" }
    require(longitude == null || longitude in -180.0..180.0) { "Longitude is out of range" }
    require(locationAccuracyM == null || locationAccuracyM >= 0.0) {
        "Location accuracy must not be negative"
    }

    return ShippingLocation(
        recipientName = resolvedRecipientName,
        addressLine = addressLine.trim(),
        neighborhood = neighborhood.trim(),
        city = city.trim(),
        department = department.trim(),
        postalCode = postalCode?.trim()?.takeIf(String::isNotEmpty),
        referenceNotes = referenceNotes?.trim()?.takeIf(String::isNotEmpty),
        latitude = latitude,
        longitude = longitude,
        placeId = placeId?.trim()?.takeIf(String::isNotEmpty),
        locationAccuracyM = locationAccuracyM,
    )
}