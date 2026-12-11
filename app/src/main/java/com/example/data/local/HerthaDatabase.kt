package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class HerthaTypeConverters {
    @TypeConverter
    fun fromProviderType(value: ProviderType): String = value.name

    @TypeConverter
    fun toProviderType(value: String): ProviderType =
        runCatching { ProviderType.valueOf(value) }.getOrDefault(ProviderType.M3U)

    @TypeConverter
    fun fromContentType(value: ContentType): String = value.name

    @TypeConverter
    fun toContentType(value: String): ContentType =
        runCatching { ContentType.valueOf(value) }.getOrDefault(ContentType.LIVE)

    @TypeConverter
    fun fromRecordingStatus(value: RecordingStatus): String = value.name

    @TypeConverter
    fun toRecordingStatus(value: String): RecordingStatus =
        runCatching { RecordingStatus.valueOf(value) }.getOrDefault(RecordingStatus.SCHEDULED)
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE user_profiles ADD COLUMN avatarKey TEXT NOT NULL DEFAULT 'bear'")
    }
}

private val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE user_profiles ADD COLUMN defaultLanguage TEXT NOT NULL DEFAULT 'Alle'")
    }
}

private val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `profile_favorites` (`profileId` INTEGER NOT NULL, `channelId` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `channelId`))")
        db.execSQL("CREATE TABLE IF NOT EXISTS `profile_watch_progress` (`profileId` INTEGER NOT NULL, `channelId` INTEGER NOT NULL, `resumePositionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `lastWatchedMillis` INTEGER NOT NULL, PRIMARY KEY(`profileId`, `channelId`))")
        // Existing global favorites/progress become every profile's starting point.
        db.execSQL("INSERT OR IGNORE INTO `profile_favorites` (`profileId`, `channelId`) SELECT `user_profiles`.`id`, `channels`.`id` FROM `user_profiles`, `channels` WHERE `channels`.`isFavorite` = 1")
        db.execSQL("INSERT OR IGNORE INTO `profile_watch_progress` (`profileId`, `channelId`, `resumePositionMs`, `durationMs`, `lastWatchedMillis`) SELECT `user_profiles`.`id`, `channels`.`id`, `channels`.`resumePositionMs`, `channels`.`durationMs`, `channels`.`lastWatchedMillis` FROM `user_profiles`, `channels` WHERE `channels`.`lastWatchedMillis` > 0")
    }
}

private val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Indexes for the frequent contentType/favorite/provider queries on large IPTV lists (Fire TV sticks).
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_channels_contentType_isFavorite` ON `channels` (`contentType`, `isFavorite`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_channels_contentType_addedAtMillis` ON `channels` (`contentType`, `addedAtMillis`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_channels_providerId` ON `channels` (`providerId`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_channels_lastWatchedMillis` ON `channels` (`lastWatchedMillis`)")
    }
}

@Database(
    entities = [
        UserProfileEntity::class,
        IptvProviderEntity::class,
        ChannelEntity::class,
        EpgProgramEntity::class,
        RecordingEntity::class,
        ProfileFavoriteEntity::class,
        ProfileWatchProgressEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(HerthaTypeConverters::class)
abstract class HerthaDatabase : RoomDatabase() {
    abstract fun dao(): HerthaDao

    companion object {
        @Volatile
        private var INSTANCE: HerthaDatabase? = null

        fun getInstance(context: Context): HerthaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HerthaDatabase::class.java,
                    "hertha_one_db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
