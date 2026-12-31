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
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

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
    internal val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    internal val adapter = moshi.adapter(AtelierDatabase::class.java)
    private val prettyAdapter = adapter.indent("  ")

    val databaseFlow: Flow<AtelierDatabase> = dao.observeState().map { entity ->
        if (entity == null) {
            createSeedDatabase()
        } else {
            runCatching { adapter.fromJson(entity.jsonPayload) }.getOrNull() ?: createSeedDatabase()
        }
    }

    suspend fun hasExistingState(): Boolean = withContext(Dispatchers.IO) {
        dao.getStateOnce() != null
    }

    private fun normalizeDefaults(db: AtelierDatabase): AtelierDatabase {
        val deletedFabSet = db.settings.deletedFabricOptions.map { it.trim().lowercase() }.toSet()
        val hasRiyala = db.fabricOptions.any { it.contains("riyala", ignoreCase = true) || it.contains("ريالة") }
        val riyalaDeleted = deletedFabSet.any { it.contains("riyala") || it.contains("ريالة") }
        val nextFabrics = if (hasRiyala || riyalaDeleted) db.fabricOptions else listOf("Riyala (ريالة)") + db.fabricOptions
        val nextPrices = if (db.settings.fabricPrices.isEmpty()) {
            AtelierConstants.DEFAULT_FABRIC_PRICES.filterKeys { it.trim().lowercase() !in deletedFabSet }
        } else {
            val merged = db.settings.fabricPrices.toMutableMap()
            AtelierConstants.DEFAULT_FABRIC_PRICES.forEach { (k, v) ->
                if (!merged.containsKey(k) && k.trim().lowercase() !in deletedFabSet) merged[k] = v
            }
            merged
        }
        return if (nextFabrics !== db.fabricOptions || nextPrices !== db.settings.fabricPrices) {
            db.copy(
                fabricOptions = nextFabrics,
                settings = db.settings.copy(fabricPrices = nextPrices)
            )
        } else db
    }

    suspend fun ensureSeeded(): AtelierDatabase = withContext(Dispatchers.IO) {
        val existing = dao.getStateOnce()
        if (existing != null) {
            val parsed = runCatching { adapter.fromJson(existing.jsonPayload) }.getOrNull()
            if (parsed != null) return@withContext normalizeDefaults(parsed)
        }
        val seed = createSeedDatabase()
        save(seed)
        seed
    }

    suspend fun save(db: AtelierDatabase) = withContext(Dispatchers.IO) {
        val json = adapter.toJson(db)
        dao.upsertState(AtelierStateEntity(id = 1, jsonPayload = json, updatedAtMillis = System.currentTimeMillis()))
    }

    fun exportJson(db: AtelierDatabase): String = prettyAdapter.toJson(db)

    fun exportJsonCompact(db: AtelierDatabase): String = adapter.toJson(db)

    fun importJson(json: String): AtelierDatabase? =
        runCatching { adapter.fromJson(json) }.getOrNull()?.let { normalizeDefaults(it) }
}

/**
 * Isolated per-branch storage manager.
 * - "main" branch continues living in Room (id = 1) so existing single-shop installs lose zero data.
 * - Every additional branch lives in its own isolated JSON file under filesDir/branches/branch_<id>.json.
 * - Nothing from one branch is ever shared with or copied into another branch.
 */
class BranchStore(
    private val context: Context,
    private val mainRepo: AtelierRepository
) {
    private val moshi: Moshi get() = mainRepo.moshi
    private val branchListType = com.squareup.moshi.Types.newParameterizedType(List::class.java, BranchInfo::class.java)
    private val branchListAdapter by lazy { moshi.adapter<List<BranchInfo>>(branchListType) }
    private val branchListPrettyAdapter by lazy { branchListAdapter.indent("  ") }
    private val dbAdapter get() = mainRepo.adapter

    private val memoryCache = ConcurrentHashMap<String, AtelierDatabase>()
    private val writeMutex = Mutex()

    private val dir: java.io.File
        get() = java.io.File(context.filesDir, "branches").apply { if (!exists()) mkdirs() }
    private val registryFile: java.io.File
        get() = java.io.File(dir, "registry.json")
    private val activePrefs by lazy {
        context.getSharedPreferences("mystyle_branch_prefs", Context.MODE_PRIVATE)
    }

    private fun safeId(id: String): String =
        id.replace(Regex("[^A-Za-z0-9_-]"), "").ifBlank { "main" }

    private fun branchFile(branchId: String): java.io.File =
        java.io.File(dir, "branch_${safeId(branchId)}.json")

    fun getActiveBranchId(): String =
        activePrefs.getString("active_branch_id", "main") ?: "main"

    fun setActiveBranchId(branchId: String) {
        activePrefs.edit().putString("active_branch_id", safeId(branchId)).apply()
    }

    fun cacheBranch(branchId: String, db: AtelierDatabase) {
        memoryCache[safeId(branchId)] = db
    }

    suspend fun loadRegistry(mainDbFallback: AtelierDatabase): List<BranchInfo> = withContext(Dispatchers.IO) {
        val loaded = if (registryFile.exists()) {
            runCatching { branchListAdapter.fromJson(registryFile.readText()) }.getOrNull().orEmpty()
        } else {
            emptyList()
        }
        val list = if (loaded.isEmpty()) {
            val initial = listOf(
                BranchInfo(
                    id = "main",
                    label = mainDbFallback.settings.branchLabel.ifBlank { "Main Branch" },
                    shopName = mainDbFallback.settings.name,
                    address = mainDbFallback.settings.address,
                    phone = mainDbFallback.settings.phone,
                    trn = mainDbFallback.settings.trn,
                    webhookUrl = mainDbFallback.settings.webhookUrl,
                    createdAtIso = nowIso()
                )
            )
            saveRegistry(initial)
            initial
        } else if (loaded.none { it.id == "main" }) {
            val withMain = listOf(
                BranchInfo(
                    id = "main",
                    label = mainDbFallback.settings.branchLabel.ifBlank { "Main Branch" },
                    shopName = mainDbFallback.settings.name,
                    address = mainDbFallback.settings.address,
                    phone = mainDbFallback.settings.phone,
                    trn = mainDbFallback.settings.trn,
                    webhookUrl = mainDbFallback.settings.webhookUrl,
                    createdAtIso = nowIso()
                )
            ) + loaded
            saveRegistry(withMain)
            withMain
        } else {
            loaded
        }
        list
    }

    private fun atomicWriteText(target: java.io.File, content: String) {
        val parent = target.parentFile ?: dir
        if (!parent.exists()) parent.mkdirs()
        val tmp = java.io.File(parent, "${target.name}.tmp")
        tmp.writeText(content, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(content, Charsets.UTF_8)
            tmp.delete()
        }
    }

    suspend fun saveRegistry(branches: List<BranchInfo>) = withContext(Dispatchers.IO) {
        writeMutex.withLock {
            runCatching { atomicWriteText(registryFile, branchListPrettyAdapter.toJson(branches)) }
        }
    }

    suspend fun loadBranch(branchId: String): AtelierDatabase = withContext(Dispatchers.IO) {
        val id = safeId(branchId)
        memoryCache[id]?.let { return@withContext it }
        val loaded = if (id == "main") {
            mainRepo.ensureSeeded()
        } else {
            val file = branchFile(id)
            val parsed = if (file.exists()) {
                runCatching { dbAdapter.fromJson(file.readText()) }.getOrNull()
            } else null
            parsed ?: createEmptyBranchDatabase(
                branchId = id,
                branchLabel = id,
                shopName = "MY STYLE Branch",
                address = "",
                phone = "",
                trn = "",
                webhookUrl = AtelierConstants.DEFAULT_WEBHOOK_URL
            )
        }
        memoryCache[id] = loaded
        loaded
    }

    suspend fun saveBranch(branchId: String, db: AtelierDatabase) = withContext(Dispatchers.IO) {
        val id = safeId(branchId)
        val normalized = db.copy(
            settings = db.settings.copy(branchId = id)
        )
        memoryCache[id] = normalized
        writeMutex.withLock {
            if (id == "main") {
                mainRepo.save(normalized)
            } else {
                runCatching { atomicWriteText(branchFile(id), dbAdapter.toJson(normalized)) }
            }
        }
    }

    suspend fun addProductToBranch(branchId: String, product: ProductItem): AtelierDatabase = withContext(Dispatchers.IO) {
        val current = loadBranch(branchId)
        val updated = current.copy(products = listOf(product) + current.products)
        saveBranch(branchId, updated)
        updated
    }

    suspend fun deleteBranchData(branchId: String) = withContext(Dispatchers.IO) {
        val id = safeId(branchId)
        if (id == "main") return@withContext
        memoryCache.remove(id)
        writeMutex.withLock {
            runCatching {
                val f = branchFile(id)
                if (f.exists()) f.delete()
            }
        }
    }

    suspend fun computeSummaries(branches: List<BranchInfo>): List<BranchSummary> = withContext(Dispatchers.IO) {
        branches.map { br ->
            val db = loadBranch(br.id)
            val customerKeys = (db.orders.map { it.customerPhone.ifBlank { it.customerName } } +
                db.retailSales.mapNotNull { it.customerPhone.takeIf { ph -> ph.isNotBlank() } })
                .filter { it.isNotBlank() }
                .distinct()
            val validSales = db.retailSales.filter { !it.status.equals("Cancelled", ignoreCase = true) && !it.status.equals("Refunded", ignoreCase = true) }
            val activeOrders = db.orders.filter { !it.status.equals(OrderStatuses.CANCELLED, ignoreCase = true) }
            val bespokeRev = activeOrders.sumOf { it.totalAmount }
            val retailRev = validSales.sumOf { it.totalAmount }
            val collected = activeOrders.sumOf { it.advancePaid + it.balancePaid } + retailRev
            val due = activeOrders.sumOf { AtelierLogic.orderBalanceDue(it) }
            BranchSummary(
                branch = br,
                orderCount = db.orders.size,
                customerCount = customerKeys.size,
                productCount = db.products.size,
                stockPieces = db.products.sumOf { it.stock },
                stockCostValue = db.products.sumOf { it.costPrice * it.stock },
                stockSellValue = db.products.sumOf { it.price * it.stock },
                bespokeRevenue = bespokeRev,
                retailRevenue = retailRev,
                totalCollected = collected,
                totalDue = due,
                expensesTotal = db.expenses.sumOf { it.amount }
            )
        }
    }

    suspend fun exportAllBranchesJson(branches: List<BranchInfo>): String = withContext(Dispatchers.IO) {
        val root = org.json.JSONObject()
        root.put("format", "mystyle_multi_branch_v1")
        root.put("exportedAt", nowIso())
        root.put("branches", org.json.JSONArray(branchListAdapter.toJson(branches)))
        val dataObj = org.json.JSONObject()
        for (br in branches) {
            val db = loadBranch(br.id)
            dataObj.put(br.id, org.json.JSONObject(dbAdapter.toJson(db)))
        }
        root.put("dataByBranch", dataObj)
        root.toString(2)
    }

    suspend fun importAllBranchesJson(json: String): List<BranchInfo>? = withContext(Dispatchers.IO) {
        runCatching {
            val root = org.json.JSONObject(json)
            if (root.optString("format") == "mystyle_multi_branch_v1" && root.has("branches") && root.has("dataByBranch")) {
                val parsedBranches = branchListAdapter.fromJson(root.getJSONArray("branches").toString()).orEmpty()
                if (parsedBranches.isEmpty()) return@runCatching null
                val dataObj = root.getJSONObject("dataByBranch")
                for (br in parsedBranches) {
                    val brJson = dataObj.optJSONObject(br.id)?.toString() ?: continue
                    val parsedDb = dbAdapter.fromJson(brJson) ?: continue
                    saveBranch(br.id, parsedDb.copy(settings = parsedDb.settings.copy(branchId = br.id, branchLabel = br.label)))
                }
                saveRegistry(parsedBranches)
                parsedBranches
            } else {
                // Single-branch JSON fallback restores into main branch
                val singleDb = dbAdapter.fromJson(json) ?: return@runCatching null
                val existing = loadRegistry(singleDb)
                saveBranch("main", singleDb.copy(settings = singleDb.settings.copy(branchId = "main")))
                existing
            }
        }.getOrNull()
    }
}

