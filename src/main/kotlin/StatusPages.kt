package com.example

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import org.slf4j.LoggerFactory

fun Application.configureStatusPages() {
    val logger = LoggerFactory.getLogger("com.example.StatusPages")

    install(StatusPages) {
        exception<IllegalArgumentException> { call, cause ->
            logger.warn("Invalid request", cause)
            call.respond(
                HttpStatusCode.BadRequest,
                mapOf("error" to "The request contains invalid data")
            )
        }
        exception<IllegalStateException> { call, cause ->
            logger.warn("Request cannot be completed", cause)
            call.respond(
                HttpStatusCode.Conflict,
                mapOf("error" to "The request cannot be completed")
            )
        }
        exception<Throwable> { call, cause ->
            logger.error("Unhandled application error", cause)
            call.respondText(
                text = "An internal server error occurred",
                status = HttpStatusCode.InternalServerError
            )
        }
    }
}
