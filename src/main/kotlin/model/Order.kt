package com.example.model


import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.time.Instant

@Serializable
data class Order(
    val id: Int,
    val orderItems: List<OrderItem>,
    val total: Double,
    val createdAt: Instant,
    val shippingLocation: ShippingLocation?,
)

@Serializable
data class ShippingLocation(
    @SerialName("recipient_name")
    val recipientName: String,
    @SerialName("address_line")
    val addressLine: String,
    val neighborhood: String,
    val city: String,
    val department: String,
    @SerialName("postal_code")
    val postalCode: String?,
    @SerialName("reference_notes")
    val referenceNotes: String?,
    val latitude: Double?,
    val longitude: Double?,
    @SerialName("place_id")
    val placeId: String?,
    @SerialName("location_accuracy_m")
    val locationAccuracyM: Double?,
)

@Serializable
data class OrderItem(
    val product: Product,
    val quantity: Int,
    val subtotal: Double,
)

@Serializable
data class OrderItemRequest(val productId: Int, val quantity: Int)

@Serializable
data class ShippingLocationRequest(
    @SerialName("recipient_name")
    val recipientName: String? = null,
    @SerialName("address_line")
    val addressLine: String,
    val neighborhood: String,
    val city: String,
    val department: String,
    @SerialName("postal_code")
    val postalCode: String? = null,
    @SerialName("reference_notes")
    val referenceNotes: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    @SerialName("place_id")
    val placeId: String? = null,
    @SerialName("location_accuracy_m")
    val locationAccuracyM: Double? = null,
)

@Serializable
data class OrderRequest(
    val items: List<OrderItemRequest>,
    val shippingLocation: ShippingLocationRequest,
)