package com.example.repository

import com.example.db.ProductDAO
import com.example.db.ProductsTable
import com.example.db.daoToModel
import com.example.model.Product
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.update

class ProductDAORepository : ProductsRepository {

    override suspend fun allProducts(): List<Product> {
        return ProductDAO.all().map { daoToModel(it) }
    }

    override suspend fun productById(id: Int): Product? {
        return ProductDAO
            .find { ProductsTable.id eq id }
            .map(::daoToModel).firstOrNull()
    }

    override suspend fun productByTitle(title: String): Product? {
        return ProductDAO
            .find { ProductsTable.title eq title }
            .map(::daoToModel).firstOrNull()
    }

    override suspend fun addProduct(product: Product): Product? {
        val productDao = ProductDAO.find { ProductsTable.id eq product.id }.empty()
        if (productDao) {
            val insertedProduct = ProductDAO.new {
                this.title = product.title
                this.price = product.price.toBigDecimal()
                this.stock = product.stock
                this.description = product.description
            }
            return daoToModel(insertedProduct)
        } else {
            return null
        }
    }

    override suspend fun decrementStock(
        id: Int,
        quantity: Int
    ): Boolean {

        return ProductsTable.update({
            (ProductsTable.id eq id) and
                    (ProductsTable.stock greaterEq quantity)
        }) {
            it.update(stock, stock - quantity)
        } == 1
    }

    override suspend fun incrementStock(
        id: Int,
        quantity: Int
    ): Boolean {

        return ProductsTable.update({
            ProductsTable.id eq id
        }) {
            it.update(stock, stock + quantity)
        } == 1
    }

    override suspend fun removeProduct(id: Int): Boolean {
        val rowsDeleted = ProductsTable.deleteWhere {
            ProductsTable.id eq id
        }
        return rowsDeleted == 1
    }

    override suspend fun updateProduct(product: Product): Boolean {
        val existingProduct = ProductDAO.findById(product.id)
        if (existingProduct != null) {
            existingProduct.stock = product.stock
            existingProduct.title = product.title
            existingProduct.description = product.description
            existingProduct.price = product.price.toBigDecimal()
            return true
        } else {
            return false
        }
    }
}