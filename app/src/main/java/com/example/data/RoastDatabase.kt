package com.example.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "roast_history")
data class RoastHistory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val roomType: String,
    val roastLevel: String,
    val voiceName: String,
    val roastText: String,
    val timestamp: Long = System.currentTimeMillis(),
    val imagePath: String? = null
)

@Dao
interface RoastHistoryDao {
    @Query("SELECT * FROM roast_history ORDER BY timestamp DESC")
    fun getAllRoasts(): Flow<List<RoastHistory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoast(roast: RoastHistory)

    @Query("DELETE FROM roast_history WHERE id = :id")
    suspend fun deleteRoastById(id: Int)

    @Query("DELETE FROM roast_history")
    suspend fun clearAllHistory()
}

@Database(entities = [RoastHistory::class], version = 1, exportSchema = false)
abstract class RoastRoomDatabase : RoomDatabase() {
    abstract fun roastHistoryDao(): RoastHistoryDao
}

class RoastRepository(private val roastHistoryDao: RoastHistoryDao) {
    val allRoasts: Flow<List<RoastHistory>> = roastHistoryDao.getAllRoasts()

    suspend fun insert(roast: RoastHistory) {
        roastHistoryDao.insertRoast(roast)
    }

    suspend fun deleteById(id: Int) {
        roastHistoryDao.deleteRoastById(id)
    }

    suspend fun clearAll() {
        roastHistoryDao.clearAllHistory()
    }
}
