package com.example

import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*
import com.example.model.*
import com.example.model.Garment
import io.ktor.client.call.body

class OrderRoutesTest {

    @Test
    fun testGetAllOrders() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.get("/orders"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val orders = response.body<List<Order>>()
        assertTrue(orders.isNotEmpty())
    }

    @Test
    fun testGetOrderByIdFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.get("/orders/1"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val order = response.body<Order>()
        assertEquals(1, order.id)
    }

    @Test
    fun testGetOrderByIdNotFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.get("/orders/999"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun testPostOrder() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("camilo@mail.com")

        val newOrder = Order(10, listOf(Garment(2, "Pantalón Jeans", "Jeans azul clásico", 15,15.5,"ceda")),100.0)



        val response = client.post("/orders") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(newOrder)
        }

        assertEquals(HttpStatusCode.Created, response.status)
    }

    @Test
    fun testDeleteOrder() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.delete("/orders/1"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertTrue(response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.NotFound)
    }

    @Test
    fun testDeleteOrderInvalidId() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()

        val token = getJWTToken("admin1@gmail.com")

        val response = client.delete("/orders/abc"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.BadRequest, response.status)
    }
}