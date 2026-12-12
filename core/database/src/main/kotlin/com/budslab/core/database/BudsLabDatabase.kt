package com.budslab.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Singleton

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val isBuiltIn: Boolean,
    val description: String,
    val profileJson: String,
    val createdAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(tableName = "calibrations")
data class CalibrationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val createdAtEpochMs: Long,
    val payloadJson: String
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val trackIdsJson: String
)

@Entity(tableName = "recent_tracks")
data class RecentTrackEntity(
    @PrimaryKey val trackId: Long,
    val playedAtEpochMs: Long
)

@Dao
interface PresetDao {
    @Query("SELECT * FROM presets ORDER BY isBuiltIn DESC, updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<PresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<PresetEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PresetEntity)

    @Query("DELETE FROM presets WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)

    @Query("SELECT COUNT(*) FROM presets")
    suspend fun count(): Int
}

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibrations ORDER BY createdAtEpochMs DESC")
    fun observeAll(): Flow<List<CalibrationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CalibrationEntity)

    @Query("DELETE FROM calibrations WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY name ASC")
    fun observeAll(): Flow<List<PlaylistEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: PlaylistEntity)
}

@Dao
interface RecentTrackDao {
    @Query("SELECT * FROM recent_tracks ORDER BY playedAtEpochMs DESC LIMIT 25")
    fun observeRecent(): Flow<List<RecentTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: RecentTrackEntity)
}

@Database(
    entities = [PresetEntity::class, CalibrationEntity::class, PlaylistEntity::class, RecentTrackEntity::class],
    version = 1,
    exportSchema = false
)
abstract class BudsLabDatabase : RoomDatabase() {
    abstract fun presetDao(): PresetDao
    abstract fun calibrationDao(): CalibrationDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun recentTrackDao(): RecentTrackDao
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BudsLabDatabase =
        Room.databaseBuilder(context, BudsLabDatabase::class.java, "buds_lab.db")
            .fallbackToDestructiveMigration()
            .build()

    @Provides fun providePresetDao(db: BudsLabDatabase): PresetDao = db.presetDao()
    @Provides fun provideCalibrationDao(db: BudsLabDatabase): CalibrationDao = db.calibrationDao()
    @Provides fun providePlaylistDao(db: BudsLabDatabase): PlaylistDao = db.playlistDao()
    @Provides fun provideRecentTrackDao(db: BudsLabDatabase): RecentTrackDao = db.recentTrackDao()
}
