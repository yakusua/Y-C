package com.example.routes

import com.example.service.AuthService
import com.example.model.RegisterRequest
import com.example.model.User
import com.example.model.toResponse
import com.example.repository.UserRepository
import com.example.service.UserService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlin.collections.map

fun Route.userRoutes(usersRepository: UserRepository, userService: UserService) {
    authenticate("jwt-auth") {
        route("/users") {
            get {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@get
                }
                call.respond(usersRepository.allUsers().map{it.toResponse()})
            }
            get("/{mail}") {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@get
                }

                val mail = call.parameters["mail"]
                if (mail.isNullOrBlank()) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@get
                }
                val user = usersRepository.userByMail(mail)
                if (user == null) {
                    call.respond(HttpStatusCode.NotFound)
                } else {
                    call.respond(user.toResponse())
                }
            }

            post {
                try {
                    if (!call.requireAdmin()) {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                        return@post
                    }
                    val registerRequest = call.receive<RegisterRequest>()
                    val hashedPassword = AuthService.hashPassword(registerRequest.password)
                    val user = User(
                        id = 0,
                        name = registerRequest.name,
                        mail = registerRequest.email,
                        phoneNumber = registerRequest.phoneNumber,
                        password = hashedPassword,
                    )
                    usersRepository.addUser(user)

                    call.respond(HttpStatusCode.Created)
                } catch (ex: IllegalStateException) {
                    call.respond(HttpStatusCode.BadRequest)
                }
            }

            delete("/{mail}") {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@delete
                }
                val mail = call.parameters["mail"]
                if (mail.isNullOrBlank()) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@delete
                }
                if (usersRepository.removeUser(mail)) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}