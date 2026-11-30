package com.example

import com.example.model.Order
import com.example.model.OrderItemRequest
import com.example.model.OrderRequest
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
import kotlin.test.assertTrue

class OrderRoutesTest {

    @Test
    fun testGetAllOrders() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().get("/orders") {
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("admin1@gmail.com")}")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.body<List<Order>>().isNotEmpty())
    }

    @Test
    fun testGetOrderByIdFound() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().get("/orders/1") {
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("admin1@gmail.com")}")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals(1, response.body<Order>().id)
    }

    @Test
    fun testGetOrderByIdNotFound() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().get("/orders/999") {
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("admin1@gmail.com")}")
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun testPostOrder() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("camilo@mail.com")}")
            setBody(OrderRequest(listOf(OrderItemRequest(productId = 2, quantity = 1))))
        }
        assertEquals(HttpStatusCode.Created, response.status)
    }

    @Test
    fun testDeleteOrder() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().delete("/orders/1") {
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("admin1@gmail.com")}")
        }
        assertTrue(response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.NotFound)
    }

    @Test
    fun testDeleteOrderInvalidId() = testApplication {
        application { configureTestApp() }
        val response = defaultClient().delete("/orders/abc") {
            header(HttpHeaders.Authorization, "Bearer ${getJWTToken("admin1@gmail.com")}")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}
