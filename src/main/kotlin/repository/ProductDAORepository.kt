package com.example.repository

import com.example.db.ProductDAO
import com.example.db.ProductsTable
import com.example.db.UserDAO
import com.example.db.daoToModel
import com.example.db.withTransaction
import com.example.model.Product
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import kotlin.collections.firstOrNull

class ProductDAORepository : ProductsRepository {
    override suspend fun allProducts(): List<Product>  = withTransaction {
        ProductDAO.all().map { daoToModel(it) }
    }

    override suspend fun productById(id: Int) : Product? = withTransaction{
        ProductDAO
            .find{ ProductsTable.id eq id }
            .map(::daoToModel ).firstOrNull()
    }

    override suspend fun productByTitle(title: String): Product? = withTransaction {
        ProductDAO
            .find{ ProductsTable.title eq title }
            .map(::daoToModel ).firstOrNull()
    }

    override suspend fun addProduct(product: Product) = withTransaction {
        val productDao = ProductDAO.find { ProductsTable.id eq product.id}.empty()
        if (productDao) {
            val product = ProductDAO.new {
                this.title = product.title
                this.price = product.price.toBigDecimal()
                this.stock = product.stock
                this.description = product.description
            }
            daoToModel(product)
        }
        null
    }

    override suspend fun removeProduct(id: Int): Boolean = withTransaction {
        val rowsDeleted = ProductsTable.deleteWhere {
            ProductsTable.id eq id
        }
        rowsDeleted == 1
    }
    override suspend fun updateProduct(product: Product): Boolean = withTransaction {
        val existingProduct = ProductDAO.findById(product.id)
        if (existingProduct != null) {
            existingProduct.stock = product.stock
            existingProduct.description = product.description
            existingProduct.price = product.price.toBigDecimal()
            existingProduct.stock = product.stock
            existingProduct.description = product.description
            true
        } else {
            false
        }
    }
}