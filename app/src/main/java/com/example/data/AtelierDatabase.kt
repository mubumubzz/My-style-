package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Entity(tableName = "atelier_state")
data class AtelierStateEntity(
    @PrimaryKey val id: Int = 1,
    val jsonPayload: String,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Dao
interface AtelierDao {
    @Query("SELECT * FROM atelier_state WHERE id = 1")
    fun observeState(): Flow<AtelierStateEntity?>

    @Query("SELECT * FROM atelier_state WHERE id = 1")
    suspend fun getStateOnce(): AtelierStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(entity: AtelierStateEntity)
}

@Database(entities = [AtelierStateEntity::class], version = 1, exportSchema = false)
abstract class AtelierRoomDatabase : RoomDatabase() {
    abstract fun atelierDao(): AtelierDao

    companion object {
        @Volatile
        private var INSTANCE: AtelierRoomDatabase? = null

        fun getInstance(context: Context): AtelierRoomDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AtelierRoomDatabase::class.java,
                    "mystyle_atelier.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}

class AtelierRepository(private val dao: AtelierDao) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(AtelierDatabase::class.java)

    val databaseFlow: Flow<AtelierDatabase> = dao.observeState().map { entity ->
        if (entity == null) {
            createSeedDatabase()
        } else {
            runCatching { adapter.fromJson(entity.jsonPayload) }.getOrNull() ?: createSeedDatabase()
        }
    }

    suspend fun ensureSeeded(): AtelierDatabase = withContext(Dispatchers.IO) {
        val existing = dao.getStateOnce()
        if (existing != null) {
            val parsed = runCatching { adapter.fromJson(existing.jsonPayload) }.getOrNull()
            if (parsed != null) return@withContext parsed
        }
        val seed = createSeedDatabase()
        save(seed)
        seed
    }

    suspend fun save(db: AtelierDatabase) = withContext(Dispatchers.IO) {
        val json = adapter.toJson(db)
        dao.upsertState(AtelierStateEntity(id = 1, jsonPayload = json, updatedAtMillis = System.currentTimeMillis()))
    }

    fun exportJson(db: AtelierDatabase): String = adapter.indent("  ").toJson(db)

    fun importJson(json: String): AtelierDatabase? =
        runCatching { adapter.fromJson(json) }.getOrNull()
}
