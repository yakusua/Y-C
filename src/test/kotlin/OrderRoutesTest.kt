package com.example

import com.example.db.withTransaction
import com.example.model.Order
import com.example.model.OrderItemRequest
import com.example.model.OrderRequest
import com.example.model.ShippingLocationRequest
import com.example.repository.OrderDAORepository
import com.example.repository.ProductDAORepository
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class OrderRoutesTest {

    @Test
    fun getAllOrdersReturnsPersistedOrderItems() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().get("/orders") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val orders = response.body<List<Order>>()
        assertEquals(1, orders.size)
        assertEquals(2, orders.single().orderItems.single().quantity)
        assertEquals(10.0, orders.single().orderItems.single().product.price)
        assertEquals(20.0, orders.single().total)
    }

    @Test
    fun getOrderByIdReturnsPersistedOrder() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val orderId = withTransaction { OrderDAORepository().allOrders().single().id }

        val response = defaultClient().get("/orders/$orderId") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val order = response.body<Order>()
        assertEquals(orderId, order.id)
        assertEquals(2, order.orderItems.single().quantity)
    }

    @Test
    fun getOrderByIdReturnsNotFoundForMissingOrder() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().get("/orders/999999") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun postOrderPersistsItemTotalAndStockChange() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction {
            ProductDAORepository().productByTitle("Available jeans")
        }
        assertNotNull(product)

        val client = defaultClient()
        val response = client.post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                OrderRequest(
                    items = listOf(OrderItemRequest(productId = product.id, quantity = 2)),
                    shippingLocation = testShippingLocation(),
                )
            )
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val ordersResponse = client.get("/orders") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, ordersResponse.status)
        val createdOrder = ordersResponse.body<List<Order>>()
            .single { order -> order.orderItems.any { it.product.id == product.id } }
        assertEquals(51.0, createdOrder.total)
        assertEquals(2, createdOrder.orderItems.single { it.product.id == product.id }.quantity)
        assertEquals("Camilo", createdOrder.shippingLocation?.recipientName)
        assertEquals("Calle 10 # 20-30", createdOrder.shippingLocation?.addressLine)
        assertEquals(4.711, createdOrder.shippingLocation?.latitude)
        assertEquals("google-place-id", createdOrder.shippingLocation?.placeId)

        val persistedProduct = withTransaction {
            ProductDAORepository().productById(product.id)
        }
        assertEquals(6, persistedProduct?.stock)
    }

    @Test
    fun postOrderWithInsufficientStockDoesNotPersistOrChangeStock() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction {
            ProductDAORepository().productByTitle("Available jeans")
        }
        assertNotNull(product)

        val response = defaultClient().post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                OrderRequest(
                    items = listOf(OrderItemRequest(productId = product.id, quantity = 9)),
                    shippingLocation = testShippingLocation(),
                )
            )
        }

        assertEquals(HttpStatusCode.Conflict, response.status)
        val persistedProduct = withTransaction {
            ProductDAORepository().productById(product.id)
        }
        assertEquals(8, persistedProduct?.stock)
        assertEquals(1, withTransaction { OrderDAORepository().allOrders().size })
    }

    @Test
    fun postOrderRejectsUnpairedCoordinates() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)

        val response = defaultClient().post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                OrderRequest(
                    items = listOf(OrderItemRequest(productId = product.id, quantity = 1)),
                    shippingLocation = testShippingLocation().copy(longitude = null),
                )
            )
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
        assertEquals(8, withTransaction { ProductDAORepository().productById(product.id)?.stock })
    }

    @Test
    fun postOrderAllowsOverridingRecipientName() = testApplication {
        startTestApp()
        val token = getJWTToken("camilo@mail.com")
        val product = withTransaction { ProductDAORepository().productByTitle("Available jeans") }
        assertNotNull(product)

        val response = defaultClient().post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(
                OrderRequest(
                    items = listOf(OrderItemRequest(productId = product.id, quantity = 1)),
                    shippingLocation = testShippingLocation().copy(recipientName = "Maria"),
                )
            )
        }
        assertEquals(HttpStatusCode.Created, response.status)
        val orders = defaultClient().get("/orders") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }.body<List<Order>>()
        val order = orders.single { it.orderItems.any { item -> item.product.id == product.id } }
        assertEquals("Maria", order.shippingLocation?.recipientName)
    }

    @Test
    fun deleteOrderRemovesItAndRestoresProductStock() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")
        val order = withTransaction { OrderDAORepository().allOrders().single() }
        val productId = order.orderItems.single().product.id

        val response = defaultClient().delete("/orders/${order.id}") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
        assertTrue(withTransaction { OrderDAORepository().orderById(order.id) == null })
        assertEquals(
            20,
            withTransaction { ProductDAORepository().productById(productId)?.stock }
        )
    }

    @Test
    fun deleteOrderRejectsNonNumericId() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().delete("/orders/abc") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.BadRequest, response.status)
    }

    //importante, test de negocio pendiente: confirmar si se debe rechazar un pedido sin items.
}

private fun testShippingLocation() = ShippingLocationRequest(
    addressLine = "Calle 10 # 20-30",
    neighborhood = "La Candelaria",
    city = "Bogota",
    department = "Cundinamarca",
    latitude = 4.711,
    longitude = -74.0721,
    placeId = "google-place-id",
    locationAccuracyM = 12.5,
)
