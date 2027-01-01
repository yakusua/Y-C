package com.example.service

import com.example.ValidationException
import com.example.ResourceNotFoundException
import com.example.db.withTransaction
import com.example.repository.ProductImageRepository
import com.example.repository.ProductsRepository

data class ProductImageUpload(
    val filename: String?,
    val contentType: String?,
    val image: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false

        other as ProductImageUpload

        if (filename != other.filename) return false
        if (contentType != other.contentType) return false
        if (!image.contentEquals(other.image)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = filename?.hashCode() ?: 0
        result = 31 * result + (contentType?.hashCode() ?: 0)
        result = 31 * result + image.contentHashCode()
        return result
    }

}

class ProductImageService(
    private val productsRepository: ProductsRepository,
    private val productImageRepository: ProductImageRepository,
    private val storage: ProductImageStorage,
) {

    suspend fun upload(
        productId: Int,
        uploads: List<ProductImageUpload>,
    ) {
        if (uploads.isEmpty()) throw ValidationException("At least one image file is required")
        uploads.forEach { upload ->
            if (upload.filename?.endsWith(".webp", ignoreCase = true) != true ||
                upload.contentType?.equals("image/webp", ignoreCase = true) != true ||
                !upload.image.isWebp()
            ) {
                throw ValidationException("Only valid WebP images are supported")
            }

            if (upload.image.isEmpty() || upload.image.size > MAX_IMAGE_SIZE_BYTES) {
                throw ValidationException("Image must be between 1 byte and 5 MB")
            }

        }

        if (withTransaction { productsRepository.productById(productId) } == null) {
            throw ResourceNotFoundException("Product not found")
        }

        val locations = mutableListOf<String>()
        try {
            uploads.forEach { locations += storage.save(it.image) }
            withTransaction { productImageRepository.appendAll(productId, locations) }
        } catch (cause: Exception) {
            locations.forEach { location ->
                try {
                    storage.delete(location)
                } catch (cleanupFailure: Exception) {
                    cause.addSuppressed(cleanupFailure)
                }
            }
            throw cause
        }
    }

    suspend fun imageForProduct(productId: Int, position: Int = 0): ByteArray? {
        if (position < 0) return null
        val location = withTransaction {
            productImageRepository.imagesForProduct(productId).firstOrNull { it.position == position }?.location
        } ?: return null
        return storage.read(location) ?: error("Product image is missing from storage: $location")
    }

    suspend fun imagePositionsForProduct(productId: Int): List<Int> =
        withTransaction { productImageRepository.imagesForProduct(productId).map { it.position } }

    suspend fun imageLocationsForProduct(productId: Int): List<String> =
        withTransaction { productImageRepository.imagesForProduct(productId).map { it.location } }

    suspend fun reorderImages(productId: Int, orderedPositions: List<Int>) {
        withTransaction {
            val currentPositions = productImageRepository.imagesForProduct(productId).map { it.position }
            if (orderedPositions.size != currentPositions.size ||
                orderedPositions.toSet() != currentPositions.toSet()
            ) {
                throw ValidationException("Image order must include each product image exactly once")
            }
            productImageRepository.reorder(productId, orderedPositions)
        }
    }

    suspend fun deleteStoredImage(location: String) {
        storage.delete(location)
    }

    private fun ByteArray.isWebp(): Boolean =
        size >= 12 &&
            this[0] == 'R'.code.toByte() &&
            this[1] == 'I'.code.toByte() &&
            this[2] == 'F'.code.toByte() &&
            this[3] == 'F'.code.toByte() &&
            this[8] == 'W'.code.toByte() &&
            this[9] == 'E'.code.toByte() &&
            this[10] == 'B'.code.toByte() &&
            this[11] == 'P'.code.toByte()

    private companion object {
        const val MAX_IMAGE_SIZE_BYTES = 5 * 1024 * 1024
    }
}
