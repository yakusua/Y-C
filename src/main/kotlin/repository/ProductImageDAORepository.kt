package com.example.repository

import com.example.db.ProductDAO
import com.example.db.ProductImageDAO
import com.example.db.ProductImagesTable
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.update
import com.example.model.ProductImage

class ProductImageDAORepository : ProductImageRepository {
    override suspend fun imagesForProduct(productId: Int): List<ProductImage> =
        ProductImageDAO.find { ProductImagesTable.product eq productId }
            .orderBy(ProductImagesTable.position to SortOrder.ASC)
            .map { ProductImage(it.position, it.location) }

    override suspend fun appendAll(productId: Int, locations: List<String>) {
        val product = ProductDAO[productId]
        var position = imagesForProduct(productId).lastOrNull()?.position?.plus(1) ?: 0
        locations.forEach { location ->
            ProductImageDAO.new {
                this.product = product
                this.location = location
                this.position = position++
            }
        }
    }

    override suspend fun reorder(productId: Int, orderedPositions: List<Int>) {
        orderedPositions.forEachIndexed { index, oldPosition ->
            ProductImagesTable.update({
                (ProductImagesTable.product eq productId) and
                    (ProductImagesTable.position eq oldPosition)
            }) {
                it[position] = -(index + 1)
            }
        }
        orderedPositions.indices.forEach { newPosition ->
            ProductImagesTable.update({
                (ProductImagesTable.product eq productId) and
                    (ProductImagesTable.position eq -(newPosition + 1))
            }) {
                it[position] = newPosition
            }
        }
    }
}
