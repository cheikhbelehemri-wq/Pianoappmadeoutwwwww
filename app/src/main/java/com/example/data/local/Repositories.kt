package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.example.domain.model.Song
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "piano_coach_prefs")

data class AudioAndUiSettings(
    val isDarkTheme: Boolean = true,
    val showNoteLabels: Boolean = true,
    val noiseGateDb: Float = -46f,
    val confidenceThreshold: Float = 0.78f,
    val centsTolerance: Float = 38f,
    val keyWidthScale: Float = 1.0f,
    val language: AppLanguage = AppLanguage.AR,
    val hasLoadedFromStore: Boolean = false,
    val hasCompletedLanguageSetup: Boolean = false,
    val hasSeenLibraryTour: Boolean = false,
    val hasSeenPracticeTour: Boolean = false
)

class SongRepository(private val songDao: SongDao) {
    private val seedMutex = Mutex()

    val songs: Flow<List<Song>> = songDao.observeAllSongs().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun ensurePresetsSeeded() {
        seedMutex.withLock {
            if (songDao.getSongCount() == 0) {
                songDao.insertAll(PresetSongs.createDefaults().map { SongEntity.fromDomain(it) })
            }
        }
    }

    suspend fun saveSong(song: Song): Long =
        songDao.upsertSong(SongEntity.fromDomain(song))

    suspend fun importSongs(songs: List<Song>) {
        songDao.insertAll(songs.map { SongEntity.fromDomain(it.copy(id = 0L, isPreset = false)) })
    }

    suspend fun updateBestScore(songId: Long, scorePercent: Int) {
        songDao.updateBestScore(songId, scorePercent.coerceIn(0, 100))
    }

    suspend fun updateFavorite(songId: Long, isFavorite: Boolean) {
        songDao.updateFavorite(songId, isFavorite)
    }

    suspend fun deleteSong(id: Long) {
        songDao.deleteSongById(id)
    }
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val SHOW_NOTE_LABELS = booleanPreferencesKey("show_note_labels")
        val NOISE_GATE_DB = floatPreferencesKey("noise_gate_db")
        val CONFIDENCE_THRESHOLD = floatPreferencesKey("confidence_threshold")
        val CENTS_TOLERANCE = floatPreferencesKey("cents_tolerance")
        val KEY_WIDTH_SCALE = floatPreferencesKey("key_width_scale")
        val LANGUAGE_CODE = androidx.datastore.preferences.core.stringPreferencesKey("language_code")
        val HAS_COMPLETED_LANGUAGE_SETUP = booleanPreferencesKey("has_completed_language_setup")
        val HAS_SEEN_LIBRARY_TOUR = booleanPreferencesKey("has_seen_library_tour")
        val HAS_SEEN_PRACTICE_TOUR = booleanPreferencesKey("has_seen_practice_tour")
    }

    val settings: Flow<AudioAndUiSettings> = context.dataStore.data.map { prefs ->
        AudioAndUiSettings(
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            showNoteLabels = prefs[Keys.SHOW_NOTE_LABELS] ?: true,
            noiseGateDb = prefs[Keys.NOISE_GATE_DB] ?: -46f,
            confidenceThreshold = prefs[Keys.CONFIDENCE_THRESHOLD] ?: 0.78f,
            centsTolerance = prefs[Keys.CENTS_TOLERANCE] ?: 38f,
            keyWidthScale = prefs[Keys.KEY_WIDTH_SCALE] ?: 1.0f,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
            hasLoadedFromStore = true,
            hasCompletedLanguageSetup = prefs[Keys.HAS_COMPLETED_LANGUAGE_SETUP] ?: false,
            hasSeenLibraryTour = prefs[Keys.HAS_SEEN_LIBRARY_TOUR] ?: false,
            hasSeenPracticeTour = prefs[Keys.HAS_SEEN_PRACTICE_TOUR] ?: false
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_THEME] = enabled }
    }

    suspend fun setShowNoteLabels(show: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_NOTE_LABELS] = show }
    }

    suspend fun setKeyWidthScale(scale: Float) {
        context.dataStore.edit { it[Keys.KEY_WIDTH_SCALE] = scale.coerceIn(0.65f, 1.65f) }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun completeLanguageSetup() {
        context.dataStore.edit { it[Keys.HAS_COMPLETED_LANGUAGE_SETUP] = true }
    }

    suspend fun setLibraryTourSeen(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_LIBRARY_TOUR] = seen }
    }

    suspend fun setPracticeTourSeen(seen: Boolean) {
        context.dataStore.edit { it[Keys.HAS_SEEN_PRACTICE_TOUR] = seen }
    }

    suspend fun updateAudioSettings(
        noiseGateDb: Float? = null,
        confidenceThreshold: Float? = null,
        centsTolerance: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            noiseGateDb?.let { prefs[Keys.NOISE_GATE_DB] = it }
            confidenceThreshold?.let { prefs[Keys.CONFIDENCE_THRESHOLD] = it }
            centsTolerance?.let { prefs[Keys.CENTS_TOLERANCE] = it }
        }
    }
}

object AppContainer {
    @Volatile
    private var database: AppDatabase? = null

    fun getDatabase(context: Context): AppDatabase {
        return database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "piano_coach_db"
            )
                .addMigrations(AppDatabase.MIGRATION_1_2)
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                .also { database = it }
        }
    }
}
