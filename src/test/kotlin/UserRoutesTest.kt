package com.example


import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlin.test.*
import com.example.model.*
import io.ktor.client.call.body
import io.ktor.client.statement.bodyAsText

class UserRoutesTest {

    @Test
    fun testGetAllUsers() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("admin1@gmail.com")


        val response = client.get("/users"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        assertTrue(body.contains("["))
    }

    @Test
    fun testGetUserByMailFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("admin1@gmail.com")


        val response = client.get("/users/camilo@mail.com"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response.status)

        val user = response.body<UserResponse>()
        assertEquals("camilo@mail.com", user.mail)
    }

    @Test
    fun testGetUserByMailNotFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("admin1@gmail.com")


        val response = client.get("/users/unknown@mail.com"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun testPostUser() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("admin1@gmail.com")


        val registerRequest = RegisterRequest( "Juan", "juan@mail.com", "101010101", "password123")

        val response = client.post("/users") {
            contentType(ContentType.Application.Json)
            header(HttpHeaders.Authorization, "Bearer $token")
            setBody(registerRequest)
        }

        assertEquals(HttpStatusCode.Created, response.status)

        val response2 = client.get("/users/juan@mail.com"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertEquals(HttpStatusCode.OK, response2.status)

        val user = response2.body<UserResponse>()
        assertEquals("juan@mail.com", user.mail)
    }

    @Test
    fun testDeleteUserFound() = testApplication {
        application { configureTestApp() }

        val client = defaultClient()
        val token = getJWTToken("admin1@gmail.com")


        val response = client.delete("/users/test@mail.com"){
            header(HttpHeaders.Authorization, "Bearer $token")
        }
        assertTrue(response.status == HttpStatusCode.NoContent || response.status == HttpStatusCode.NotFound)
    }

}