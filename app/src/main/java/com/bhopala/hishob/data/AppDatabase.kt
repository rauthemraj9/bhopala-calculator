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

@Database(
    entities = [CropBatch::class, LedgerEntry::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cropBatchDao(): CropBatchDao
    abstract fun ledgerDao(): LedgerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "bhopala_hishob.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
