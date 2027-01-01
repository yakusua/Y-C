package com.example.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardOpenOption
import java.util.UUID

interface ProductImageStorage {
    suspend fun save(image: ByteArray): String
    suspend fun read(location: String): ByteArray?
    suspend fun delete(location: String)
}

class FileSystemProductImageStorage(directory: Path) : ProductImageStorage {
    private val root = directory.toAbsolutePath().normalize()

    init {
        Files.createDirectories(root)
    }

    override suspend fun save(image: ByteArray): String = withContext(Dispatchers.IO) {
        val location = "${UUID.randomUUID()}.webp"
        Files.write(
            resolve(location),
            image,
            StandardOpenOption.CREATE_NEW,
            StandardOpenOption.WRITE,
        )
        location
    }

    override suspend fun read(location: String): ByteArray? = withContext(Dispatchers.IO) {
        val file = resolve(location)
        if (Files.isRegularFile(file)) Files.readAllBytes(file) else null
    }

    override suspend fun delete(location: String) {
        withContext(Dispatchers.IO) {
            Files.deleteIfExists(resolve(location))
        }
    }

    private fun resolve(location: String): Path {
        require(location.matches(Regex("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.webp"))) {
            "Invalid product image location"
        }
        val file = root.resolve(location).normalize()
        require(file.parent == root) { "Invalid product image location" }
        return file
    }
}
