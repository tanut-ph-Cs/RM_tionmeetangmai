package com.example.subsscription.data

import kotlinx.coroutines.flow.map
import com.example.subsscription.domain.FeatureItem
import com.example.subsscription.data.db.FeatureValueEntity
import com.example.subsscription.domain.AiQuota
import com.example.subsscription.data.db.AiQuotaEntity
import com.example.subsscription.domain.StorageUsage
import com.example.subsscription.domain.StorageSource
import com.example.subsscription.data.db.StorageUsageEntity
import com.example.subsscription.data.db.AppDatabase
import com.example.subsscription.data.db.BillingCycleEntity
import com.example.subsscription.data.db.ParticipantEntity
import com.example.subsscription.data.db.RenewalOutcomeEntity
import com.example.subsscription.data.db.ScoreResultEntity
import com.example.subsscription.data.db.ServiceEntity
import com.example.subsscription.data.db.UsageRecordEntity
import com.example.subsscription.data.db.ValueSurveyEntity
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.ForeignAmount
import com.example.subsscription.domain.ReminderRules
import com.example.subsscription.domain.ReminderType
import com.example.subsscription.domain.Schedule
import com.example.subsscription.domain.ScoreInput
import com.example.subsscription.domain.ScoreOutcome
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.domain.UsageAggregation
import com.example.subsscription.domain.UsageBackfill
import com.example.subsscription.domain.UsageSlice
import com.example.subsscription.domain.UsageSource
import com.example.subsscription.domain.WorthModel
import com.example.subsscription.domain.WorthScoreCalculator
import com.example.subsscription.usage.UsageStatsReader
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class ServiceForm(
    val name: String,
    val category: ServiceCategory,
    val packageName: String?,
    val planName: String,
    val isFreeOrTrial: Boolean,
    val isSharedAccount: Boolean,
    val sharedCostSeparable: Boolean,
    val isBundleInseparable: Boolean,
    val period: BillingPeriod = BillingPeriod.MONTHLY,
)

data class CycleForm(
    val startDate: LocalDate,
    val amountPaidByUser: Double,
    val discount: Double,
    val source: CostSource,
    /** ยอดต่างประเทศที่ใช้ประมาณ amountPaidByUser, null = เป็นยอดบาทจริง */
    val foreign: ForeignAmount? = null,
    val fxRate: Double? = null,
)

data class Reminder(
    val type: ReminderType,
    val cycleId: Long,
    val serviceId: Long,
    val serviceName: String,
    /** ยอดของรอบบิลที่บันทึกไว้ — ใช้เป็นยอดที่คาดว่าจะถูกตัดในรอบถัดไป */
    val amount: Double,
    val renewalDate: LocalDate,
    val daysLeft: Int,
    val surveyPending: Boolean,
)

class Repository(
    private val profile: ProfileSession,
    /** ฐานข้อมูลของผู้ใช้แต่ละคน (key จาก ProfileKey) */
    private val dbFor: (String) -> AppDatabase,
    private val deleteDbFile: (String) -> Unit,
    private val deletePhoto: (String) -> Unit,
    private val settings: SettingsStore,
    private val usageReader: UsageStatsReader,
    val model: WorthModel?,
    private val zone: ZoneId = ZoneId.systemDefault(),
) {
    val participant: Flow<ParticipantEntity?> = observe(null) { it.participantDao().observe() }
    val services: Flow<List<ServiceEntity>> = observe(emptyList()) { it.serviceDao().observeAll() }
    val cycles: Flow<List<BillingCycleEntity>> = observe(emptyList()) { it.cycleDao().observeAll() }
    val surveys: Flow<List<ValueSurveyEntity>> = observe(emptyList()) { it.surveyDao().observeAll() }
    val outcomes: Flow<List<RenewalOutcomeEntity>> = observe(emptyList()) { it.outcomeDao().observeAll() }
    val allUsage: Flow<List<UsageRecordEntity>> = observe(emptyList()) { it.usageDao().observeAll() }

    fun service(id: Long): Flow<ServiceEntity?> = observe(null) { it.serviceDao().observe(id) }
    fun cyclesFor(serviceId: Long): Flow<List<BillingCycleEntity>> = observe(emptyList()) { it.cycleDao().observeForService(serviceId) }
    fun usageFor(cycleId: Long): Flow<List<UsageRecordEntity>> = observe(emptyList()) { it.usageDao().observeForCycle(cycleId) }
    fun storageFor(cycleId: Long): Flow<StorageUsageEntity?> = observe(null) { it.storageDao().observeForCycle(cycleId) }
    fun aiQuotaFor(cycleId: Long): Flow<AiQuotaEntity?> = observe(null) { it.aiQuotaDao().observeForCycle(cycleId) }
    fun featuresFor(cycleId: Long): Flow<List<FeatureItem>> =
        observe(emptyList()) { db -> db.featureValueDao().observeForCycle(cycleId).map { l -> l.map { FeatureItem(it.name, it.bahtPerMonth, it.uses) } } }
    suspend fun getService(id: Long) = db().serviceDao().get(id)
    suspend fun getCycle(id: Long) = db().cycleDao().get(id)
    suspend fun latestCycle(serviceId: Long) = db().cycleDao().latestForService(serviceId)

    private fun <T> observe(empty: T, query: (AppDatabase) -> Flow<T>): Flow<T> =
        profile.observe(empty) { query(dbFor(it)) }

    /** ฐานข้อมูลของผู้ใช้ปัจจุบัน — เรียกครั้งเดียวต้นฟังก์ชัน เพื่อไม่ให้งานเดียวเขียนข้ามบัญชีถ้ามีการสลับกลางทาง */
    private suspend fun db(): AppDatabase = dbFor(profile.requireKey())

    fun hasUsageAccess() = usageReader.hasAccess()

    // ---------- ผู้เข้าร่วมและความยินยอม (ข้อ 6.5) ----------

    suspend fun giveResearchConsent(participantId: String) {
        val key = profile.requireKey()
        val db = dbFor(key)
        val now = System.currentTimeMillis()
        val old = db.participantDao().get()
        if (old?.withdrawnAt != null) settings.setTrackFrom(key, now) // ก่อนล้าง withdrawnAt กันดึงช่วงที่ถอนตัว
        db.participantDao().clear()
        db.participantDao().upsert(
            ParticipantEntity(participantId.trim(), now, old?.usageAccessGrantedAt, withdrawnAt = null)
        )
    }

    /** บันทึกเวลาที่ได้รับสิทธิ์ Usage Access ครั้งแรก (ใช้กำหนดว่าวันไหนมีข้อมูลอัตโนมัติ) */
    suspend fun recordUsageAccessIfGranted() {
        if (usageReader.hasAccess()) recordUsageAccess(db())
    }

    private suspend fun recordUsageAccess(db: AppDatabase) {
        val p = db.participantDao().get()
        if (p == null) {
            db.participantDao().upsert(ParticipantEntity(LOCAL_ID, null, System.currentTimeMillis(), null))
        } else if (p.usageAccessGrantedAt == null) {
            db.participantDao().upsert(p.copy(usageAccessGrantedAt = System.currentTimeMillis()))
        }
    }

    /** ถอนตัว/หยุดติดตาม: หยุดดึงเวลาใช้งาน ข้อมูลเดิมยังอยู่จนกว่าจะลบ */
    suspend fun withdraw() {
        val db = db()
        val p = db.participantDao().get() ?: ParticipantEntity(LOCAL_ID, null, null, null)
        db.participantDao().upsert(p.copy(withdrawnAt = System.currentTimeMillis()))
    }

    /** ลบข้อมูลของผู้ใช้ปัจจุบันเท่านั้น บัญชีอื่นในเครื่องไม่ถูกแตะ */
    suspend fun deleteAllData() {
        val key = profile.requireKey()
        dbFor(key).clearAllTables()
        deletePhoto(key)
        settings.clearProfile(key)
    }

    /** หลังลบบัญชีสำเร็จ: ไม่มีใครล็อกอินกลับมาเปิดชุดข้อมูลนี้ได้อีก จึงต้องลบทิ้งไม่ให้ค้างในเครื่อง */
    suspend fun deleteProfileData(key: String) {
        profile.awaitLeft(key) // ให้ทุกหน้าเลิกอ่านชุดนี้ก่อน
        withContext(Dispatchers.IO) { deleteDbFile(key); deletePhoto(key) } // ลบทั้งไฟล์ ไม่เหลือเศษข้อมูลใน WAL
        settings.clearProfile(key)
    }

    // ---------- บริการและรอบบิล ----------

    private fun ServiceForm.inScope() =
        period == BillingPeriod.MONTHLY && category in StudyConfig.ENABLED_CATEGORIES && !isFreeOrTrial && !isBundleInseparable &&
            (!isSharedAccount || sharedCostSeparable)

    /** ขอบเขตการศึกษาเปลี่ยนได้ → ปรับสถานะของบริการที่บันทึกไว้ก่อนหน้าให้ตรงกับเกณฑ์ปัจจุบัน */
    suspend fun refreshScope() {
        val db = db()
        for (s in db.serviceDao().getAll()) {
            val now = s.billingCycle == BillingPeriod.MONTHLY && s.category in StudyConfig.ENABLED_CATEGORIES && !s.isFreeOrTrial && !s.isBundleInseparable &&
                (!s.isSharedAccount || s.sharedCostSeparable)
            if (now != s.inScope) db.serviceDao().update(s.copy(inScope = now))
        }
    }

    suspend fun addService(form: ServiceForm, cycle: CycleForm): Long = db().let { db -> db.withTransaction {
        val id = db.serviceDao().insert(
            ServiceEntity(
                name = form.name.trim(), category = form.category,
                packageName = form.packageName?.trim()?.ifBlank { null }, planName = form.planName.trim(),
                isFreeOrTrial = form.isFreeOrTrial, isSharedAccount = form.isSharedAccount,
                sharedCostSeparable = form.sharedCostSeparable, isBundleInseparable = form.isBundleInseparable,
                billingCycle = form.period, inScope = form.inScope(), createdAt = System.currentTimeMillis(),
            )
        )
        insertCycle(db, id, 1, cycle, form.period)
        id
    } }

    suspend fun updateService(id: Long, form: ServiceForm, cycle: CycleForm?) = db().let { db -> db.withTransaction {
        val old = db.serviceDao().get(id) ?: return@withTransaction
        db.serviceDao().update(
            old.copy(
                name = form.name.trim(), category = form.category,
                packageName = form.packageName?.trim()?.ifBlank { null }, planName = form.planName.trim(),
                isFreeOrTrial = form.isFreeOrTrial, isSharedAccount = form.isSharedAccount,
                sharedCostSeparable = form.sharedCostSeparable, isBundleInseparable = form.isBundleInseparable,
                billingCycle = form.period, inScope = form.inScope(),
            )
        )
        if (cycle != null) {
            val latest = db.cycleDao().latestForService(id) ?: return@withTransaction
            db.cycleDao().update(
                latest.copy(
                    startDate = cycle.startDate, endDate = Schedule.cycleEnd(cycle.startDate, form.period),
                    renewalDate = Schedule.renewalDate(cycle.startDate, form.period),
                    amountPaidByUser = cycle.amountPaidByUser, discount = cycle.discount, source = cycle.source,
                    originalAmount = cycle.foreign?.value, originalCurrency = cycle.foreign?.currency, fxRate = cycle.fxRate,
                )
            )
        }
    } }

    suspend fun deleteService(id: Long) {
        val db = db()
        db.serviceDao().get(id)?.let { db.serviceDao().delete(it) }
    }

    /** เพิ่มรอบบิลถัดไป (รายเดือนสูงสุด 3 รอบต่อบริการตามโปรโตคอล รายปีอยู่นอกการศึกษาจึงไม่จำกัด) */
    suspend fun addNextCycle(serviceId: Long, amount: Double, discount: Double): Boolean {
        val db = db()
        val latest = db.cycleDao().latestForService(serviceId) ?: return false
        val period = db.serviceDao().get(serviceId)?.billingCycle ?: return false
        if (period == BillingPeriod.MONTHLY && latest.cycleIndex >= StudyConfig.CYCLES_PER_SERVICE) return false
        insertCycle(db, serviceId, latest.cycleIndex + 1, CycleForm(latest.renewalDate, amount, discount, CostSource.MANUAL), period)
        return true
    }

    private suspend fun insertCycle(db: AppDatabase, serviceId: Long, index: Int, c: CycleForm, period: BillingPeriod) {
        db.cycleDao().insert(
            BillingCycleEntity(
                serviceId = serviceId, cycleIndex = index, startDate = c.startDate,
                endDate = Schedule.cycleEnd(c.startDate, period), renewalDate = Schedule.renewalDate(c.startDate, period),
                amountPaidByUser = c.amountPaidByUser, discount = c.discount, source = c.source,
                originalAmount = c.foreign?.value, originalCurrency = c.foreign?.currency, fxRate = c.fxRate,
            )
        )
    }

    /** บันทึกทับค่าเดิมของรอบนี้ */
    suspend fun saveStorage(cycleId: Long, u: StorageUsage, source: StorageSource) =
        db().storageDao().upsert(StorageUsageEntity(cycleId, u.planGb, u.usedGb, source, System.currentTimeMillis()))

    suspend fun saveAiQuota(cycleId: Long, q: AiQuota) =
        db().aiQuotaDao().upsert(AiQuotaEntity(cycleId, q.percent, q.activeDays, System.currentTimeMillis()))

    /** แทนที่รายการทั้งหมดของรอบนี้ */
    suspend fun saveFeatures(cycleId: Long, items: List<FeatureItem>) = db().let { db ->
        db.withTransaction {
            db.featureValueDao().clear(cycleId)
            db.featureValueDao().insertAll(items.map { FeatureValueEntity(cycleId = cycleId, name = it.name, bahtPerMonth = it.bahtPerMonth, uses = it.uses) })
        }
    }

    suspend fun setConfirmedNoUsage(cycleId: Long, value: Boolean) {
        val db = db()
        db.cycleDao().get(cycleId)?.let { db.cycleDao().update(it.copy(confirmedNoUsage = value)) }
    }

    // ---------- การใช้งาน ----------

    suspend fun addManualUsage(
        cycleId: Long, hours: Double, device: String, start: LocalDate, end: LocalDate, completeness: Completeness,
    ) {
        val db = db()
        db.usageDao().upsertByKey(
            UsageRecordEntity(
                cycleId = cycleId, hours = hours, source = UsageSource.MANUAL_OTHER_DEVICE,
                coverageStart = start, coverageEnd = end, completeness = completeness,
                deviceLabel = device.trim(), dedupeKey = UsageAggregation.manualKey(cycleId, device, start, end),
                recordedAt = System.currentTimeMillis(),
            )
        )
    }

    /** กรอกเวลาของมือถือเครื่องนี้รายวัน (ชั่วโมง) ค่า null = เอาค่าที่เคยกรอกออก กลับเป็น "ไม่มีข้อมูล" */
    suspend fun savePhoneDays(cycleId: Long, days: Map<LocalDate, Double?>) {
        val dao = db().usageDao()
        for ((day, hours) in days) {
            val key = UsageAggregation.phoneKey(cycleId, day)
            if (hours == null) {
                dao.deleteByKey(key)
                continue
            }
            dao.upsertByKey(
                UsageRecordEntity(
                    cycleId = cycleId, hours = hours, source = UsageSource.MANUAL_THIS_PHONE,
                    coverageStart = day, coverageEnd = day, completeness = Completeness.COMPLETE,
                    deviceLabel = null, dedupeKey = key, recordedAt = System.currentTimeMillis(),
                )
            )
        }
    }

    suspend fun deleteUsage(id: Long) = db().usageDao().delete(id)

    /**
     * ดึงเวลาใช้งานอัตโนมัติเป็นรายวัน เฉพาะบริการในขอบเขตที่มี package (whitelist)
     * ย้อนหลังภายในรอบบิลเท่าที่ระบบยังเก็บเหตุการณ์ไว้ (รวมก่อนวันที่ให้สิทธิ์ — แจ้งไว้ในหน้ายินยอม)
     * วันที่ระบบลบไปแล้วถือว่า "ไม่มีข้อมูล" ไม่ใช่ "ไม่ได้ใช้"
     * วันปัจจุบันบันทึกเป็น PARTIAL และถูกแทนที่ในการดึงครั้งถัดไป (dedupeKey เดิม)
     * คืนจำนวนวันที่บันทึก แยกตาม id ของบริการ
     */
    suspend fun syncUsage(today: LocalDate = LocalDate.now(zone)): Map<Long, Int> {
        if (!usageReader.hasAccess()) return emptyMap()
        val key = profile.requireKey()
        val db = dbFor(key)
        recordUsageAccess(db)
        val p = db.participantDao().get() ?: return emptyMap()
        if (p.withdrawnAt != null) return emptyMap()
        val grantedDay = p.usageAccessGrantedAt?.let(::dayOf) ?: return emptyMap()
        val notBefore = settings.trackFrom(key)?.let(::dayOf)
        val lookback = today.minusDays(UsageBackfill.MAX_LOOKBACK_DAYS).atStartOfDay(zone).toInstant().toEpochMilli()
        val earliest = usageReader.earliestEventMillis(lookback, System.currentTimeMillis())?.let(::dayOf)

        val written = HashMap<Long, Int>()
        for (svc in db.serviceDao().getAll()) {
            val pkg = svc.packageName ?: continue
            if (!svc.inScope) continue
            val cycle = db.cycleDao().latestForService(svc.id) ?: continue
            val done = db.usageDao().completeAutoKeys(cycle.id).toHashSet()
            var day = UsageBackfill.firstDay(cycle.startDate, today, grantedDay, earliest, notBefore)
            val last = minOf(today, cycle.endDate)
            while (!day.isAfter(last)) {
                if (UsageAggregation.autoKey(cycle.id, day) in done) {
                    day = day.plusDays(1)
                    continue
                }
                val start = day.atStartOfDay(zone).toInstant().toEpochMilli()
                val isToday = day == today
                val end = if (isToday) System.currentTimeMillis() else day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val ms = usageReader.foregroundMillis(setOf(pkg), start, end)[pkg] ?: 0L
                db.usageDao().upsertByKey(
                    UsageRecordEntity(
                        cycleId = cycle.id, hours = ms / 3_600_000.0, source = UsageSource.AUTO_ANDROID,
                        coverageStart = day, coverageEnd = day,
                        completeness = if (isToday) Completeness.PARTIAL else Completeness.COMPLETE,
                        deviceLabel = null, dedupeKey = UsageAggregation.autoKey(cycle.id, day),
                        recordedAt = System.currentTimeMillis(),
                    )
                )
                written.merge(svc.id, 1, Int::plus)
                day = day.plusDays(1)
            }
        }
        return written
    }

    private fun dayOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()

    // ---------- แบบประเมินและผลติดตาม ----------

    suspend fun saveSurvey(s: ValueSurveyEntity) = db().surveyDao().upsert(s)
    suspend fun saveOutcome(o: RenewalOutcomeEntity) = db().outcomeDao().upsert(o)

    // ---------- คะแนน ----------

    fun evaluate(
        service: ServiceEntity, cycle: BillingCycleEntity, usage: List<UsageRecordEntity>, today: LocalDate,
    ): ScoreOutcome = WorthScoreCalculator.evaluate(
        ScoreInput(
            category = service.category, period = service.billingCycle, isFreeOrTrial = service.isFreeOrTrial,
            isSharedAccount = service.isSharedAccount, sharedCostSeparable = service.sharedCostSeparable,
            isBundleInseparable = service.isBundleInseparable, cost = cycle.amountPaidByUser,
            cycleStart = cycle.startDate, renewalDate = cycle.renewalDate, today = today,
            confirmedNoUsage = cycle.confirmedNoUsage,
            usage = usage.map {
                UsageSlice(it.hours, it.source, it.coverageStart, it.coverageEnd, it.completeness, it.dedupeKey)
            },
        ),
        model,
    )

    /** บันทึกผลคำนวณพร้อม rawPrediction และ modelVersion เพื่อตรวจสอบย้อนกลับ */
    suspend fun persistScore(cycleId: Long, o: ScoreOutcome) {
        val db = db()
        db.scoreDao().upsert(
            ScoreResultEntity(
                cycleId = cycleId, rawPrediction = o.rawPrediction, worthScore = o.worthScore,
                modelVersion = o.modelVersion ?: model?.version ?: NO_MODEL_VERSION,
                status = o.status, reason = o.reason, costUsed = o.cost, hoursUsed = o.hours,
                computedAt = System.currentTimeMillis(),
            )
        )
    }

    // ---------- แจ้งเตือน ----------

    suspend fun dueReminders(today: LocalDate = LocalDate.now(zone)): List<Reminder> {
        val db = db()
        val services = db.serviceDao().getAll().associateBy { it.id }
        val answered = db.surveyDao().observeAll().first().map { it.cycleId }.toSet()
        val followed = db.outcomeDao().observeAll().first().map { it.cycleId }.toSet()
        return db.cycleDao().getAll().mapNotNull { c ->
            val svc = services[c.serviceId] ?: return@mapNotNull null
            val type = ReminderRules.due(today, c.renewalDate, svc.isFreeOrTrial, c.id in followed, svc.billingCycle) ?: return@mapNotNull null
            Reminder(
                type, c.id, svc.id, svc.name, c.amountPaidByUser, c.renewalDate,
                daysLeft = ChronoUnit.DAYS.between(today, c.renewalDate).toInt(), surveyPending = c.id !in answered && svc.takesSurvey,
            )
        }
    }

    suspend fun markNotifiedIfNew(r: Reminder) = settings.markNotifiedIfNew(profile.requireKey(), "${r.type}:${r.cycleId}:${r.renewalDate}")

    companion object {
        /** ใช้เมื่อผู้ใช้ไม่ได้เข้าร่วมวิจัยแต่ให้สิทธิ์ Usage Access */
        const val LOCAL_ID = "local"
        const val NO_MODEL_VERSION = "none"
    }
}
