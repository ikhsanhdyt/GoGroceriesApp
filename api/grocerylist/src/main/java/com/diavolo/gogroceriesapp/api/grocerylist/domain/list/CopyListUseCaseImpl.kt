package com.diavolo.gogroceriesapp.api.grocerylist.domain.list

import com.diavolo.gogroceriesapp.api.grocerylist.data.repository.GroceryListRepository
import javax.inject.Inject

class CopyListUseCaseImpl @Inject constructor(
    private val repository: GroceryListRepository
) : CopyListUseCase {

    override suspend fun invoke(sourceListId: Long, name: String, budgetRupiah: Long?): Long {
        return repository.copy(
            sourceListId = sourceListId,
            name = name,
            budgetRupiah = budgetRupiah
        )
    }
}
