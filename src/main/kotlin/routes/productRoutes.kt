package com.example.routes

import com.example.model.Product
import com.example.repository.ProductsRepository
import com.example.service.ProductService
import io.ktor.http.HttpStatusCode
import io.ktor.server.auth.authenticate
import io.ktor.server.request.receive
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.delete
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import kotlin.text.toIntOrNull

fun Route.productRoutes (productsRepository: ProductsRepository, productService: ProductService){
    authenticate("jwt-auth") {
        route("/products"){

            get {
                call.respond(productsRepository.allProducts())
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@get
                }
                val product = productsRepository.productById(id)
                if (product == null) {
                    call.respond(HttpStatusCode.NotFound)
                } else {
                    call.respond(product)
                }
            }

            post {
                try {
                    if (!call.requireAdmin()) {
                        call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                        return@post
                    }

                    val product = call.receive<Product>()
                    productService.addProduct(product)
                    call.respond(HttpStatusCode.Created)
                } catch (ex: IllegalStateException) {
                    call.respond(HttpStatusCode.BadRequest)
                }
            }

            delete("/{id}") {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@delete
                }
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@delete
                }
                val product = productsRepository.productById(id)

                if (product == null) {
                    call.respond(HttpStatusCode.NotFound)
                    return@delete
                }

                if (productService.deleteProduct(product)) {
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }

            }
        }
    }
}
