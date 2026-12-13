package com.jorgeHernandez.mycloudstock.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProductValidatorTest {

    @Test
    fun validateAll_validInput_returnsValidResult() {
        // Arrange
        val name = "Olive Oil"
        val categoryId = "cat-1"
        val stockText = "10"
        val maxCapacityText = "25"

        // Act
        val result = ProductValidator.validateAll(name, categoryId, stockText, maxCapacityText)

        // Assert
        assertTrue(result.isValid)
        assertNull(result.nameError)
        assertNull(result.categoryError)
        assertNull(result.stockError)
        assertNull(result.maxCapacityError)
    }

    @Test
    fun validateName_blankName_returnsRequiredError() {
        // Arrange & Act
        val error = ProductValidator.validateName("   ")

        // Assert
        assertEquals("Product name is required", error)
    }

    @Test
    fun validateName_exactly60Chars_boundaryPasses() {
        // Arrange
        val exactly60 = "A".repeat(60)

        // Act
        val error = ProductValidator.validateName(exactly60)

        // Assert
        assertNull(error)
    }

    @Test
    fun validateName_61Chars_boundaryFails() {
        // Arrange
        val sixtyOne = "A".repeat(61)

        // Act
        val error = ProductValidator.validateName(sixtyOne)

        // Assert
        assertEquals("Maximum 60 characters", error)
    }

    @Test
    fun validateStock_equalToMaxCapacity_boundaryPasses() {
        // Arrange & Act
        val error = ProductValidator.validateStock("20", "20")

        // Assert
        assertNull(error)
    }

    @Test
    fun validateStock_aboveMaxCapacity_returnsError() {
        // Arrange & Act
        val error = ProductValidator.validateStock("25", "20")

        // Assert
        assertFalse(error.isNullOrBlank())
    }
}
