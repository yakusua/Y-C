package com.example.routes

import com.example.AuthService
import com.example.model.RegisterRequest
import com.example.model.User
import com.example.model.toResponse
import com.example.repository.UserRepository
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal
import io.ktor.server.application.ApplicationCallPipeline
import io.ktor.server.application.call
import io.ktor.server.application.createRouteScopedPlugin
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.intercept
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlin.collections.map

fun Route.userRoutes(usersRepository: UserRepository) {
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
                    val request = call.receive<RegisterRequest>()
                    usersRepository.addUser(
                        User(
                            id = 0,
                            name = request.name,
                            mail = request.email,
                            phoneNumber = request.phoneNumber,
                            password = AuthService.hashPassword(request.password),
                        )
                    )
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