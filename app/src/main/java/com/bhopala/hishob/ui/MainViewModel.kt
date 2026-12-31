package com.bhopala.hishob.ui

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bhopala.hishob.BhopalaApp
import com.bhopala.hishob.data.AppMode
import com.bhopala.hishob.data.AppSettings
import com.bhopala.hishob.data.BhadaMode
import com.bhopala.hishob.data.ButtonSizePref
import com.bhopala.hishob.data.CalcVersion
import com.bhopala.hishob.data.CloudUser
import com.bhopala.hishob.data.CropBatch
import com.bhopala.hishob.data.DalaliMode
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.data.FontScalePref
import com.bhopala.hishob.data.Grade
import com.bhopala.hishob.data.InputMode
import com.bhopala.hishob.data.LedgerEntry
import com.bhopala.hishob.data.LilavSlipRecord
import com.bhopala.hishob.data.SyncState
import com.bhopala.hishob.data.ThemeAccent
import com.bhopala.hishob.ui.lilav.MatrixFarmerRow
import com.bhopala.hishob.ui.lilav.SimpleFarmerRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as BhopalaApp
    private val batchDao = app.database.cropBatchDao()
    private val ledgerDao = app.database.ledgerDao()
    private val historyDao = app.database.lilavHistoryDao()
    private val settingsStore = app.settingsStore
    private val cloudSync = app.cloudSyncManager

    val cloudConfigured: StateFlow<Boolean> = cloudSync.isConfigured
    val cloudUser: StateFlow<CloudUser?> = cloudSync.currentUser
    val syncState: StateFlow<SyncState> = cloudSync.syncState

    private var autoSyncJob: Job? = null

    init {
        viewModelScope.launch {
            val s = settingsStore.getSnapshot()
            cloudSync.refreshConfigurationAndStatus(s.lastSyncedAt, s.pendingSync)
            // Start watching connectivity so offline changes sync automatically once online
            cloudSync.startNetworkMonitor {
                scheduleAutoSync(delayMs = 800L)
            }
            // If already signed in and online on launch, sync once in background
            if (cloudSync.currentUser.value != null && cloudSync.isOnline()) {
                cloudSync.syncNow()
            }
        }
    }

    override fun onCleared() {
        cloudSync.stopNetworkMonitor()
        super.onCleared()
    }

    fun getGoogleSignInIntent(): Intent? = cloudSync.getGoogleSignInIntent()

    fun completeGoogleSignIn(data: Intent?, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val result = cloudSync.completeGoogleSignIn(data)
            result.onSuccess { user ->
                onResult("साइन इन झाले: ${user.displayName}")
                if (cloudSync.isOnline()) {
                    cloudSync.syncNow()
                }
            }.onFailure { err ->
                onResult(err.message ?: "साइन इन करता आले नाही")
            }
        }
    }

    fun signOutGoogle(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            autoSyncJob?.cancel()
            cloudSync.signOut()
            onDone()
        }
    }

    fun syncNowManual(onResult: (String) -> Unit = {}) {
        viewModelScope.launch {
            if (!cloudSync.isConfigured.value) {
                onResult("Firebase सेटअप बाकी आहे — सध्या डेटा फोनवर सुरक्षित आहे")
                return@launch
            }
            if (cloudSync.currentUser.value == null) {
                onResult("आधी Google ने साइन इन करा")
                return@launch
            }
            if (!cloudSync.isOnline()) {
                onResult("ऑफलाइन आहात — इंटरनेट आल्यावर आपोआप सिंक होईल")
                return@launch
            }
            val ok = cloudSync.syncNow()
            onResult(if (ok) "डेटा यशस्वीरित्या सिंक झाला" else "सिंक करताना अडचण आली")
        }
    }

    private fun scheduleAutoSync(delayMs: Long = 2500L) {
        if (cloudSync.currentUser.value == null || !cloudSync.isConfigured.value) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(delayMs)
            val s = settingsStore.getSnapshot()
            if (cloudSync.isOnline()) {
                cloudSync.syncNow()
            } else {
                cloudSync.refreshConfigurationAndStatus(s.lastSyncedAt, true)
            }
        }
    }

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

    val lilavHistory: StateFlow<List<LilavSlipRecord>> = historyDao.observeAll().stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _selectedDate = MutableStateFlow(todayIso())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    // --- Persistent Lilav Calculator State (survives tab switches, Settings & rotation) ---
    var simpleMode by mutableStateOf(InputMode.CASH)
    var simpleTotalCratesText by mutableStateOf("")
    var simpleValueText by mutableStateOf("")
    var simpleGradeCode by mutableStateOf(Grade.MIXED.code)
    val simpleRows = mutableStateListOf<SimpleFarmerRow>()

    var matrixMode by mutableStateOf(InputMode.RATE)
    var matrixValA by mutableStateOf("")
    var matrixValB by mutableStateOf("")
    var matrixValC by mutableStateOf("")
    val matrixRows = mutableStateListOf<MatrixFarmerRow>()

    var activeGradeIdx by mutableIntStateOf(0) // 0=A, 1=B, 2=C
    val detModes = mutableStateListOf(InputMode.RATE, InputMode.RATE, InputMode.RATE)
    val detValues = mutableStateListOf("", "", "")
    val detRowsA = mutableStateListOf<SimpleFarmerRow>()
    val detRowsB = mutableStateListOf<SimpleFarmerRow>()
    val detRowsC = mutableStateListOf<SimpleFarmerRow>()

    // Tracks which farmer rows were already saved to ledger in the current lot (prevents duplicates)
    val savedRowKeys = mutableStateListOf<String>()

    fun clearSavedRowKey(key: String) {
        savedRowKeys.remove(key)
    }

    fun clearSavedRowKeysWithPrefix(prefix: String) {
        savedRowKeys.removeAll { it.startsWith(prefix) }
    }

    fun markRowSaved(key: String) {
        if (!savedRowKeys.contains(key)) savedRowKeys.add(key)
    }

    fun clearCurrentLilav(version: CalcVersion) {
        when (version) {
            CalcVersion.SIMPLE -> {
                simpleTotalCratesText = ""
                simpleValueText = ""
                simpleGradeCode = Grade.MIXED.code
                simpleRows.clear()
                clearSavedRowKeysWithPrefix("simple:")
            }
            CalcVersion.MATRIX -> {
                matrixValA = ""
                matrixValB = ""
                matrixValC = ""
                matrixRows.clear()
                clearSavedRowKeysWithPrefix("matrix:")
            }
            CalcVersion.DETAILED -> {
                detValues[0] = ""; detValues[1] = ""; detValues[2] = ""
                detRowsA.clear(); detRowsB.clear(); detRowsC.clear()
                clearSavedRowKeysWithPrefix("det:")
            }
        }
    }

    fun setSelectedDate(date: String) {
        if (isValidIsoDate(date)) _selectedDate.value = date
    }

    fun shiftSelectedDate(days: Int) {
        _selectedDate.value = shiftDate(_selectedDate.value, days)
    }

    fun updateDeductions(
        hamali: Double,
        bhada: Double,
        dalaliMode: DalaliMode,
        dalaliValue: Double,
        bhadaMode: BhadaMode
    ) {
        viewModelScope.launch {
            settingsStore.setDeductions(hamali, bhada, dalaliMode, dalaliValue, bhadaMode)
            scheduleAutoSync()
        }
    }

    fun setCalcVersion(version: CalcVersion) {
        viewModelScope.launch { settingsStore.setLastCalcVersion(version) }
    }

    fun setAppMode(mode: AppMode) {
        viewModelScope.launch { settingsStore.setAppMode(mode); scheduleAutoSync() }
    }

    fun setFontScale(scale: FontScalePref) {
        viewModelScope.launch { settingsStore.setFontScale(scale); scheduleAutoSync() }
    }

    fun setButtonSize(size: ButtonSizePref) {
        viewModelScope.launch { settingsStore.setButtonSize(size); scheduleAutoSync() }
    }

    fun setThemeAccent(accent: ThemeAccent) {
        viewModelScope.launch { settingsStore.setThemeAccent(accent); scheduleAutoSync() }
    }

    fun setShowMathDetail(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowMathDetail(show); scheduleAutoSync() }
    }

    fun setShowGuideHints(show: Boolean) {
        viewModelScope.launch { settingsStore.setShowGuideHints(show); scheduleAutoSync() }
    }

    fun resetVisualSettings() {
        viewModelScope.launch { settingsStore.resetVisualSettings(); scheduleAutoSync() }
    }

    fun saveFarmerName(name: String) {
        viewModelScope.launch { settingsStore.addSavedFarmerName(name); scheduleAutoSync() }
    }

    fun removeFarmerName(name: String) {
        viewModelScope.launch { settingsStore.removeSavedFarmerName(name); scheduleAutoSync() }
    }

    fun ensureSyncCode() {
        viewModelScope.launch { settingsStore.ensureSyncCode() }
    }

    fun saveEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            ledgerDao.insert(entry.copy(updatedAt = System.currentTimeMillis()))
            settingsStore.markPendingSync()
            scheduleAutoSync()
        }
    }

    fun deleteEntry(entry: LedgerEntry) {
        viewModelScope.launch {
            ledgerDao.delete(entry)
            settingsStore.addDeletedEntryId(entry.id)
            scheduleAutoSync()
        }
    }

    fun saveLilavSlip(record: LilavSlipRecord) {
        viewModelScope.launch {
            historyDao.insert(record)
            settingsStore.markPendingSync()
            scheduleAutoSync()
        }
    }

    fun deleteLilavSlip(record: LilavSlipRecord) {
        viewModelScope.launch {
            historyDao.delete(record)
            settingsStore.addDeletedSlipId(record.id)
            scheduleAutoSync()
        }
    }

    fun addIncomeFromLilav(
        farmerName: String,
        crates: Int,
        netAmount: Double,
        gradeCode: String?,
        hamaliAmount: Double = 0.0,
        dalaliAmount: Double = 0.0,
        bhadaAmount: Double = 0.0,
        grossAmount: Double = 0.0,
        date: String = selectedDate.value
    ) {
        if (netAmount == 0.0 && crates <= 0) return
        val activeBatchId = batches.value.firstOrNull { it.status == "active" }?.id ?: ""
        val netRate = if (crates > 0) netAmount / crates else null
        val targetDate = if (isValidIsoDate(date)) date else todayIso()
        saveEntry(
            LedgerEntry(
                batchId = activeBatchId,
                type = "income",
                date = targetDate,
                amount = netAmount,
                crates = crates.takeIf { it > 0 },
                rate = netRate,
                grade = gradeCode,
                note = "लिलाव: $farmerName",
                hamaliAmount = hamaliAmount.takeIf { it > 0.0 },
                dalaliAmount = dalaliAmount.takeIf { it > 0.0 },
                bhadaAmount = bhadaAmount.takeIf { it > 0.0 },
                grossAmount = grossAmount.takeIf { it > 0.0 }
            )
        )
    }

    fun saveBatch(batch: CropBatch) {
        viewModelScope.launch {
            batchDao.insert(batch)
            settingsStore.addDirtyBatchId(batch.id)
            scheduleAutoSync()
        }
    }

    fun deleteBatch(batch: CropBatch) {
        viewModelScope.launch {
            batchDao.delete(batch)
            settingsStore.addDeletedBatchId(batch.id)
            scheduleAutoSync()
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

    fun exportCsvAndShare(context: Context, subset: List<LedgerEntry>? = null) {
        viewModelScope.launch {
            val allEntries = subset ?: ledgerDao.getAll()
            val batchNames = batchDao.getAll().associate { it.id to it.name }
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "bhopala_hishob_${todayIso()}.csv")
            val sb = StringBuilder()
            sb.append('\uFEFF')
            sb.appendLine("तारीख,प्रकार,निव्वळ रक्कम (₹),मूळ रक्कम (₹),हमाली (₹),दलाली (₹),भाडे (₹),क्रेट,दर (₹),दर्जा,पीक बॅच,श्रेणी,दुकान/मजूर,टीप")
            allEntries.forEach { e ->
                val typeMr = if (e.type == "income") "उत्पन्न" else "खर्च"
                val catMr = e.category?.let { ExpenseCategory.fromCode(it).labelMr } ?: ""
                val batchName = batchNames[e.batchId] ?: ""
                val row = listOf(
                    e.date,
                    typeMr,
                    formatCsvNumber(e.amount),
                    e.grossAmount?.let { formatCsvNumber(it) } ?: "",
                    e.hamaliAmount?.let { formatCsvNumber(it) } ?: "",
                    e.dalaliAmount?.let { formatCsvNumber(it) } ?: "",
                    e.bhadaAmount?.let { formatCsvNumber(it) } ?: "",
                    e.crates?.toString() ?: "",
                    e.rate?.let { formatCsvNumber(it) } ?: "",
                    e.grade ?: "",
                    batchName,
                    catMr,
                    e.counterparty ?: "",
                    e.note ?: ""
                )
                sb.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
            file.writeText(sb.toString(), Charsets.UTF_8)
            shareFile(context, file, "text/csv", "भोपळा हिशोब CSV")
        }
    }

    fun exportJsonBackupAndShare(context: Context) {
        viewModelScope.launch {
            val s = settings.value
            val root = JSONObject()
            root.put("version", 2)
            root.put("exportedAt", System.currentTimeMillis())

            val settingsObj = JSONObject().apply {
                put("hamaliPerCrate", s.hamaliPerCrate)
                put("dalaliMode", s.dalaliMode.key)
                put("dalaliValue", s.dalaliValue)
                put("bhadaMode", s.bhadaMode.key)
                put("bhadaPerCrate", s.bhadaPerCrate)
                put("appMode", s.appMode.key)
                put("fontScale", s.fontScale.key)
                put("buttonSize", s.buttonSize.key)
                put("themeAccent", s.themeAccent.key)
                put("showMathDetail", s.showMathDetail)
                put("showGuideHints", s.showGuideHints)
                put("savedFarmerNames", JSONArray(s.savedFarmerNames))
            }
            root.put("settings", settingsObj)

            val batchesArr = JSONArray()
            batchDao.getAll().forEach { b ->
                batchesArr.put(JSONObject().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("plot", b.plot)
                    put("area", b.area)
                    put("startDate", b.startDate)
                    put("durationDays", b.durationDays)
                    put("endDate", b.endDate ?: JSONObject.NULL)
                    put("status", b.status)
                    put("targetCrates", b.targetCrates ?: JSONObject.NULL)
                    put("notes", b.notes ?: JSONObject.NULL)
                    put("createdAt", b.createdAt)
                })
            }
            root.put("batches", batchesArr)

            val entriesArr = JSONArray()
            ledgerDao.getAll().forEach { e ->
                entriesArr.put(JSONObject().apply {
                    put("id", e.id)
                    put("batchId", e.batchId)
                    put("type", e.type)
                    put("date", e.date)
                    put("amount", e.amount)
                    put("category", e.category ?: JSONObject.NULL)
                    put("crates", e.crates ?: JSONObject.NULL)
                    put("rate", e.rate ?: JSONObject.NULL)
                    put("grade", e.grade ?: JSONObject.NULL)
                    put("counterparty", e.counterparty ?: JSONObject.NULL)
                    put("note", e.note ?: JSONObject.NULL)
                    put("createdAt", e.createdAt)
                    put("updatedAt", e.updatedAt)
                    put("hamaliAmount", e.hamaliAmount ?: JSONObject.NULL)
                    put("dalaliAmount", e.dalaliAmount ?: JSONObject.NULL)
                    put("bhadaAmount", e.bhadaAmount ?: JSONObject.NULL)
                    put("grossAmount", e.grossAmount ?: JSONObject.NULL)
                })
            }
            root.put("entries", entriesArr)

            val historyArr = JSONArray()
            historyDao.getAll().forEach { h ->
                historyArr.put(JSONObject().apply {
                    put("id", h.id)
                    put("date", h.date)
                    put("calcVersion", h.calcVersion)
                    put("totalCrates", h.totalCrates)
                    put("grossTotal", h.grossTotal)
                    put("hamaliTotal", h.hamaliTotal)
                    put("dalaliTotal", h.dalaliTotal)
                    put("bhadaTotal", h.bhadaTotal)
                    put("netTotal", h.netTotal)
                    put("summaryText", h.summaryText)
                    put("createdAt", h.createdAt)
                })
            }
            root.put("lilavHistory", historyArr)

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val file = File(dir, "bhopala_backup_${todayIso()}.json")
            file.writeText(root.toString(), Charsets.UTF_8)
            shareFile(context, file, "application/json", "भोपळा हिशोब बॅकअप")
        }
    }

    fun importJsonBackup(context: Context, uri: Uri, onResult: (String) -> Unit) {
        viewModelScope.launch {
            val resultMsg = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: return@runCatching "फाइल वाचता आली नाही"
                    val root = JSONObject(raw)
                    var batchCount = 0
                    var entryCount = 0
                    var slipCount = 0

                    root.optJSONArray("batches")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val id = o.optString("id")
                            val name = o.optString("name")
                            if (id.isBlank() || name.isBlank()) continue
                            batchDao.insert(
                                CropBatch(
                                    id = id,
                                    name = name,
                                    plot = o.optString("plot", ""),
                                    area = o.optString("area", ""),
                                    startDate = o.optString("startDate", todayIso()),
                                    durationDays = o.optInt("durationDays", 90).coerceAtLeast(1),
                                    endDate = o.optNullableString("endDate"),
                                    status = o.optString("status", "active"),
                                    targetCrates = if (o.isNull("targetCrates")) null else o.optInt("targetCrates"),
                                    notes = o.optNullableString("notes"),
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                            batchCount++
                        }
                    }

                    root.optJSONArray("entries")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val id = o.optString("id")
                            val type = o.optString("type")
                            if (id.isBlank() || (type != "income" && type != "expense")) continue
                            ledgerDao.insert(
                                LedgerEntry(
                                    id = id,
                                    batchId = o.optString("batchId", ""),
                                    type = type,
                                    date = o.optString("date", todayIso()),
                                    amount = o.optDouble("amount", 0.0),
                                    category = o.optNullableString("category"),
                                    crates = if (o.isNull("crates")) null else o.optInt("crates"),
                                    rate = o.optNullableDouble("rate"),
                                    grade = o.optNullableString("grade"),
                                    counterparty = o.optNullableString("counterparty"),
                                    note = o.optNullableString("note"),
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                                    hamaliAmount = o.optNullableDouble("hamaliAmount"),
                                    dalaliAmount = o.optNullableDouble("dalaliAmount"),
                                    bhadaAmount = o.optNullableDouble("bhadaAmount"),
                                    grossAmount = o.optNullableDouble("grossAmount")
                                )
                            )
                            entryCount++
                        }
                    }

                    root.optJSONArray("lilavHistory")?.let { arr ->
                        for (i in 0 until arr.length()) {
                            val o = arr.optJSONObject(i) ?: continue
                            val id = o.optString("id")
                            if (id.isBlank()) continue
                            historyDao.insert(
                                LilavSlipRecord(
                                    id = id,
                                    date = o.optString("date", todayIso()),
                                    calcVersion = o.optString("calcVersion", CalcVersion.SIMPLE.key),
                                    totalCrates = o.optInt("totalCrates", 0),
                                    grossTotal = o.optDouble("grossTotal", 0.0),
                                    hamaliTotal = o.optDouble("hamaliTotal", 0.0),
                                    dalaliTotal = o.optDouble("dalaliTotal", 0.0),
                                    bhadaTotal = o.optDouble("bhadaTotal", 0.0),
                                    netTotal = o.optDouble("netTotal", 0.0),
                                    summaryText = o.optString("summaryText", ""),
                                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                                )
                            )
                            slipCount++
                        }
                    }

                    root.optJSONObject("settings")?.let { s ->
                        val names = s.optJSONArray("savedFarmerNames")?.let { arr ->
                            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
                        }
                        settingsStore.restoreFromBackup(
                            hamali = s.optNullableDouble("hamaliPerCrate"),
                            bhada = s.optNullableDouble("bhadaPerCrate"),
                            dalaliMode = s.optNullableString("dalaliMode")?.let { DalaliMode.fromKey(it) },
                            dalaliValue = s.optNullableDouble("dalaliValue"),
                            bhadaMode = s.optNullableString("bhadaMode")?.let { BhadaMode.fromKey(it) },
                            savedNames = names,
                            appMode = s.optNullableString("appMode")?.let { k -> AppMode.entries.find { it.key == k } },
                            fontScale = s.optNullableString("fontScale")?.let { k -> FontScalePref.entries.find { it.key == k } },
                            buttonSize = s.optNullableString("buttonSize")?.let { k -> ButtonSizePref.entries.find { it.key == k } },
                            themeAccent = s.optNullableString("themeAccent")?.let { k -> ThemeAccent.entries.find { it.key == k } },
                            showMathDetail = if (s.has("showMathDetail")) s.optBoolean("showMathDetail") else null,
                            showGuideHints = if (s.has("showGuideHints")) s.optBoolean("showGuideHints") else null
                        )
                    }

                    "बॅकअप परत आला: $batchCount पिके, $entryCount नोंदी" + (if (slipCount > 0) ", $slipCount स्लिप" else "")
                }.getOrElse {
                    "चुकीची किंवा खराब बॅकअप फाइल"
                }
            }
            onResult(resultMsg)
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

    private fun JSONObject.optNullableString(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        return if (needsQuotes) "\"${value.replace("\"", "\"\"")}\"" else value
    }

    private fun formatCsvNumber(value: Double): String {
        return String.format(Locale.ROOT, "%.2f", value).trimEnd('0').trimEnd('.')
    }

    companion object {
        private fun isoFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            isLenient = false
        }

        fun todayIso(): String = isoFormat().format(Calendar.getInstance().time)

        fun isValidIsoDate(iso: String): Boolean {
            if (!iso.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return false
            return runCatching { isoFormat().parse(iso) != null }.getOrDefault(false)
        }

        fun shiftDate(iso: String, deltaDays: Int): String {
            val sdf = isoFormat()
            val cal = Calendar.getInstance()
            runCatching { cal.time = sdf.parse(iso) ?: cal.time }
            cal.add(Calendar.DAY_OF_YEAR, deltaDays)
            return sdf.format(cal.time)
        }

        fun daysSince(startIso: String): Int {
            val sdf = isoFormat()
            return runCatching {
                val parsed = sdf.parse(startIso) ?: return 1
                val startCal = Calendar.getInstance().apply {
                    time = parsed
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val todayCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val diffDays = (todayCal.timeInMillis - startCal.timeInMillis) / (1000L * 60 * 60 * 24)
                (diffDays + 1).toInt().coerceAtLeast(1)
            }.getOrDefault(1)
        }

        fun isoToUtcMillis(iso: String): Long {
            val utcFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
                isLenient = false
            }
            return runCatching {
                utcFormat.parse(iso)?.time ?: System.currentTimeMillis()
            }.getOrDefault(System.currentTimeMillis())
        }

        fun utcMillisToIso(millis: Long): String {
            val utcFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
            return utcFormat.format(java.util.Date(millis))
        }
    }
}
