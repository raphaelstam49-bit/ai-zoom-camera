package com.example.data

import kotlinx.coroutines.flow.Flow

class RestorationRepository(private val dao: SavedRestorationDao) {
    val allRestorations: Flow<List<SavedRestoration>> = dao.getAllRestorations()

    suspend fun insert(restoration: SavedRestoration) {
        dao.insertRestoration(restoration)
    }

    suspend fun deleteById(id: Int) {
        dao.deleteRestorationById(id)
    }
}
