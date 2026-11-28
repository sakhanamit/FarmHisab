package com.farm.hisab

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// 1. Table for Workers (Permanent & Temporary)
@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String = "",
    val type: String,        // "PERMANENT" or "TEMPORARY"
    val rate: Double,        // Monthly salary (e.g., 12000.0) OR Daily wage (e.g., 450.0)
    val isActive: Boolean = true
)

// 2. Table for Daily Attendance & Cash Advances
@Entity(
    tableName = "daily_logs",
    primaryKeys = ["date", "workerId"]
)
data class DailyLog(
    val date: String,        // Format: "YYYY-MM-DD"
    val workerId: Int,
    val attendance: Double,  // 1.0 = Full Day (P), 0.5 = Half Day (½), 0.0 = Absent (A)
    val advancePaid: Double = 0.0, // Cash advance given on that day (₹)
    val overtimeHours: Double = 0.0,
    val notes: String = ""
)

// 3. Database Queries (DAO)
@Dao
interface FarmDao {
    @Query("SELECT * FROM workers WHERE isActive = 1 ORDER BY id DESC")
    fun getAllActiveWorkers(): Flow<List<Worker>>

    @Query("SELECT * FROM workers ORDER BY id ASC")
    fun getAllWorkers(): Flow<List<Worker>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveWorker(worker: Worker): Long

    @Update
    fun updateWorker(worker: Worker)

    @Delete
    fun deleteWorker(worker: Worker)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveLog(log: DailyLog)

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getLogsForDate(date: String): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date LIKE :yearMonth || '%'")
    fun getLogsForMonth(yearMonth: String): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE substr(date, 1, 7) IN (:yearMonths)")
    fun getLogsForMonths(yearMonths: List<String>): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE workerId = :workerId AND date LIKE :yearMonth || '%' ORDER BY date ASC")
    fun getLogsForWorkerInMonth(workerId: Int, yearMonth: String): Flow<List<DailyLog>>
}

// 4. Room Database Instance
@Database(entities = [Worker::class, DailyLog::class], version = 3, exportSchema = false)
abstract class FarmDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao

    companion object {
        @Volatile
        private var INSTANCE: FarmDatabase? = null

        fun getDatabase(context: Context): FarmDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FarmDatabase::class.java,
                    "farm_hisab_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}