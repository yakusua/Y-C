package com.example.routes

import com.example.model.Product
import com.example.db.withTransaction
import com.example.repository.ProductsRepository
import com.example.service.ProductImageService
import com.example.service.ProductImageUpload
import com.example.service.ProductService
import io.ktor.http.*
import io.ktor.server.auth.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.content.*
import com.example.ValidationException

private const val MAX_PRODUCT_IMAGE_SIZE = 5 * 1024 * 1024

fun Route.productRoutes(
    productsRepository: ProductsRepository,
    productService: ProductService,
    productImageService: ProductImageService,
) {
    route("/products") {
        get("/{id}/image") {
            val id = call.parameters["id"]?.toIntOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            val image = productImageService.imageForProduct(id)
            if (image == null) {
                call.respond(HttpStatusCode.NotFound)
            } else {
                call.respondBytes(image, ContentType.parse("image/webp"))
            }
        }

        get("/{id}/images") {
            val id = call.parameters["id"]?.toIntOrNull()
            if (id == null) {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            call.respond(productImageService.imagePositionsForProduct(id))
        }

        get("/{id}/images/{position}") {
            val id = call.parameters["id"]?.toIntOrNull()
            val position = call.parameters["position"]?.toIntOrNull()
            if (id == null || position == null || position < 0) {
                call.respond(HttpStatusCode.BadRequest)
                return@get
            }
            val image = productImageService.imageForProduct(id, position)
            if (image == null) {
                call.respond(HttpStatusCode.NotFound)
            } else {
                call.respondBytes(image, ContentType.parse("image/webp"))
            }
        }

        authenticate("jwt-auth") {
            get {
                val products = withTransaction { productsRepository.allProducts() }
                call.respond(products)
            }

            get("/{id}") {
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@get
                }
                val product = withTransaction { productsRepository.productById(id) }
                if (product == null) {
                    call.respond(HttpStatusCode.NotFound)
                } else {
                    call.respond(product)
                }
            }

            put("/{id}/images/order") {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@put
                }
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@put
                }
                productImageService.reorderImages(id, call.receive<List<Int>>())
                call.respond(HttpStatusCode.NoContent)
            }

            post("/{id}/image") {
                if (!call.requireAdmin()) {
                    call.respond(HttpStatusCode.Forbidden, mapOf("error" to "Not allowed"))
                    return@post
                }
                val id = call.parameters["id"]?.toIntOrNull()
                if (id == null) {
                    call.respond(HttpStatusCode.BadRequest)
                    return@post
                }

                val uploads = mutableListOf<ProductImageUpload>()
                call.receiveMultipart(formFieldLimit = MAX_PRODUCT_IMAGE_SIZE.toLong()).forEachPart { part ->
                    try {
                        if (part is PartData.FileItem) {
                            val image = part.streamProvider().use { it.readNBytes(MAX_PRODUCT_IMAGE_SIZE + 1) }
                            if (image.size > MAX_PRODUCT_IMAGE_SIZE) {
                                throw ValidationException("Image must not exceed 5 MB")
                            }
                            uploads += ProductImageUpload(
                                part.originalFileName,
                                part.contentType?.toString(),
                                image,
                            )
                        }
                    } finally {
                        part.dispose()
                    }
                }
                productImageService.upload(id, uploads)
                call.respond(HttpStatusCode.Created)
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
                val product = withTransaction { productsRepository.productById(id) }

                if (product == null) {
                    call.respond(HttpStatusCode.NotFound)
                    return@delete
                }

                val imageLocations = productImageService.imageLocationsForProduct(id)
                if (productService.deleteProduct(product)) {
                    imageLocations.forEach { productImageService.deleteStoredImage(it) }
                    call.respond(HttpStatusCode.NoContent)
                } else {
                    call.respond(HttpStatusCode.NotFound)
                }

            }
        }
    }
}
