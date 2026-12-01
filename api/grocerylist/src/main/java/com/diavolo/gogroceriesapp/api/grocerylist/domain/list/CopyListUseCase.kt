package com.diavolo.gogroceriesapp.api.grocerylist.domain.list

interface CopyListUseCase {
    suspend operator fun invoke(sourceListId: Long, name: String, budgetRupiah: Long?): Long
}
