package com.example.subsscription.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.Update
import androidx.room.Upsert
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class Converters {
    @TypeConverter fun fromDate(d: LocalDate?): Long? = d?.toEpochDay()
    @TypeConverter fun toDate(v: Long?): LocalDate? = v?.let(LocalDate::ofEpochDay)
}

@Dao
interface ParticipantDao {
    @Query("SELECT * FROM participant LIMIT 1")
    fun observe(): Flow<ParticipantEntity?>

    @Query("SELECT * FROM participant LIMIT 1")
    suspend fun get(): ParticipantEntity?

    @Upsert suspend fun upsert(p: ParticipantEntity)

    @Query("DELETE FROM participant") suspend fun clear()
}

@Dao
interface ServiceDao {
    @Query("SELECT * FROM service ORDER BY createdAt")
    fun observeAll(): Flow<List<ServiceEntity>>

    @Query("SELECT * FROM service ORDER BY createdAt")
    suspend fun getAll(): List<ServiceEntity>

    @Query("SELECT * FROM service WHERE id = :id")
    fun observe(id: Long): Flow<ServiceEntity?>

    @Query("SELECT * FROM service WHERE id = :id")
    suspend fun get(id: Long): ServiceEntity?

    @Insert suspend fun insert(s: ServiceEntity): Long
    @Update suspend fun update(s: ServiceEntity)
    @Delete suspend fun delete(s: ServiceEntity)
}

@Dao
interface CycleDao {
    @Query("SELECT * FROM billing_cycle ORDER BY serviceId, cycleIndex")
    fun observeAll(): Flow<List<BillingCycleEntity>>

    @Query("SELECT * FROM billing_cycle ORDER BY serviceId, cycleIndex")
    suspend fun getAll(): List<BillingCycleEntity>

    @Query("SELECT * FROM billing_cycle WHERE serviceId = :serviceId ORDER BY cycleIndex")
    fun observeForService(serviceId: Long): Flow<List<BillingCycleEntity>>

    @Query("SELECT * FROM billing_cycle WHERE serviceId = :serviceId ORDER BY cycleIndex DESC LIMIT 1")
    suspend fun latestForService(serviceId: Long): BillingCycleEntity?

    @Query("SELECT * FROM billing_cycle WHERE id = :id")
    suspend fun get(id: Long): BillingCycleEntity?

    @Insert suspend fun insert(c: BillingCycleEntity): Long
    @Update suspend fun update(c: BillingCycleEntity)
}

@Dao
interface UsageDao {
    @Query("SELECT * FROM usage_record ORDER BY recordedAt")
    fun observeAll(): Flow<List<UsageRecordEntity>>

    @Query("SELECT * FROM usage_record WHERE cycleId = :cycleId ORDER BY recordedAt")
    fun observeForCycle(cycleId: Long): Flow<List<UsageRecordEntity>>

    /** dedupeKey ซ้ำ = แทนที่รายการเดิม (กันนับซ้ำ) */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertByKey(r: UsageRecordEntity)

    @Query("DELETE FROM usage_record WHERE id = :id") suspend fun delete(id: Long)

    @Query("DELETE FROM usage_record WHERE dedupeKey = :key") suspend fun deleteByKey(key: String)

    /** วันที่ดึงข้อมูลอัตโนมัติครบแล้ว — ไม่ดึงซ้ำ เพื่อไม่ให้ข้อมูลที่ระบบลบไปแล้วเขียนทับเป็นศูนย์ */
    @Query("SELECT dedupeKey FROM usage_record WHERE cycleId = :cycleId AND source = 'AUTO_ANDROID' AND completeness = 'COMPLETE'")
    suspend fun completeAutoKeys(cycleId: Long): List<String>
}

@Dao
interface SurveyDao {
    @Query("SELECT * FROM value_survey") fun observeAll(): Flow<List<ValueSurveyEntity>>
    @Upsert suspend fun upsert(s: ValueSurveyEntity)
}

@Dao
interface OutcomeDao {
    @Query("SELECT * FROM renewal_outcome") fun observeAll(): Flow<List<RenewalOutcomeEntity>>
    @Upsert suspend fun upsert(o: RenewalOutcomeEntity)
}

@Dao
interface ScoreDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(s: ScoreResultEntity)
}

@Dao
interface StorageDao {
    @Query("SELECT * FROM storage_usage WHERE cycleId = :cycleId")
    fun observeForCycle(cycleId: Long): Flow<StorageUsageEntity?>

    @Upsert suspend fun upsert(s: StorageUsageEntity)
}

@Dao
interface AiQuotaDao {
    @Query("SELECT * FROM ai_quota WHERE cycleId = :cycleId")
    fun observeForCycle(cycleId: Long): Flow<AiQuotaEntity?>

    @Upsert suspend fun upsert(q: AiQuotaEntity)
}

@Dao
interface FeatureValueDao {
    @Query("SELECT * FROM feature_value WHERE cycleId = :cycleId ORDER BY id")
    fun observeForCycle(cycleId: Long): Flow<List<FeatureValueEntity>>

    @Query("DELETE FROM feature_value WHERE cycleId = :cycleId") suspend fun clear(cycleId: Long)
    @Insert suspend fun insertAll(items: List<FeatureValueEntity>)
}

@Database(
    entities = [
        ParticipantEntity::class, ServiceEntity::class, BillingCycleEntity::class,
        UsageRecordEntity::class, ValueSurveyEntity::class, RenewalOutcomeEntity::class,
        ScoreResultEntity::class, StorageUsageEntity::class, AiQuotaEntity::class,
        FeatureValueEntity::class,
    ],
    version = 5,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun participantDao(): ParticipantDao
    abstract fun serviceDao(): ServiceDao
    abstract fun cycleDao(): CycleDao
    abstract fun usageDao(): UsageDao
    abstract fun surveyDao(): SurveyDao
    abstract fun outcomeDao(): OutcomeDao
    abstract fun scoreDao(): ScoreDao
    abstract fun storageDao(): StorageDao
    abstract fun aiQuotaDao(): AiQuotaDao
    abstract fun featureValueDao(): FeatureValueDao

    companion object {
        fun build(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build()

        /** v5: เพิ่มตารางมูลค่าฟีเจอร์ ไม่แตะข้อมูลเดิม */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `feature_value` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `cycleId` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, `bahtPerMonth` REAL NOT NULL, `uses` INTEGER, " +
                        "FOREIGN KEY(`cycleId`) REFERENCES `billing_cycle`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feature_value_cycleId` ON `feature_value` (`cycleId`)")
            }
        }

        /** v4: เพิ่มตารางโควตา AI ไม่แตะข้อมูลเดิม */
        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `ai_quota` (`cycleId` INTEGER NOT NULL, `percent` REAL NOT NULL, " +
                        "`activeDays` INTEGER, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`cycleId`), " +
                        "FOREIGN KEY(`cycleId`) REFERENCES `billing_cycle`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
            }
        }

        /** v3: เพิ่มตารางพื้นที่จัดเก็บ ไม่แตะข้อมูลเดิม */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `storage_usage` (`cycleId` INTEGER NOT NULL, `planGb` REAL NOT NULL, " +
                        "`usedGb` REAL NOT NULL, `source` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL, PRIMARY KEY(`cycleId`), " +
                        "FOREIGN KEY(`cycleId`) REFERENCES `billing_cycle`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
                )
            }
        }

        /** v2: เก็บยอดเงินต่างประเทศและอัตราที่ใช้แปลง — ข้อมูลเดิมทั้งหมดเป็นบาทอยู่แล้ว จึงเป็น null */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE billing_cycle ADD COLUMN originalAmount REAL")
                db.execSQL("ALTER TABLE billing_cycle ADD COLUMN originalCurrency TEXT")
                db.execSQL("ALTER TABLE billing_cycle ADD COLUMN fxRate REAL")
            }
        }
    }
}
