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
    CASH, // काउंटर रोख (हमाली वजा)
    RATE  // क्रेट दर (लिलाव दर)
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
    val amount: Double,
    val category: String? = null, // ExpenseCategory.code
    val crates: Int? = null,
    val rate: Double? = null,
    val grade: String? = null, // A, B, C, mixed
    val counterparty: String? = null, // expenses only
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
