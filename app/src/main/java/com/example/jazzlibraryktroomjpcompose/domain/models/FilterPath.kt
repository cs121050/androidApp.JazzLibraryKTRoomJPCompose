package com.example.jazzlibraryktroomjpcompose.domain.models

data class FilterPath(
    val autoIncrementId: Int = 0,
    val categoryId: Int,
    val entityId: Int,
    val entityName: String,
    val playlistId: Long? = null,
    val isDeletedPlaylist: Boolean = false
) {
    val categoryName: String
        get() = CATEGORIES.find { it.first == categoryId }?.second ?: "Unknown"

    val displayInfo: String
        get() = if (categoryId == CATEGORY_PLAYLIST) {
            "$categoryName: $entityName (ID: $playlistId)"
        } else {
            "$categoryName: $entityName (ID: $entityId)"
        }

    companion object {
        const val CATEGORY_INSTRUMENT = 1
        const val CATEGORY_ARTIST = 2
        const val CATEGORY_DURATION = 3
        const val CATEGORY_TYPE = 4
        const val CATEGORY_PLAYLIST = 5
        const val CATEGORY_SEARCH = 99

        val CATEGORIES = listOf(
            CATEGORY_INSTRUMENT to "Instrument",
            CATEGORY_ARTIST to "Artist",
            CATEGORY_DURATION to "Duration",
            CATEGORY_TYPE to "Type",
            CATEGORY_PLAYLIST to "Playlist",
            CATEGORY_SEARCH to "Search"
        )

        fun getCategoryName(categoryId: Int): String =
            CATEGORIES.find { it.first == categoryId }?.second ?: "Unknown"

        fun normalizeFilterPath(filters: List<FilterPath>): List<FilterPath> {
            val searchFilters = filters.filter { it.categoryId == CATEGORY_SEARCH }
            val playlistFilters = filters.filter { it.categoryId == CATEGORY_PLAYLIST }
            val otherFilters = filters.filter {
                it.categoryId != CATEGORY_SEARCH &&
                        it.categoryId != CATEGORY_PLAYLIST
            }

            return searchFilters + playlistFilters + otherFilters
        }
    }

    fun isSameCategory(other: FilterPath): Boolean =
        categoryId == other.categoryId

    fun isSameEntity(other: FilterPath): Boolean =
        if (categoryId == CATEGORY_PLAYLIST && other.categoryId == CATEGORY_PLAYLIST) {
            playlistId == other.playlistId
        } else {
            categoryId == other.categoryId && entityId == other.entityId
        }

    override fun toString(): String = displayInfo
}