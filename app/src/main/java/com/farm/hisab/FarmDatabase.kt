package com.farm.hisab

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

// 1. Workers (Permanent & Temporary)
@Entity(tableName = "workers")
data class Worker(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String = "",
    val type: String,        // "PERMANENT" or "TEMPORARY"
    val rate: Double,        // Monthly salary OR Daily wage
    val isActive: Boolean = true,
    @ColumnInfo(name = "joining_date") val joiningDate: String = ""
)

// 2. Daily Attendance & Cash Advances
@Entity(
    tableName = "daily_logs",
    primaryKeys = ["date", "workerId"],
    indices = [Index(value = ["workerId", "date"])]
)
data class DailyLog(
    val date: String,        // Format: "YYYY-MM-DD"
    val workerId: Int,
    val attendance: Double,  // 1.0 = Full Day (P), 0.5 = Half Day (½), 0.0 = Absent (A)
    val advancePaid: Double = 0.0,
    val overtimeHours: Double = 0.0,
    val notes: String = "",
    @ColumnInfo(name = "farm_id") val farmId: Int? = null,
    @ColumnInfo(name = "activity_type") val activityType: String = "",
    @ColumnInfo(name = "linked_tx_id") val linkedTxId: Long? = null
)

// 3. Multiple Farms / Khet
@Entity(tableName = "farm_plots")
data class FarmPlot(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val area: String = "",
    val location: String = "",
    val tenure: String = "Owned",
    val sharePercent: Int = 100
)

// 4. Crop & Season Records (with Archive flag)
@Entity(tableName = "crop_seasons")
data class CropSeason(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val cropName: String,
    val seasonName: String,
    val farmId: Int? = null,
    val sowingDate: String = "",
    val harvestDate: String = "",
    val isArchived: Boolean = false,
    val yieldQuintals: Double = 0.0,
    @ColumnInfo(name = "field_scouted_flag") val fieldScoutedFlag: Boolean = false
)

// 5. Custom & Default Expense Categories
@Entity(tableName = "expense_categories")
data class ExpenseCategory(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val isCustom: Boolean = false
)

// 6. Farmer Khata & Party Accounts (Buyers, Vyapari, Vendors, Transporters, Shopkeepers)
@Entity(tableName = "parties")
data class Party(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String = "",
    val role: String = "BUYER", // BUYER, VYAPARI, VENDOR, TRANSPORTER, SHOPKEEPER, OTHER
    val notes: String = ""
)

// 7. Daily Farm Hisab (Income & Expenses with Quantity*Rate, Payment Status, Due Date, Bill Attachment)
@Entity(
    tableName = "farm_transactions",
    indices = [
        Index(value = ["date"]),
        Index(value = ["cropSeasonId"]),
        Index(value = ["partyId"]),
        Index(value = ["farmId"])
    ]
)
data class FarmTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,           // "YYYY-MM-DD"
    val type: String,           // "INCOME" or "EXPENSE"
    val farmId: Int? = null,
    val cropSeasonId: Int? = null,
    val partyId: Int? = null,
    val category: String,
    val quantity: Double? = null,
    val rate: Double? = null,
    val totalAmount: Double,
    val paidAmount: Double,
    val paymentStatus: String,  // "PAID", "PART_PAID", "PENDING"
    val dueDate: String = "",
    val notes: String = "",
    val attachmentPath: String = ""
)

// 8. Farm Activities (Sowing, Spraying, Irrigation, Fertilizing, Harvesting, Other)
@Entity(
    tableName = "farm_activities",
    indices = [Index(value = ["cropSeasonId", "date"])]
)
data class FarmActivity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val date: String,
    val cropSeasonId: Int,
    val activityType: String,
    val cost: Double = 0.0,
    val notes: String = ""
)

// 9. Contract Farming (Separate from regular farm accounts)
@Entity(tableName = "contracts")
data class Contract(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val buyerOrCompany: String,
    val cropName: String,
    val agreedRate: Double,
    val unit: String = "Quintal",
    val totalAgreedQty: Double = 0.0,
    val startDate: String = "",
    val notes: String = "",
    val isClosed: Boolean = false
)

// 10. Contract Deliveries & Payments Received
@Entity(
    tableName = "contract_deliveries",
    indices = [Index(value = ["contractId", "date"])]
)
data class ContractDelivery(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val contractId: Int,
    val date: String,
    val quantity: Double,
    val amount: Double,
    val receivedAmount: Double = 0.0,
    val notes: String = ""
)

// 11. Group Attendance / Gang Leader Labour Entries (Dec 2026 spec)
@Entity(
    tableName = "group_labour_entries",
    indices = [
        Index(value = ["date"]),
        Index(value = ["farm_id"]),
        Index(value = ["group_leader_name"])
    ]
)
data class GroupLabourEntry(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    @ColumnInfo(name = "date") val date: String,                    // ISO YYYY-MM-DD
    @ColumnInfo(name = "group_leader_name") val groupLeaderName: String,
    @ColumnInfo(name = "headcount") val headcount: Int,               // >= 1
    @ColumnInfo(name = "activity_type") val activityType: String,     // 7 core phases or custom
    @ColumnInfo(name = "total_daily_wage") val totalDailyWage: Double,// >= 0.0
    @ColumnInfo(name = "farm_id") val farmId: Int,                    // Required farm_plots reference
    @ColumnInfo(name = "notes") val notes: String = "",
    @ColumnInfo(name = "linked_tx_id") val linkedTxId: Long? = null   // Synced farm_transactions row
)

@Dao
interface FarmDao {
    // Workers & DailyLogs
    @Query("SELECT * FROM workers WHERE isActive = 1 ORDER BY id DESC")
    fun getAllActiveWorkers(): Flow<List<Worker>>

    @Query("SELECT * FROM workers ORDER BY id ASC")
    fun getAllWorkers(): Flow<List<Worker>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveWorker(worker: Worker): Long

    @Update
    fun updateWorker(worker: Worker)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveLog(log: DailyLog)

    @Query("SELECT * FROM daily_logs")
    fun getAllLogs(): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date = :date")
    fun getLogsForDate(date: String): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date LIKE :yearMonth || '%'")
    fun getLogsForMonth(yearMonth: String): Flow<List<DailyLog>>

    @Query("SELECT * FROM daily_logs WHERE date = :date AND workerId = :workerId LIMIT 1")
    fun getLogForDateAndWorker(date: String, workerId: Int): DailyLog?

    @Query("DELETE FROM daily_logs WHERE date = :date AND workerId = :workerId")
    fun deleteLog(date: String, workerId: Int)

    @Query("SELECT * FROM daily_logs WHERE substr(date, 1, 7) IN (:yearMonths)")
    fun getLogsForMonths(yearMonths: List<String>): Flow<List<DailyLog>>

    // Farms / Khet
    @Query("SELECT * FROM farm_plots ORDER BY id ASC")
    fun getAllFarms(): Flow<List<FarmPlot>>

    @Query("SELECT * FROM farm_plots ORDER BY id ASC")
    fun getAllFarmsSync(): List<FarmPlot>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveFarm(farm: FarmPlot): Long

    @Delete
    fun deleteFarm(farm: FarmPlot)

    // Crop Seasons
    @Query("SELECT * FROM crop_seasons ORDER BY isArchived ASC, id DESC")
    fun getAllCropSeasons(): Flow<List<CropSeason>>

    @Query("SELECT * FROM crop_seasons WHERE isArchived = 0 ORDER BY id DESC")
    fun getActiveCropSeasonsSync(): List<CropSeason>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveCropSeason(crop: CropSeason): Long

    @Update
    fun updateCropSeason(crop: CropSeason)

    @Delete
    fun deleteCropSeason(crop: CropSeason)

    @Query("UPDATE crop_seasons SET field_scouted_flag = :scouted WHERE id = :cropId")
    fun updateFieldScoutedFlag(cropId: Int, scouted: Boolean)

    // Expense Categories
    @Query("SELECT * FROM expense_categories ORDER BY isCustom ASC, id ASC")
    fun getAllCategories(): Flow<List<ExpenseCategory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveCategory(category: ExpenseCategory): Long

    // Parties / Khata
    @Query("SELECT * FROM parties ORDER BY name ASC")
    fun getAllParties(): Flow<List<Party>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveParty(party: Party): Long

    @Delete
    fun deleteParty(party: Party)

    // Farm Transactions
    @Query("SELECT * FROM farm_transactions ORDER BY date DESC, id DESC")
    fun getAllTransactions(): Flow<List<FarmTransaction>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveTransaction(tx: FarmTransaction): Long

    @Update
    fun updateTransaction(tx: FarmTransaction)

    @Delete
    fun deleteTransaction(tx: FarmTransaction)

    // Farm Activities
    @Query("SELECT * FROM farm_activities ORDER BY date DESC, id DESC")
    fun getAllActivities(): Flow<List<FarmActivity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveActivity(activity: FarmActivity): Long

    @Delete
    fun deleteActivity(activity: FarmActivity)

    // Contract Farming
    @Query("SELECT * FROM contracts ORDER BY isClosed ASC, id DESC")
    fun getAllContracts(): Flow<List<Contract>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveContract(contract: Contract): Long

    @Update
    fun updateContract(contract: Contract)

    @Query("SELECT * FROM contract_deliveries ORDER BY date DESC, id DESC")
    fun getAllContractDeliveries(): Flow<List<ContractDelivery>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveContractDelivery(delivery: ContractDelivery): Long

    // Group Attendance / Gang Leader Entries
    @Query("SELECT * FROM group_labour_entries ORDER BY date DESC, id DESC")
    fun getAllGroupLabourEntries(): Flow<List<GroupLabourEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun saveGroupLabourEntry(entry: GroupLabourEntry): Long

    @Delete
    fun deleteGroupLabourEntry(entry: GroupLabourEntry)

    @Query("DELETE FROM farm_transactions WHERE id = :id")
    fun deleteTransactionById(id: Int)
}

@Database(
    entities = [
        Worker::class,
        DailyLog::class,
        FarmPlot::class,
        CropSeason::class,
        ExpenseCategory::class,
        Party::class,
        FarmTransaction::class,
        FarmActivity::class,
        Contract::class,
        ContractDelivery::class,
        GroupLabourEntry::class
    ],
    version = FarmDatabase.DATABASE_VERSION,
    exportSchema = false
)
abstract class FarmDatabase : RoomDatabase() {
    abstract fun farmDao(): FarmDao

    companion object {
        const val DATABASE_VERSION = 11

        @Volatile
        private var INSTANCE: FarmDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `farm_plots` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `area` TEXT NOT NULL, `location` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `crop_seasons` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cropName` TEXT NOT NULL, `seasonName` TEXT NOT NULL, `farmId` INTEGER, `sowingDate` TEXT NOT NULL, `harvestDate` TEXT NOT NULL, `isArchived` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `expense_categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isCustom` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `parties` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `phone` TEXT NOT NULL, `role` TEXT NOT NULL, `notes` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `farm_transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `type` TEXT NOT NULL, `farmId` INTEGER, `cropSeasonId` INTEGER, `partyId` INTEGER, `category` TEXT NOT NULL, `quantity` REAL, `rate` REAL, `totalAmount` REAL NOT NULL, `paidAmount` REAL NOT NULL, `paymentStatus` TEXT NOT NULL, `dueDate` TEXT NOT NULL, `notes` TEXT NOT NULL, `attachmentPath` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `farm_activities` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `date` TEXT NOT NULL, `cropSeasonId` INTEGER NOT NULL, `activityType` TEXT NOT NULL, `cost` REAL NOT NULL, `notes` TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contracts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `buyerOrCompany` TEXT NOT NULL, `cropName` TEXT NOT NULL, `agreedRate` REAL NOT NULL, `unit` TEXT NOT NULL, `totalAgreedQty` REAL NOT NULL, `startDate` TEXT NOT NULL, `notes` TEXT NOT NULL, `isClosed` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `contract_deliveries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `contractId` INTEGER NOT NULL, `date` TEXT NOT NULL, `quantity` REAL NOT NULL, `amount` REAL NOT NULL, `receivedAmount` REAL NOT NULL, `notes` TEXT NOT NULL)"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_logs_workerId_date` ON `daily_logs` (`workerId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farm_transactions_date` ON `farm_transactions` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farm_transactions_cropSeasonId` ON `farm_transactions` (`cropSeasonId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farm_transactions_partyId` ON `farm_transactions` (`partyId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farm_transactions_farmId` ON `farm_transactions` (`farmId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_farm_activities_cropSeasonId_date` ON `farm_activities` (`cropSeasonId`, `date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_contract_deliveries_contractId_date` ON `contract_deliveries` (`contractId`, `date`)")
            }
        }

        private fun addColumnIfMissing(
            db: SupportSQLiteDatabase,
            table: String,
            column: String,
            definition: String
        ) {
            val cursor = db.query("PRAGMA table_info(`$table`)")
            var exists = false
            cursor.use {
                val nameIdx = it.getColumnIndex("name")
                while (it.moveToNext()) {
                    if (nameIdx >= 0 && it.getString(nameIdx).equals(column, ignoreCase = true)) {
                        exists = true
                        break
                    }
                }
            }
            if (!exists) {
                db.execSQL("ALTER TABLE `$table` ADD COLUMN `$column` $definition")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "farm_plots", "tenure", "TEXT NOT NULL DEFAULT 'Owned'")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "farm_plots", "sharePercent", "INTEGER NOT NULL DEFAULT 100")
                addColumnIfMissing(db, "crop_seasons", "yieldQuintals", "REAL NOT NULL DEFAULT 0.0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "crop_seasons", "field_scouted_flag", "INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `group_labour_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `date` TEXT NOT NULL,
                        `group_leader_name` TEXT NOT NULL,
                        `headcount` INTEGER NOT NULL,
                        `activity_type` TEXT NOT NULL,
                        `total_daily_wage` REAL NOT NULL,
                        `farm_id` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `linked_tx_id` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_group_labour_entries_date` ON `group_labour_entries` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_group_labour_entries_farm_id` ON `group_labour_entries` (`farm_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_group_labour_entries_group_leader_name` ON `group_labour_entries` (`group_leader_name`)")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "daily_logs", "farm_id", "INTEGER")
                addColumnIfMissing(db, "daily_logs", "activity_type", "TEXT NOT NULL DEFAULT ''")
                addColumnIfMissing(db, "daily_logs", "linked_tx_id", "INTEGER")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                addColumnIfMissing(db, "workers", "joining_date", "TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getDatabase(context: Context): FarmDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    FarmDatabase::class.java,
                    "farm_hisab_db"
                )
                    .addMigrations(
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
