package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profiles ORDER BY id ASC")
    fun observeProfiles(): Flow<List<UserProfileEntity>>

    @Query("SELECT COUNT(*) FROM user_profiles")
    suspend fun countProfiles(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: UserProfileEntity): Long

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: Long)
}

@Dao
interface WatchHistoryDao {
    @Query("SELECT * FROM watch_history WHERE profileId = :profileId ORDER BY updatedAt DESC")
    fun observeHistory(profileId: Long): Flow<List<WatchHistoryEntity>>

    @Query("SELECT * FROM watch_history WHERE profileId = :profileId AND mediaId = :mediaId LIMIT 1")
    suspend fun getProgress(profileId: Long, mediaId: String): WatchHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(entry: WatchHistoryEntity)

    @Query("DELETE FROM watch_history WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun removeHistoryItem(profileId: Long, mediaId: String)

    @Query("DELETE FROM watch_history WHERE profileId = :profileId")
    suspend fun clearHistory(profileId: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE profileId = :profileId ORDER BY addedAt DESC")
    fun observeBookmarks(profileId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE profileId = :profileId AND mediaId = :mediaId)")
    suspend fun isBookmarked(profileId: Long, mediaId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE profileId = :profileId AND mediaId = :mediaId")
    suspend fun removeBookmark(profileId: Long, mediaId: String)
}

@Dao
interface CustomRepoDao {
    @Query("SELECT * FROM custom_repos ORDER BY lastSyncedAt DESC")
    fun observeRepos(): Flow<List<CustomRepoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRepo(repo: CustomRepoEntity)

    @Query("UPDATE custom_repos SET isEnabled = :enabled WHERE id = :repoId")
    suspend fun setRepoEnabled(repoId: String, enabled: Boolean)

    @Query("DELETE FROM custom_repos WHERE id = :repoId")
    suspend fun deleteRepo(repoId: String)
}
