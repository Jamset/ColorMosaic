package com.jamset.colormosaic

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

@Entity
internal data class Progress(
    @PrimaryKey val id: Int = 1,
    val level: Int,
    val board: String,
    val tray: String,
    val box: String,
    val extraSlots: Int,
    val screws: Int,
    val magnets: Int,
    val sweeps: Int,
    val hammers: Int,
) {
    fun decode() = Mosaic(
        level, board.toColors(), tray.toColors(), box.toColors(),
        extraSlots, screws, magnets, sweeps, hammers,
    )

    private fun String.toColors() = if (isEmpty()) emptyList() else split(',').map(String::toInt)
}

@Dao
internal interface ProgressDao {
    @Query("SELECT * FROM Progress WHERE id = 1")
    suspend fun load(): Progress?

    @Upsert
    suspend fun save(progress: Progress)
}

@Database(entities = [Progress::class], version = 1, exportSchema = false)
internal abstract class MosaicDatabase : RoomDatabase() {
    abstract fun progress(): ProgressDao
}

internal class GameProgress private constructor(application: Application) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val database = Room.databaseBuilder(application, MosaicDatabase::class.java, "mosaic.db").build()
    private val pending = Channel<Mosaic>(Channel.CONFLATED)
    var game by mutableStateOf<Mosaic?>(null)
        private set
    var storageError by mutableStateOf(false)
        private set

    init {
        scope.launch {
            game = try {
                database.progress().load()?.decode() ?: Mosaic.fresh()
            } catch (_: android.database.sqlite.SQLiteException) {
                storageError = true
                Mosaic.fresh()
            }
            for (state in pending) {
                try {
                    database.progress().save(
                        Progress(
                            level = state.level,
                            board = state.board.joinToString(","),
                            tray = state.tray.joinToString(","),
                            box = state.box.joinToString(","),
                            extraSlots = state.extraSlots,
                            screws = state.screws,
                            magnets = state.magnets,
                            sweeps = state.sweeps,
                            hammers = state.hammers,
                        )
                    )
                    storageError = false
                } catch (_: android.database.sqlite.SQLiteException) {
                    storageError = true
                }
            }
        }
    }

    fun update(state: Mosaic) {
        if (state == game) return
        game = state
        pending.trySend(state)
    }

    companion object {
        private var instance: GameProgress? = null

        // Entered from the activity's main thread.
        fun get(application: Application): GameProgress =
            instance ?: GameProgress(application).also { instance = it }
    }
}
