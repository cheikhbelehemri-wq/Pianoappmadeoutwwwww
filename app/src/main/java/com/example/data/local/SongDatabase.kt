package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Song
import com.example.domain.music.NoteParser
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "songs")
data class SongEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val composer: String,
    val difficulty: String,
    val bpm: Int,
    val sequence: String,
    val isPreset: Boolean,
    val bestScorePercent: Int = 0,
    val isFavorite: Boolean = false,
    val createdAt: Long
) {
    fun toDomain(): Song = Song(
        id = id,
        title = title,
        composer = composer,
        difficulty = DifficultyLevel.fromString(difficulty),
        bpm = bpm,
        steps = NoteParser.parseSequence(sequence).steps,
        isPreset = isPreset,
        bestScorePercent = bestScorePercent,
        isFavorite = isFavorite,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(song: Song): SongEntity = SongEntity(
            id = song.id,
            title = song.title,
            composer = song.composer,
            difficulty = song.difficulty.serializedName,
            bpm = song.bpm,
            sequence = song.toSequenceString(),
            isPreset = song.isPreset,
            bestScorePercent = song.bestScorePercent,
            isFavorite = song.isFavorite,
            createdAt = song.createdAt
        )
    }
}

@Dao
interface SongDao {
    @Query("SELECT * FROM songs ORDER BY isFavorite DESC, isPreset DESC, createdAt DESC")
    fun observeAllSongs(): Flow<List<SongEntity>>

    @Query("SELECT COUNT(*) FROM songs")
    suspend fun getSongCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSong(entity: SongEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<SongEntity>)

    @Query("UPDATE songs SET bestScorePercent = MAX(bestScorePercent, :score) WHERE id = :id")
    suspend fun updateBestScore(id: Long, score: Int)

    @Query("UPDATE songs SET isFavorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Query("DELETE FROM songs WHERE id = :id")
    suspend fun deleteSongById(id: Long)
}

@Database(entities = [SongEntity::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun songDao(): SongDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE songs ADD COLUMN bestScorePercent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE songs ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }
    }
}
