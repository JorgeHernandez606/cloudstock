package com.jorgeHernandez.mycloudstock.data

import com.jorgeHernandez.mycloudstock.data.model.Category
import com.jorgeHernandez.mycloudstock.data.model.Product
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeProductRepository(
    initialProducts: List<Product> = emptyList(),
    private val categories: List<Category> = listOf(
        Category(id = "cat-1", name = "Food"),
        Category(id = "cat-2", name = "Beverages")
    )
) : ProductRepository {

    private val productsFlow = MutableStateFlow(initialProducts)
    val addedInputs = mutableListOf<ProductInput>()
    val updatedInputs = mutableListOf<Pair<String, ProductInput>>()
    val deletedIds = mutableListOf<String>()

    var addCallsCount = 0
        private set
    var updateCallsCount = 0
        private set
    var shouldFailNextOperation = false
    var failureMessage = "Simulated repository error"

    override fun observeMyProducts(): Flow<List<Product>> = productsFlow

    override suspend fun getProduct(id: String): Result<Product> {
        if (shouldFailNextOperation) {
            shouldFailNextOperation = false
            return Result.failure(IllegalStateException(failureMessage))
        }
        val found = productsFlow.value.firstOrNull { it.productId == id }
            ?: return Result.failure(NoSuchElementException("Product not found"))
        return Result.success(found)
    }

    override suspend fun getCategories(): Result<List<Category>> = Result.success(categories)

    override suspend fun addProduct(input: ProductInput): Result<String> {
        addCallsCount++
        if (shouldFailNextOperation) {
            shouldFailNextOperation = false
            return Result.failure(IllegalStateException(failureMessage))
        }
        addedInputs.add(input)
        val newId = "fake-${productsFlow.value.size + 1}"
        val created = Product(
            productId = newId,
            userId = "fake-user",
            name = input.name.trim(),
            categoryId = input.categoryId,
            categoryName = input.categoryName,
            stock = input.stock,
            maxCapacity = input.maxCapacity,
            status = "pending"
        )
        productsFlow.value = productsFlow.value + created
        return Result.success(newId)
    }

    override suspend fun updateProduct(id: String, input: ProductInput): Result<Unit> {
        updateCallsCount++
        if (shouldFailNextOperation) {
            shouldFailNextOperation = false
            return Result.failure(IllegalStateException(failureMessage))
        }
        updatedInputs.add(id to input)
        productsFlow.value = productsFlow.value.map { existing ->
            if (existing.productId == id) {
                existing.copy(
                    name = input.name.trim(),
                    categoryId = input.categoryId,
                    categoryName = input.categoryName,
                    stock = input.stock,
                    maxCapacity = input.maxCapacity
                )
            } else {
                existing
            }
        }
        return Result.success(Unit)
    }

    override suspend fun updateProduct(oldProduct: Product, updatedProduct: Product): Result<Unit> {
        return updateProduct(
            updatedProduct.productId,
            ProductInput(
                name = updatedProduct.name,
                categoryId = updatedProduct.categoryId,
                categoryName = updatedProduct.categoryName,
                stock = updatedProduct.stock,
                maxCapacity = updatedProduct.maxCapacity
            )
        )
    }

    override suspend fun deleteProduct(id: String): Result<Unit> {
        if (shouldFailNextOperation) {
            shouldFailNextOperation = false
            return Result.failure(IllegalStateException(failureMessage))
        }
        deletedIds.add(id)
        productsFlow.value = productsFlow.value.filterNot { it.productId == id }
        return Result.success(Unit)
    }
}
