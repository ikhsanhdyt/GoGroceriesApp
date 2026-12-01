package com.diavolo.gogroceriesapp.api.grocerylist.domain.shopping

import com.diavolo.gogroceriesapp.api.grocerylist.data.repository.GroceryListRepository
import com.diavolo.gogroceriesapp.core.entity.grocery.GroceryItem
import com.diavolo.gogroceriesapp.core.entity.grocery.GroceryList
import com.diavolo.gogroceriesapp.core.entity.grocery.ListStatus
import com.diavolo.gogroceriesapp.core.entity.grocery.UnitOfMeasure
import com.diavolo.gogroceriesapp.api.grocerylist.FakeTimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ShoppingStatusUseCaseTest {

    private val repository = RecordingRepository()
    private val timeProvider = FakeTimeProvider(now = 5_000L)

    @Test
    fun `start shopping changes a draft list to active`() = runBlocking {
        StartShoppingUseCaseImpl(repository)(shoppingList(ListStatus.Draft))

        assertEquals(ListStatus.Active, repository.updatedList?.status)
    }

    @Test
    fun `finish shopping changes an active list to completed`() = runBlocking {
        FinishShoppingUseCaseImpl(repository, timeProvider)(shoppingList(ListStatus.Active))

        assertEquals(ListStatus.Completed, repository.updatedList?.status)
    }

    @Test
    fun `finish shopping records the completion time`() = runBlocking {
        FinishShoppingUseCaseImpl(repository, timeProvider)(shoppingList(ListStatus.Active))

        assertEquals(5_000L, repository.updatedList?.completedAt)
    }

    @Test
    fun `a list that is not active cannot be finished`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                FinishShoppingUseCaseImpl(repository, timeProvider)(shoppingList(ListStatus.Draft))
            }
        }
        assertNull(repository.updatedList)
    }

    @Test
    fun `an empty list cannot start shopping`() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                StartShoppingUseCaseImpl(repository)(
                    shoppingList(ListStatus.Draft).copy(items = emptyList())
                )
            }
        }
    }

    private fun shoppingList(status: ListStatus) = GroceryList(
        id = 1,
        name = "Weekly groceries",
        status = status,
        budgetRupiah = 250_000,
        createdAt = 1,
        updatedAt = 1,
        items = listOf(
            GroceryItem(
                id = 1,
                listId = 1,
                categoryId = null,
                name = "Bananas",
                quantity = 1.0,
                unit = UnitOfMeasure.PACK,
                estimatedPriceRupiah = 25_000,
                actualPriceRupiah = null,
                isChecked = false,
                notes = null,
                position = 0
            )
        )
    )

    private class RecordingRepository : GroceryListRepository {
        var updatedList: GroceryList? = null

        override fun observeLists(): Flow<List<GroceryList>> = emptyFlow()

        override fun observeListWithItems(id: Long): Flow<GroceryList?> = emptyFlow()

        override suspend fun create(name: String, budgetRupiah: Long?): Long = 1

        override suspend fun copy(sourceListId: Long, name: String, budgetRupiah: Long?): Long = 1

        override suspend fun update(list: GroceryList) {
            updatedList = list
        }

        override suspend fun delete(id: Long) = Unit

        override suspend fun addItem(item: GroceryItem): Long = 1

        override suspend fun updateItem(item: GroceryItem) = Unit

        override suspend fun toggleChecked(itemId: Long, checked: Boolean) = Unit

        override suspend fun deleteItem(itemId: Long) = Unit
    }
}
