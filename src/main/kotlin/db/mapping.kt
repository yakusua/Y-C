package com.example.db

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import org.jetbrains.exposed.v1.dao.IntEntity
import org.jetbrains.exposed.v1.dao.IntEntityClass
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone

// Tabla Users
object UsersTable : IntIdTable("users") {
    val name = varchar("name", 100)
    val mail = varchar("mail", 150).uniqueIndex()
    val phoneNumber = varchar("phone_number", 30)
    val password = varchar("password", 255)
}

class UserDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<UserDAO>(UsersTable)

    var name by UsersTable.name
    var mail by UsersTable.mail
    var phoneNumber by UsersTable.phoneNumber
    var password by UsersTable.password
}

// Tabla Admins
object AdminsTable : IntIdTable("admins") {
    val name = varchar("name", 100)
    val mail = varchar("mail", 150).uniqueIndex()
    val phoneNumber = varchar("phone_number", 30)
    val adminId = varchar("admin_id", 50).uniqueIndex()
    val password = varchar("password", 255)
}

class AdminDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<AdminDAO>(AdminsTable)

    var name by AdminsTable.name
    var mail by AdminsTable.mail
    var phoneNumber by AdminsTable.phoneNumber
    var adminId by AdminsTable.adminId
    var password by AdminsTable.password
}

// Tabla Products
object ProductsTable : IntIdTable("products") {
    val title = varchar("title", 100)
    val description = text("description").nullable()
    val stock = integer("stock").default(0)
    val price = decimal("price", 10, 2)
}

class ProductDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<ProductDAO>(ProductsTable)

    var title by ProductsTable.title
    var description by ProductsTable.description
    var stock by ProductsTable.stock
    var price by ProductsTable.price
}

object ProductImagesTable : IntIdTable("product_images") {
    val product = reference("product_id", ProductsTable, onDelete = ReferenceOption.CASCADE)
    val location = varchar("location", 255).uniqueIndex()
    val position = integer("position")

    init {
        uniqueIndex(product, position)
    }
}

class ProductImageDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<ProductImageDAO>(ProductImagesTable)

    var product by ProductDAO referencedOn ProductImagesTable.product
    var location by ProductImagesTable.location
    var position by ProductImagesTable.position
}

// Tabla Orders
object OrdersTable : IntIdTable("orders") {
    val user = reference("user_id", UsersTable, onDelete = ReferenceOption.CASCADE)
    val total = decimal("total", 10, 2)
    val createdAt = timestampWithTimeZone("created_at")

}

class OrderDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<OrderDAO>(OrdersTable)

    var user by UserDAO referencedOn OrdersTable.user
    var total by OrdersTable.total
    var createdAt by OrdersTable.createdAt
}

object OrderShippingLocationsTable : IntIdTable("order_shipping_locations") {
    val order = reference("order_id", OrdersTable, onDelete = ReferenceOption.CASCADE).uniqueIndex()
    val recipientName = varchar("recipient_name", 100)
    val addressLine = varchar("address_line", 255)
    val neighborhood = varchar("neighborhood", 100)
    val city = varchar("city", 100)
    val department = varchar("department", 100)
    val postalCode = varchar("postal_code", 20).nullable()
    val referenceNotes = text("reference_notes").nullable()
    val latitude = double("latitude").nullable()
    val longitude = double("longitude").nullable()
    val placeId = varchar("place_id", 255).nullable()
    val locationAccuracyM = double("location_accuracy_m").nullable()
}

class OrderShippingLocationDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<OrderShippingLocationDAO>(OrderShippingLocationsTable)

    var order by OrderDAO referencedOn OrderShippingLocationsTable.order
    var recipientName by OrderShippingLocationsTable.recipientName
    var addressLine by OrderShippingLocationsTable.addressLine
    var neighborhood by OrderShippingLocationsTable.neighborhood
    var city by OrderShippingLocationsTable.city
    var department by OrderShippingLocationsTable.department
    var postalCode by OrderShippingLocationsTable.postalCode
    var referenceNotes by OrderShippingLocationsTable.referenceNotes
    var latitude by OrderShippingLocationsTable.latitude
    var longitude by OrderShippingLocationsTable.longitude
    var placeId by OrderShippingLocationsTable.placeId
    var locationAccuracyM by OrderShippingLocationsTable.locationAccuracyM
}


// Tabla OrderItems
object OrderItemsTable : IntIdTable("order_items") {
    val order = reference("order_id", OrdersTable, onDelete = ReferenceOption.CASCADE)
    val product = reference("product_id", ProductsTable)
    val quantity = integer("quantity").default(1)
    val subtotal = decimal("subtotal", 10, 2)
}

class OrderItemDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<OrderItemDAO>(OrderItemsTable)

    var order by OrderDAO referencedOn OrderItemsTable.order
    var product by ProductDAO referencedOn OrderItemsTable.product
    var quantity by OrderItemsTable.quantity
    var subtotal by OrderItemsTable.subtotal
}


// Tabla Carts
object CartsTable : IntIdTable("carts") {
    val user = reference("user_id", UsersTable, onDelete = ReferenceOption.CASCADE)

}

class CartDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<CartDAO>(CartsTable)

    var user by UserDAO referencedOn CartsTable.user
}


// Tabla CartItems
object CartItemsTable : IntIdTable("cart_items") {
    val cart = reference("cart_id", CartsTable, onDelete = ReferenceOption.CASCADE)
    val product = reference("product_id", ProductsTable)
    val quantity = integer("quantity").default(1)
}

class CartItemDAO(id: EntityID<Int>) : IntEntity(id) {
    companion object : IntEntityClass<CartItemDAO>(CartItemsTable)

    var cart by CartDAO referencedOn CartItemsTable.cart
    var product by ProductDAO referencedOn CartItemsTable.product
    var quantity by CartItemsTable.quantity
}
