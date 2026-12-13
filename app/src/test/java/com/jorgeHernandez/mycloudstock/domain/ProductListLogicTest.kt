package com.jorgeHernandez.mycloudstock.domain

import com.jorgeHernandez.mycloudstock.data.model.Product
import org.junit.Assert.assertEquals
import org.junit.Test

class ProductListLogicTest {

    private val sampleProducts = listOf(
        Product(productId = "1", name = "Apples", categoryName = "Food", stock = 30, maxCapacity = 50),
        Product(productId = "2", name = "Bananas", categoryName = "Food", stock = 5, maxCapacity = 20),
        Product(productId = "3", name = "Water", categoryName = "Beverages", stock = 15, maxCapacity = 30)
    )

    @Test
    fun filterProducts_matchesNameOrCategoryCaseInsensitive() {
        // Arrange & Act
        val result = ProductListLogic.filterProducts(sampleProducts, "bev")

        // Assert
        assertEquals(1, result.size)
        assertEquals("Water", result.first().name)
    }

    @Test
    fun sortProducts_lowestStockFirst_ordersByStockAscending() {
        // Arrange & Act
        val sorted = ProductListLogic.sortProducts(sampleProducts, ProductSortOrder.STOCK_ASC)

        // Assert
        assertEquals(listOf("2", "3", "1"), sorted.map { it.productId })
    }

    @Test
    fun computeStats_calculatesTotalProductsAndLowStockCount() {
        // Arrange & Act
        val stats = ProductListLogic.computeStats(sampleProducts)

        // Assert
        assertEquals(3, stats.totalProducts)
        assertEquals(1, stats.lowStockCount)
    }
}
