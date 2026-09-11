package com.example.routes

import io.ktor.server.application.ApplicationCall
import io.ktor.server.auth.jwt.JWTPrincipal
import io.ktor.server.auth.principal

fun ApplicationCall.requireAdmin(): Boolean {
    val principal = this.principal<JWTPrincipal>() ?: return false
    val role = principal.payload.getClaim("role")?.asString()
    return role == "ADMIN"
}
