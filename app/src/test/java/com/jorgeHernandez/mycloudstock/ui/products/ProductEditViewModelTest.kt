package com.jorgeHernandez.mycloudstock.ui.products

import com.jorgeHernandez.mycloudstock.MainDispatcherRule
import com.jorgeHernandez.mycloudstock.data.FakeProductRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ProductEditViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun save_invalidInput_showsError_andDoesNotCallRepository() {
        // Arrange
        val repo = FakeProductRepository()
        val vm = ProductEditViewModel(productId = null, repository = repo)
        vm.onNameChange("")
        vm.onStockChange("10")
        vm.onMaxCapacityChange("5")
        var succeeded = false

        // Act
        vm.save { succeeded = true }

        // Assert
        assertFalseOrTrue(succeeded, expected = false)
        assertEquals(0, repo.addCallsCount)
        assertTrue(repo.addedInputs.isEmpty())
        assertNotNull(vm.uiState.value.errors.nameError)
    }

    @Test
    fun save_validInput_callsRepository_andReportsSuccess() {
        // Arrange
        val repo = FakeProductRepository()
        val vm = ProductEditViewModel(productId = null, repository = repo)
        vm.onNameChange("Rice")
        vm.onStockChange("10")
        vm.onMaxCapacityChange("20")
        var succeeded = false

        // Act
        vm.save { succeeded = true }

        // Assert
        assertTrue(succeeded)
        assertEquals(1, repo.addCallsCount)
        assertEquals(1, repo.addedInputs.size)
        assertEquals("Rice", repo.addedInputs.first().name)
    }

    @Test
    fun save_repositoryFailure_showsReadableError() {
        // Arrange
        val repo = FakeProductRepository().apply {
            shouldFailNextOperation = true
            failureMessage = "Network failure"
        }
        val vm = ProductEditViewModel(productId = null, repository = repo)
        vm.onNameChange("Rice")
        vm.onStockChange("5")
        vm.onMaxCapacityChange("10")
        var succeeded = false

        // Act
        vm.save { succeeded = true }

        // Assert
        assertFalseOrTrue(succeeded, expected = false)
        assertEquals("Network failure", vm.uiState.value.generalError)
    }

    @Test
    fun save_validInput_trimsWhitespaceBeforeSaving() {
        // Arrange
        val repo = FakeProductRepository()
        val vm = ProductEditViewModel(productId = null, repository = repo)
        vm.onNameChange("  Pasta  ")
        vm.onStockChange("4")
        vm.onMaxCapacityChange("12")

        // Act
        vm.save {}

        // Assert
        assertEquals("Pasta", repo.addedInputs.first().name)
    }

    private fun assertFalseOrTrue(actual: Boolean, expected: Boolean) {
        assertEquals(expected, actual)
    }
}
