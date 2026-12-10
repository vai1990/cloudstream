package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarIndex: Int = 0,
    val accentIndex: Int = 0,
    val isKids: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "watch_history",
    primaryKeys = ["profileId", "mediaId"]
)
data class WatchHistoryEntity(
    val profileId: Long,
    val mediaId: String,
    val episodeId: String?,
    val title: String,
    val subtitle: String,
    val posterRes: Int?,
    val posterUrl: String?,
    val streamUrl: String,
    val streamFormat: String,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
}

@Entity(
    tableName = "bookmarks",
    primaryKeys = ["profileId", "mediaId"]
)
data class BookmarkEntity(
    val profileId: Long,
    val mediaId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_repos")
data class CustomRepoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val url: String,
    val description: String,
    val isEnabled: Boolean = true,
    val itemCount: Int = 0,
    val cachedJson: String = "",
    val lastSyncedAt: Long = System.currentTimeMillis()
)
