package com.example.data.local

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorite_calculators")
data class FavoriteCalculatorEntity(
    @PrimaryKey val calculatorId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent_calculators")
data class RecentCalculatorEntity(
    @PrimaryKey val calculatorId: String,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val calculatorId: String,
    val mode: String,
    val unitCode: String,
    val materialId: String,
    val customDensity: String,
    val titleEn: String,
    val titleUr: String,
    val inputSummaryText: String,
    val primaryResultText: String,
    val inputsEncoded: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "measurement_entries")
data class MeasurementEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val operator: String, // "+", "-", "*", "/"
    val rawLabel: String,
    val valueMm: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface FlatPatternDao {
    @Query("SELECT * FROM favorite_calculators ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteCalculatorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(item: FavoriteCalculatorEntity)

    @Query("DELETE FROM favorite_calculators WHERE calculatorId = :id")
    suspend fun removeFavorite(id: String)

    @Query("SELECT * FROM recent_calculators ORDER BY lastOpenedAt DESC LIMIT 8")
    fun observeRecents(): Flow<List<RecentCalculatorEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecent(item: RecentCalculatorEntity)

    @Query("SELECT * FROM calculation_history ORDER BY timestamp DESC")
    fun observeHistory(): Flow<List<CalculationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: CalculationHistoryEntity)

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM calculation_history")
    suspend fun clearHistory()

    @Query("SELECT * FROM measurement_entries ORDER BY timestamp ASC")
    fun observeMeasurements(): Flow<List<MeasurementEntryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(item: MeasurementEntryEntity)

    @Update
    suspend fun updateMeasurement(item: MeasurementEntryEntity)

    @Query("DELETE FROM measurement_entries WHERE id = :id")
    suspend fun deleteMeasurement(id: Long)

    @Query("DELETE FROM measurement_entries")
    suspend fun clearMeasurements()
}

@Database(
    entities = [
        FavoriteCalculatorEntity::class,
        RecentCalculatorEntity::class,
        CalculationHistoryEntity::class,
        MeasurementEntryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun flatPatternDao(): FlatPatternDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "flat_pattern_pro.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
