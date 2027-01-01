package com.example.routes

import com.example.model.toResponse
import com.example.db.withTransaction
import com.example.model.User
import com.example.repository.UserRepository
import com.example.usecase.DeleteUserUseCase
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.response.*
import io.ktor.server.routing.*

fun Route.userRoutes(usersRepository: UserRepository, deleteUserUseCase: DeleteUserUseCase) {
    authenticate("jwt-auth") {
        route("/users") {
            get {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@get
                }

                val users = withTransaction { usersRepository.allUsers() }

                call.respond(users.map { it.toResponse() })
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

                val user = withTransaction { usersRepository.userByMail(mail) }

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

                if (deleteUserUseCase.deleteUserUseCase(mail)) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }
            }
        }
    }
}