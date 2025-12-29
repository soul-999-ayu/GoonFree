package com.devayu.goonfree.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "resolutions")
data class Resolution(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val question: String,
    val streak: Int = 0,
    val lastCheckInDate: Long = 0
)

@Dao
interface ResolutionDao {
    @Query("SELECT * FROM resolutions")
    fun getAll(): Flow<List<Resolution>>

    @Insert
    suspend fun insert(resolution: Resolution)

    @Update
    suspend fun update(resolution: Resolution)

    @Delete
    suspend fun delete(resolution: Resolution)
}

@Database(entities = [Resolution::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun resolutionDao(): ResolutionDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(context, AppDatabase::class.java, "goonfree.db")
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
        }
    }
}