package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ProviderType {
    M3U,
    XTREAM,
    STALKER,
    STARTER
}

enum class ContentType {
    LIVE,
    MOVIE,
    SERIES
}

enum class RecordingStatus {
    SCHEDULED,
    RECORDING,
    COMPLETED,
    FAILED
}

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val avatarColorHex: Long = 0xFF005CA9,
    val avatarKey: String = "bear",
    val pinCode: String = "",
    val defaultLanguage: String = "Alle",
    val isActive: Boolean = false,
    val useTextureView: Boolean = true,
    val autoLaunchAdGuard: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "iptv_providers")
data class IptvProviderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: ProviderType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val epgUrl: String = "",
    val lastSyncMillis: Long = 0L,
    val channelCount: Int = 0,
    val vodCount: Int = 0,
    val seriesCount: Int = 0,
    val isEnabled: Boolean = true
)

@Entity(
    tableName = "channels",
    indices = [
        Index(value = ["contentType", "isFavorite"]),
        Index(value = ["contentType", "addedAtMillis"]),
        Index(value = ["providerId"]),
        Index(value = ["lastWatchedMillis"])
    ]
)
data class ChannelEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val providerId: Long,
    val streamId: String = "",
    val name: String,
    val groupTitle: String,
    val logoUrl: String = "",
    val streamUrl: String,
    val epgChannelId: String = "",
    val contentType: ContentType = ContentType.LIVE,
    val seriesName: String = "",
    val seasonNumber: Int = 0,
    val episodeNumber: Int = 0,
    val plot: String = "",
    val rating: String = "",
    val releaseYear: String = "",
    val imdbId: String = "",
    val imdbRating: String = "",
    val addedAtMillis: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false,
    val isAdultLocked: Boolean = false,
    val lastWatchedMillis: Long = 0L,
    val resumePositionMs: Long = 0L,
    val durationMs: Long = 0L
)

@Entity(tableName = "epg_programs")
data class EpgProgramEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epgChannelId: String,
    val title: String,
    val description: String = "",
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val category: String = ""
)

@Entity(tableName = "recordings")
data class RecordingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val channelName: String,
    val programTitle: String,
    val streamUrl: String,
    val filePath: String = "",
    val status: RecordingStatus = RecordingStatus.SCHEDULED,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val fileSizeBytes: Long = 0L
)

@Entity(tableName = "profile_favorites", primaryKeys = ["profileId", "channelId"])
data class ProfileFavoriteEntity(
    val profileId: Long,
    val channelId: Long
)

@Entity(tableName = "profile_watch_progress", primaryKeys = ["profileId", "channelId"])
data class ProfileWatchProgressEntity(
    val profileId: Long,
    val channelId: Long,
    val resumePositionMs: Long = 0,
    val durationMs: Long = 0,
    val lastWatchedMillis: Long = 0
)
