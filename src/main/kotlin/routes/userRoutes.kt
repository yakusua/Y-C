package com.example.routes

import com.example.model.toResponse
import com.example.repository.UserRepository
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.userRoutes(usersRepository: UserRepository) {
    authenticate("jwt-auth") {
        route("/users") {
            get {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@get
                }
                call.respond(usersRepository.allUsers().map { it.toResponse() })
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