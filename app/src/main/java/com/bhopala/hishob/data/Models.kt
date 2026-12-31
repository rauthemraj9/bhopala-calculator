package com.bhopala.hishob.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class EntryType {
    INCOME, EXPENSE
}

enum class Grade(val code: String, val labelMr: String, val shortLabelMr: String) {
    A("A", "A चांगला", "A"),
    B("B", "B वाकडा", "B"),
    C("C", "C बदला", "C"),
    MIXED("mixed", "मिक्स", "मिक्स");

    companion object {
        fun fromCode(code: String?): Grade? = entries.find { it.code.equals(code, ignoreCase = true) }
    }
}

enum class ExpenseCategory(val code: String, val labelMr: String, val hintMr: String) {
    INSECTICIDE("insecticide", "फवारणी", "कीटकनाशक / बुरशीनाशक"),
    FERTILIZER("fertilizer", "खत", "युरिया, डीएपी, पोटॅश, शेणखत"),
    MATERIALS("materials", "साहित्य", "तार, बांबू, दोरी, मल्चिंग, बियाणे"),
    LABOR("labor", "मजुरी", "तोडणी, बांधणी, खुरपणी"),
    IRRIGATION("irrigation", "डिझेल/भाडे", "पंप डिझेल, वीज, गाडी भाडे"),
    OTHER("other", "इतर", "क्रेट, हमाली, किरकोळ");

    companion object {
        fun fromCode(code: String?): ExpenseCategory =
            entries.find { it.code.equals(code, ignoreCase = true) } ?: OTHER
    }
}

enum class CalcVersion(val key: String, val labelMr: String) {
    SIMPLE("simple", "सोपा"),
    MATRIX("matrix", "तक्ता"),
    DETAILED("detailed", "तपशील");

    companion object {
        fun fromKey(key: String?): CalcVersion = entries.find { it.key == key } ?: SIMPLE
    }
}

enum class InputMode {
    CASH, // काउंटर रोख (हमाली व दलाली वजा)
    RATE  // क्रेट दर (लिलाव दर)
}

enum class DalaliMode(val key: String, val labelMr: String) {
    PERCENT("percent", "टक्केवारी (%)"),
    PER_CRATE("per_crate", "प्रति क्रेट (₹)");

    companion object {
        fun fromKey(key: String?): DalaliMode = entries.find { it.key == key } ?: PERCENT
    }
}

enum class BhadaMode(val key: String, val labelMr: String) {
    PER_CRATE("per_crate", "प्रति क्रेट (₹)"),
    FLAT_TRIP("flat_trip", "एकूण गाडी भाडे (₹)");

    companion object {
        fun fromKey(key: String?): BhadaMode = entries.find { it.key == key } ?: PER_CRATE
    }
}

@Entity(tableName = "crop_batches")
data class CropBatch(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val name: String,
    val plot: String = "",
    val area: String = "",
    val startDate: String, // YYYY-MM-DD
    val durationDays: Int = 90,
    val endDate: String? = null,
    val status: String = "active", // active / harvested
    val targetCrates: Int? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "ledger_entries")
data class LedgerEntry(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val batchId: String = "",
    val type: String, // "income" or "expense"
    val date: String, // YYYY-MM-DD
    val amount: Double, // Final net income (after deductions) or expense amount
    val category: String? = null, // ExpenseCategory.code
    val crates: Int? = null,
    val rate: Double? = null,
    val grade: String? = null, // A, B, C, mixed
    val counterparty: String? = null, // expenses only
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    // Deduction metadata (nullable for backwards compatibility with v1 rows)
    val hamaliAmount: Double? = null,
    val dalaliAmount: Double? = null,
    val bhadaAmount: Double? = null,
    val grossAmount: Double? = null
)

@Entity(tableName = "lilav_history")
data class LilavSlipRecord(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val date: String,
    val calcVersion: String,
    val totalCrates: Int,
    val grossTotal: Double,
    val hamaliTotal: Double,
    val dalaliTotal: Double,
    val bhadaTotal: Double,
    val netTotal: Double,
    val summaryText: String,
    val createdAt: Long = System.currentTimeMillis()
)
