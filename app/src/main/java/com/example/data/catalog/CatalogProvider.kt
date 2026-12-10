package com.example.data.catalog

import com.example.data.model.CatalogSection
import com.example.data.model.MediaItem

/**
 * Modular, declarative catalog provider contract (safe data-driven equivalent of MainAPI).
 * Providers supply catalog sections, search results, and stream metadata without executing dynamic binaries.
 */
interface CatalogProvider {
    val id: String
    val name: String
    val description: String
    val badge: String
    val isBuiltIn: Boolean

    fun getAllItems(): List<MediaItem>
    fun getHomeSections(): List<CatalogSection>
    fun search(query: String): List<MediaItem> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return getAllItems()
        return getAllItems().filter { item ->
            item.title.lowercase().contains(q) ||
                item.tagline.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.genres.any { it.lowercase().contains(q) } ||
                item.providerName.lowercase().contains(q)
        }
    }
}
