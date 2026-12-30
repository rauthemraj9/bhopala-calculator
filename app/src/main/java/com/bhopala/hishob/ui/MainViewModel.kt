package com.bhopala.hishob.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bhopala.hishob.BhopalaApp
import com.bhopala.hishob.data.AppSettings
import com.bhopala.hishob.data.CalcVersion
import com.bhopala.hishob.data.CropBatch
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.data.LedgerEntry
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val batches: List<CropBatch> = emptyList(),
    val entries: List<LedgerEntry> = emptyList()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BhopalaApp
    private val batchDao = app.database.cropBatchDao()
    private val ledgerDao = app.database.ledgerDao()
    private val settingsStore = app.settingsStore
    private val gson = Gson()

    val settings: StateFlow<AppSettings> = settingsStore.settingsFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        AppSettings()
    )

    val batches: StateFlow<List<CropBatch>> = batchDao.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val entries: StateFlow<List<LedgerEntry>> = ledgerDao.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _selectedDate = MutableStateFlow(todayIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    fun setSelectedDate(date: String) {
        _selectedDate.value = date
    }

    fun shiftSelectedDate(days: Int) {
        _selectedDate.value = shiftDate(_selectedDate.value, days)
    }

    fun updateDeductions(hamali: Double, bhada: Double) {
        viewModelScope.launch {
            settingsStore.setDeductions(hamali, bhada)
        }
    }

    fun setCalcVersion(version: CalcVersion) {
        viewModelScope.launch {
            settingsStore.setLastCalcVersion(version)
        }
    }

    fun saveFarmerName(name: String) {
        viewModelScope.launch {
            settingsStore.addSavedFarmerName(name)
        }
    }

    fun removeFarmerName(name: String) {
        viewModelScope.launch {
            settingsStore.removeSavedFarmerName(name)
        }
    }

    fun ensureSyncCode() {
        viewModelScope.launch {
            settingsStore.ensureSyncCode()
        }
    }

    fun saveEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            ledgerDao.insert(entry.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            ledgerDao.delete(entry)
        }
    }

    fun addIncomeFromLilav(
        farmerName: String,
        crates: Int,
        amount: Double,
        gradeCode: String?
    ) {
        if (amount <= 0.0) return
        val activeBatchId = batches.value.firstOrNull { it.status == "active" }?.id ?: ""
        val rate = if (crates > 0) amount / crates else null
        val entry = LedgerEntry(
            batchId = activeBatchId,
            type = "income",
            date = todayIso(),
            amount = amount,
            crates = crates.takeIf { it > 0 },
            rate = rate,
            grade = gradeCode,
            note = "लिलाव: $farmerName"
        )
        saveEntry(entry)
    }

    fun saveBatch(batch: CropBatch) {
        viewModelScope.launch {
            batchDao.insert(batch)
        }
    }

    fun deleteBatch(batch: CropBatch) {
        viewModelScope.launch {
            batchDao.delete(batch)
        }
    }

    fun shareText(context: Context, text: String, subject: String = "भोपळा लिलाव हिशोब") {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "WhatsApp वर पाठवा").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun exportCsvAndShare(context: Context) {
        viewModelScope.launch {
            val allEntries = ledgerDao.getAll()
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "bhopala_hishob_${todayIso()}.csv")
            val sb = StringBuilder()
            // UTF-8 BOM so Marathi opens correctly in Excel/Sheets
            sb.append('\uFEFF')
            sb.appendLine("तारीख,प्रकार,रक्कम (₹),क्रेट,दर (₹),दर्जा,श्रेणी,दुकान/मजूर,टीप")
            allEntries.forEach { e ->
                val typeMr = if (e.type == "income") "उत्पन्न" else "खर्च"
                val catMr = e.category?.let { ExpenseCategory.fromCode(it).labelMr } ?: ""
                val gradeMr = e.grade ?: ""
                val note = (e.note ?: "").replace(",", " ")
                val cp = (e.counterparty ?: "").replace(",", " ")
                sb.appendLine("${e.date},$typeMr,${e.amount},${e.crates ?: ""},${e.rate ?: ""},$gradeMr,$catMr,$cp,$note")
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "भोपळा हिशोब CSV")
        }
    }

    fun exportJsonBackupAndShare(context: Context) {
        viewModelScope.launch {
            val payload = BackupPayload(
                batches = batchDao.getAll(),
                entries = ledgerDao.getAll()
            )
            val json = gson.toJson(payload)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "bhopala_backup_${todayIso()}.json")
            file.writeText(json, Charsets.UTF_8)
            shareFile(context, file, "application/json", "भोपळा हिशोब बॅकअप")
        }
    }

    fun restoreFromJson(json: String, onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            try {
                val payload = gson.fromJson(json, BackupPayload::class.java)
                    ?: throw IllegalArgumentException("Invalid JSON")
                payload.batches.forEach { batchDao.insert(it) }
                payload.entries.forEach { ledgerDao.insert(it) }
                onResult(true, "बॅकअप यशस्वीरीत्या परत आला (${payload.entries.size} नोंदी)")
            } catch (e: Exception) {
                onResult(false, "बॅकअप फाइल वाचता आली नाही")
            }
        }
    }

    private fun shareFile(context: Context, file: File, mime: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    companion object {
        fun todayIso(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Calendar.getInstance().time)
        }

        fun shiftDate(iso: String, deltaDays: Int): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val cal = Calendar.getInstance()
            runCatching { cal.time = sdf.parse(iso) ?: cal.time }
            cal.add(Calendar.DAY_OF_YEAR, deltaDays)
            return sdf.format(cal.time)
        }

        fun daysSince(startIso: String): Int {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return runCatching {
                val start = sdf.parse(startIso)?.time ?: return 1
                val diff = System.currentTimeMillis() - start
                ((diff / (1000L * 60 * 60 * 24)) + 1).toInt().coerceAtLeast(1)
            }.getOrDefault(1)
        }
    }
}
