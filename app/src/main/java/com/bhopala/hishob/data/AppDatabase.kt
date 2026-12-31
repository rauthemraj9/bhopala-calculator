package com.bhopala.hishob.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface CropBatchDao {
    @Query("SELECT * FROM crop_batches ORDER BY status ASC, createdAt DESC")
    fun observeAll(): Flow<List<CropBatch>>

    @Query("SELECT * FROM crop_batches ORDER BY status ASC, createdAt DESC")
    suspend fun getAll(): List<CropBatch>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(batch: CropBatch)

    @Update
    suspend fun update(batch: CropBatch)

    @Delete
    suspend fun delete(batch: CropBatch)

    @Query("DELETE FROM crop_batches")
    suspend fun clearAll()
}

@Dao
interface LedgerDao {
    @Query("SELECT * FROM ledger_entries ORDER BY date DESC, createdAt DESC")
    fun observeAll(): Flow<List<LedgerEntry>>

    @Query("SELECT * FROM ledger_entries ORDER BY date DESC, createdAt DESC")
    suspend fun getAll(): List<LedgerEntry>

    @Query("SELECT * FROM ledger_entries WHERE date = :date ORDER BY createdAt DESC")
    fun observeByDate(date: String): Flow<List<LedgerEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: LedgerEntry)

    @Update
    suspend fun update(entry: LedgerEntry)

    @Delete
    suspend fun delete(entry: LedgerEntry)

    @Query("DELETE FROM ledger_entries")
    suspend fun clearAll()
}

@Dao
interface LilavHistoryDao {
    @Query("SELECT * FROM lilav_history ORDER BY createdAt DESC LIMIT 100")
    fun observeAll(): Flow<List<LilavSlipRecord>>

    @Query("SELECT * FROM lilav_history ORDER BY createdAt DESC")
    suspend fun getAll(): List<LilavSlipRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: LilavSlipRecord)

    @Delete
    suspend fun delete(record: LilavSlipRecord)

    @Query("DELETE FROM lilav_history")
    suspend fun clearAll()
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE ledger_entries ADD COLUMN hamaliAmount REAL")
        db.execSQL("ALTER TABLE ledger_entries ADD COLUMN dalaliAmount REAL")
        db.execSQL("ALTER TABLE ledger_entries ADD COLUMN bhadaAmount REAL")
        db.execSQL("ALTER TABLE ledger_entries ADD COLUMN grossAmount REAL")
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `lilav_history` (
                `id` TEXT NOT NULL,
                `date` TEXT NOT NULL,
                `calcVersion` TEXT NOT NULL,
                `totalCrates` INTEGER NOT NULL,
                `grossTotal` REAL NOT NULL,
                `hamaliTotal` REAL NOT NULL,
                `dalaliTotal` REAL NOT NULL,
                `bhadaTotal` REAL NOT NULL,
                `netTotal` REAL NOT NULL,
                `summaryText` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
    }
}

@Database(
    entities = [CropBatch::class, LedgerEntry::class, LilavSlipRecord::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cropBatchDao(): CropBatchDao
    abstract fun ledgerDao(): LedgerDao
    abstract fun lilavHistoryDao(): LilavHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bhopala_hishob.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
