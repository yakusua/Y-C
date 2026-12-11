package com.example.repository

import com.example.db.ProductDAO
import com.example.db.ProductsTable
import com.example.db.daoToModel
import com.example.db.withTransaction
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import kotlin.collections.firstOrNull
import com.example.model.Product
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.minus
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.update

class ProductDAORepository : ProductsRepository {
    override suspend fun allProducts(): List<Product>   {
        return withTransaction { ProductDAO.all().map { daoToModel(it) } }
    }

    override suspend fun productById(id: Int) : Product? {
        return withTransaction {
            ProductDAO
                .find{ ProductsTable.id eq id }
                .map(::daoToModel ).firstOrNull()
        }
    }

    override suspend fun productByTitle(title: String): Product? {
        return withTransaction {
            ProductDAO
                .find{ ProductsTable.title eq title }
                .map(::daoToModel ).firstOrNull()
        }
    }

    override suspend fun addProduct(product: Product): Product? {
        return withTransaction {
            val productDao = ProductDAO.find { ProductsTable.id eq product.id}.empty()
            if (productDao) {
                val insertedProduct = ProductDAO.new {
                    this.title = product.title
                    this.price = product.price.toBigDecimal()
                    this.stock = product.stock
                    this.description = product.description
                }
                daoToModel(insertedProduct)
            } else {
                null
            }
        }
    }

    override suspend fun decrementStock(
        id: Int,
        quantity: Int
    ): Boolean {

        return withTransaction {
            ProductsTable.update({
                (ProductsTable.id eq id) and
                        (ProductsTable.stock greaterEq quantity)
            }) {
                it.update(stock, stock - quantity)
            } == 1
        }
    }
    override suspend fun incrementStock(
        id: Int,
        quantity: Int
    ): Boolean {

        return withTransaction {
            ProductsTable.update({
                ProductsTable.id eq id
            }) {
                it.update(stock, stock + quantity)
            } == 1
        }
    }

    override suspend fun removeProduct(id: Int): Boolean  {
        return withTransaction {
            val rowsDeleted = ProductsTable.deleteWhere {
                ProductsTable.id eq id
            }
            rowsDeleted == 1
        }
    }

    override suspend fun updateProduct(product: Product): Boolean {
        return withTransaction {
            val existingProduct = ProductDAO.findById(product.id)
            if (existingProduct != null) {
                existingProduct.stock = product.stock
                existingProduct.title = product.title
                existingProduct.description = product.description
                existingProduct.price = product.price.toBigDecimal()
                true
            } else {
                false
            }
        }
    }
}