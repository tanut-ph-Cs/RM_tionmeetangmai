package com.example.subsscription.domain

/** ประเภทบริการ (สรุปเค้าโครง ข้อ 2, 5) — เก็บไว้เสมอเพื่อขยายขอบเขตได้โดยไม่ต้องรื้อ */
enum class ServiceCategory { VIDEO, STORAGE, AI, FINANCE }

/** YEARLY บันทึกและแจ้งเตือนได้ แต่อยู่นอกขอบเขตการศึกษา (ข้อ 12) — ไม่มีแบบประเมิน คะแนน หรือการนับเวลาใช้งาน */
enum class BillingPeriod(val months: Long) { MONTHLY(1), YEARLY(12) }

enum class CostSource { MANUAL, RECEIPT_PARSED }

/** MANUAL_THIS_PHONE = กรอกเองรายวันสำหรับวันที่ดึงอัตโนมัติไม่ได้ (คัดจากหน้าเวลาหน้าจอของเครื่อง) */
enum class UsageSource { AUTO_ANDROID, MANUAL_OTHER_DEVICE, MANUAL_THIS_PHONE }

/** ความครบถ้วนของข้อมูลการใช้งาน: PARTIAL = ไม่ครบ จะไม่นำไปคำนวณคะแนน */
enum class Completeness { COMPLETE, ESTIMATED, PARTIAL }

enum class Intention { RENEW, CHANGE_PLAN, PAUSE, CANCEL, UNDECIDED }

/** ผลจริงหลังครบกำหนด (ข้อ 11) — UNKNOWN ห้ามแปลงเป็น 0/1 อัตโนมัติ */
enum class RenewalStatus { RENEWED, CHANGED_PLAN, PAUSED, CHURNED, AUTO_RENEW_OFF, UNKNOWN }

enum class ScoreStatus { OK, INSUFFICIENT_DATA, OUT_OF_SCOPE, FREE_TRIAL, NO_MODEL }

/** เหตุผลประกอบสถานะ — แสดงให้ผู้ใช้เห็นแทนการแสดงศูนย์ (ข้อ 5.6) */
enum class ScoreReason {
    NONE,
    FREE_OR_TRIAL,
    CATEGORY_NOT_IN_SCOPE,
    SHARED_NOT_SEPARABLE,
    BUNDLE_NOT_SEPARABLE,
    YEARLY_NOT_IN_SCOPE,
    NO_MODEL,
    NO_COST,
    BEFORE_EVALUATION_POINT,
    USAGE_NOT_COVERED,
    USAGE_PARTIAL,
}

enum class ResearchMode { HIDE_SCORE, SHOW_SCORE }

/** ที่มาของตัวเลขพื้นที่จัดเก็บ */
enum class StorageSource { MANUAL, GOOGLE_API }
