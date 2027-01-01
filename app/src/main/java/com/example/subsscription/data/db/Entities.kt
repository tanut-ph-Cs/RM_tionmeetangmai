package com.example.subsscription.data.db

import com.example.subsscription.domain.StudyConfig
import com.example.subsscription.domain.AiQuota
import com.example.subsscription.domain.StorageUsage
import com.example.subsscription.domain.StorageSource
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.subsscription.domain.BillingPeriod
import com.example.subsscription.domain.Completeness
import com.example.subsscription.domain.CostSource
import com.example.subsscription.domain.Intention
import com.example.subsscription.domain.RenewalStatus
import com.example.subsscription.domain.ScoreReason
import com.example.subsscription.domain.ScoreStatus
import com.example.subsscription.domain.ServiceCategory
import com.example.subsscription.domain.UsageSource
import java.time.LocalDate

/** ผู้เข้าร่วม — ใช้รหัสแทนชื่อ ไม่มีข้อมูลติดต่อในฐานข้อมูลวิจัย (ข้อ 6.5) */
@Entity(tableName = "participant")
data class ParticipantEntity(
    @PrimaryKey val id: String,
    val consentResearchAt: Long?,
    val usageAccessGrantedAt: Long?,
    val withdrawnAt: Long?,
)

@Entity(tableName = "service")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: ServiceCategory,
    val packageName: String?,
    val planName: String,
    val billingCycle: BillingPeriod = BillingPeriod.MONTHLY,
    val isFreeOrTrial: Boolean,
    val isSharedAccount: Boolean,
    /** บัญชีแชร์: แยกค่าใช้จ่ายและชั่วโมงของผู้เข้าร่วมได้หรือไม่ */
    val sharedCostSeparable: Boolean,
    /** แพ็กเกจรวมที่แยกค่าใช้จ่ายไม่ได้อย่างมีเหตุผล */
    val isBundleInseparable: Boolean,
    val inScope: Boolean,
    val createdAt: Long,
) {
    /** มีแบบประเมินของงานวิจัยหรือไม่ (รายเดือน และหมวดอยู่ในการศึกษา) */
    val takesSurvey get() = billingCycle == BillingPeriod.MONTHLY && category in StudyConfig.ENABLED_CATEGORIES
}

@Entity(
    tableName = "billing_cycle",
    foreignKeys = [ForeignKey(
        entity = ServiceEntity::class, parentColumns = ["id"], childColumns = ["serviceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("serviceId")],
)
data class BillingCycleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: Long,
    val cycleIndex: Int,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val renewalDate: LocalDate,
    /** เงินที่ผู้ใช้จ่ายเองจริง (บาท) หลังหักส่วนลด / ส่วนของตนในบัญชีแชร์ */
    val amountPaidByUser: Double,
    val discount: Double,
    val source: CostSource,
    /** ผู้ใช้ยืนยันว่าไม่ได้ใช้งานในรอบนี้ → H = 0 */
    val confirmedNoUsage: Boolean = false,
    /** ถ้าไม่เป็น null: amountPaidByUser เป็นยอดประมาณจาก originalAmount × fxRate ไม่ใช่ยอดบาทที่ถูกตัดจริง */
    val originalAmount: Double? = null,
    val originalCurrency: String? = null,
    val fxRate: Double? = null,
)

@Entity(
    tableName = "usage_record",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("cycleId"), Index(value = ["dedupeKey"], unique = true)],
)
data class UsageRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cycleId: Long,
    val hours: Double,
    val source: UsageSource,
    val coverageStart: LocalDate,
    val coverageEnd: LocalDate,
    val completeness: Completeness,
    val deviceLabel: String?,
    val dedupeKey: String,
    val recordedAt: Long,
)

@Entity(
    tableName = "value_survey",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class ValueSurveyEntity(
    @PrimaryKey val cycleId: Long,
    val v1_1: Int?,
    val v1_2: Int?,
    val v1_3: Int?,
    val v1_4: Int?,
    val wtpMax: Double?,
    val saturation: Int?,
    val satisfaction: Int?,
    val alternativeAttractive: Int?,
    val intention: Intention?,
    val intentionConfidence: Int?,
    val intentionReason: String?,
    val answeredAt: Long,
)

@Entity(
    tableName = "renewal_outcome",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class RenewalOutcomeEntity(
    @PrimaryKey val cycleId: Long,
    val status: RenewalStatus,
    /** null = ไม่ทราบ */
    val returnedWithin7d: Boolean?,
    val evidenceSource: String?,
    val followedUpAt: Long,
)

/** ผลคำนวณคะแนน — เก็บ rawPrediction คู่กับ worthScore และ modelVersion เสมอ (ข้อ 5) */
@Entity(
    tableName = "score_result",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["cycleId", "modelVersion"], unique = true)],
)
data class ScoreResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cycleId: Long,
    val rawPrediction: Double?,
    val worthScore: Double?,
    val modelVersion: String,
    val status: ScoreStatus,
    val reason: ScoreReason,
    val costUsed: Double?,
    val hoursUsed: Double?,
    val computedAt: Long,
)

/** พื้นที่จัดเก็บของรอบบิล (ค่าล่าสุดค่าเดียวต่อรอบ) — ข้อมูลประกอบ ยังไม่ใช้คำนวณคะแนน */
@Entity(
    tableName = "storage_usage",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class StorageUsageEntity(
    @PrimaryKey val cycleId: Long,
    val planGb: Double,
    val usedGb: Double,
    val source: StorageSource,
    val recordedAt: Long,
) {
    fun usage() = StorageUsage(planGb, usedGb)
}

/** โควตาและจำนวนวันที่ใช้บริการ AI ของรอบบิล (ผู้ใช้กรอก ค่าล่าสุดค่าเดียวต่อรอบ) — ยังไม่ใช้คำนวณคะแนน */
@Entity(
    tableName = "ai_quota",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class AiQuotaEntity(
    @PrimaryKey val cycleId: Long,
    val percent: Double,
    /** วันต่อเดือน รวมทุกเครื่อง, null = ไม่ได้กรอก */
    val activeDays: Int?,
    val recordedAt: Long,
) {
    fun quota() = AiQuota(percent, activeDays)
}

/** ฟีเจอร์ของแพ็กและมูลค่าต่อเดือนที่ผู้ใช้ให้ ในรอบบิลนี้ — ใช้ดูส่วนตัว ไม่ใช่ข้อมูลวิจัย */
@Entity(
    tableName = "feature_value",
    foreignKeys = [ForeignKey(
        entity = BillingCycleEntity::class, parentColumns = ["id"], childColumns = ["cycleId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("cycleId")],
)
data class FeatureValueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cycleId: Long,
    val name: String,
    val bahtPerMonth: Double,
    /** จำนวนครั้งต่อเดือน, null = ผู้ใช้ให้ราคาต่อเดือนเอง */
    val uses: Int?,
)
