package com.example

import com.example.db.withTransaction
import com.example.model.RegisterRequest
import com.example.model.UserResponse
import com.example.model.toResponse
import com.example.repository.UserDaoRepository
import com.example.service.AuthService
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

class UserRoutesTest {

    @Test
    fun getAllUsersReturnsPersistedUsers() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().get("/users") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        val users = response.body<List<UserResponse>>()
        assertEquals(listOf("camilo@mail.com"), users.map { it.mail })
    }

    @Test
    fun getUserByMailReturnsPersistedUser() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().get("/users/camilo@mail.com") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("camilo@mail.com", response.body<UserResponse>().mail)
    }

    @Test
    fun getUserByMailReturnsNotFoundForUnknownUser() = testApplication {
        startTestApp()
        val token = getJWTToken("admin1@gmail.com")

        val response = defaultClient().get("/users/unknown@mail.com") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NotFound, response.status)
    }

    @Test
    fun registerPersistsUserWithHashedPassword() = testApplication {
        startTestApp()
        val request = RegisterRequest(
            name = "Juan",
            email = "juan@mail.com",
            phoneNumber = "101010101",
            password = "Password123"
        )

        val response = defaultClient().post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(request)
        }

        assertEquals(HttpStatusCode.Created, response.status)
        val persisted = withTransaction {
            UserDaoRepository().userByMail("juan@mail.com")
        }
        assertNotNull(persisted)
        assertTrue(persisted.password != request.password)
        assertTrue(AuthService.verifyPassword(request.password, persisted.password))
    }

    @Test
    fun deleteUserRemovesRegisteredUserFromDatabase() = testApplication {
        startTestApp()
        val client = defaultClient()
        val registered = client.post("/auth/register") {
            contentType(ContentType.Application.Json)
            setBody(
                RegisterRequest(
                    name = "Test User",
                    email = "test@mail.com",
                    phoneNumber = "101010102",
                    password = "Password123"
                )
            )
        }
        assertEquals(HttpStatusCode.Created, registered.status)
        val token = getJWTToken("admin1@gmail.com")

        val response = client.delete("/users/test@mail.com") {
            header(HttpHeaders.Authorization, "Bearer $token")
        }

        assertEquals(HttpStatusCode.NoContent, response.status)
        assertEquals(
            null,
            withTransaction { UserDaoRepository().userByMail("test@mail.com") }
        )
    }
}
