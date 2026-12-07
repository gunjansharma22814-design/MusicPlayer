package com.example.musicplayer.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "play_history")
data class PlayHistory(
    @PrimaryKey val songId: Long,
    val title: String,
    val artist: String?,
    val uri: String,
    val lastPlayedAt: Long,   // epoch millis, formatted in UI
    val playCount: Int
)

@Dao
abstract class HistoryDao {
    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC")
    abstract fun observe(): Flow<List<PlayHistory>>

    @Query("UPDATE play_history SET playCount = playCount + 1, lastPlayedAt = :now WHERE songId = :id")
    protected abstract suspend fun increment(id: Long, now: Long): Int

    @Insert protected abstract suspend fun insert(h: PlayHistory)

    @Transaction
    open suspend fun record(h: PlayHistory) {
        if (increment(h.songId, h.lastPlayedAt) == 0) insert(h)
    }
}

@Database(entities = [PlayHistory::class], version = 1, exportSchema = false)
abstract class HistoryDb : RoomDatabase() {
    abstract fun dao(): HistoryDao
    companion object {
        @Volatile private var inst: HistoryDb? = null
        fun get(c: Context) = inst ?: synchronized(this) {
            inst ?: Room.databaseBuilder(c.applicationContext, HistoryDb::class.java, "history.db").build().also { inst = it }
        }
    }
}
