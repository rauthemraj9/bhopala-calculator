package com.bhopala.hishob.data

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class CloudUser(
    val uid: String,
    val displayName: String,
    val email: String
)

enum class SyncStatus {
    GUEST,
    NOT_CONFIGURED,
    OFFLINE_PENDING,
    SYNCING,
    SYNCED,
    ERROR
}

data class SyncState(
    val status: SyncStatus = SyncStatus.GUEST,
    val message: String = "अतिथी मोड (फक्त फोनवर जतन)",
    val lastSyncedAt: Long = 0L,
    val isOnline: Boolean = false
)

/**
 * Offline-first Firebase Auth + Firestore synchronization engine.
 *
 * - If app/google-services.json is not bundled yet, stays safely in Guest mode with zero crashes.
 * - If user chooses not to sign in, all data remains locally in Room + DataStore.
 * - If user signs in with Google, edits work offline immediately and sync automatically when online.
 */
class CloudSyncManager(
    private val context: Context,
    private val database: AppDatabase,
    private val settingsStore: SettingsStore
) {
    private val syncMutex = Mutex()
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    private val _isConfigured = MutableStateFlow(checkFirebaseConfigured())
    val isConfigured: StateFlow<Boolean> = _isConfigured.asStateFlow()

    private val _currentUser = MutableStateFlow(readCurrentUser())
    val currentUser: StateFlow<CloudUser?> = _currentUser.asStateFlow()

    private val _syncState = MutableStateFlow(initialSyncState())
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun getWebClientId(): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId).takeIf { it.isNotBlank() } }.getOrNull()
    }

    private fun checkFirebaseConfigured(): Boolean {
        return runCatching {
            val hasApp = FirebaseApp.getApps(context).isNotEmpty()
            hasApp && getWebClientId() != null
        }.getOrDefault(false)
    }

    private fun authOrNull(): FirebaseAuth? {
        if (!_isConfigured.value) return null
        return runCatching { FirebaseAuth.getInstance() }.getOrNull()
    }

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!_isConfigured.value) return null
        return runCatching { FirebaseFirestore.getInstance() }.getOrNull()
    }

    private fun readCurrentUser(): CloudUser? {
        val fbUser = authOrNull()?.currentUser ?: return null
        return CloudUser(
            uid = fbUser.uid,
            displayName = fbUser.displayName?.takeIf { it.isNotBlank() } ?: "शेतकरी",
            email = fbUser.email ?: ""
        )
    }

    fun isOnline(): Boolean {
        return runCatching {
            val active = connectivityManager.activeNetwork ?: return false
            val caps = connectivityManager.getNetworkCapabilities(active) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(false)
    }

    private fun initialSyncState(): SyncState {
        return when {
            !_isConfigured.value -> SyncState(
                status = SyncStatus.NOT_CONFIGURED,
                message = "Firebase सेटअप बाकी — सध्या डेटा फोनवर सुरक्षित आहे",
                isOnline = isOnline()
            )
            _currentUser.value == null -> SyncState(
                status = SyncStatus.GUEST,
                message = "अतिथी मोड (फक्त फोनवर जतन)",
                isOnline = isOnline()
            )
            isOnline() -> SyncState(
                status = SyncStatus.SYNCED,
                message = "ऑनलाइन — सिंकसाठी तयार",
                isOnline = true
            )
            else -> SyncState(
                status = SyncStatus.OFFLINE_PENDING,
                message = "ऑफलाइन — इंटरनेट आल्यावर आपोआप सिंक होईल",
                isOnline = false
            )
        }
    }

    fun refreshConfigurationAndStatus(lastSyncedAt: Long, pendingSync: Boolean) {
        _isConfigured.value = checkFirebaseConfigured()
        _currentUser.value = readCurrentUser()
        val online = isOnline()
        val state = when {
            !_isConfigured.value -> SyncState(
                status = SyncStatus.NOT_CONFIGURED,
                message = "Firebase सेटअप बाकी — सध्या डेटा फोनवर सुरक्षित आहे",
                lastSyncedAt = lastSyncedAt,
                isOnline = online
            )
            _currentUser.value == null -> SyncState(
                status = SyncStatus.GUEST,
                message = "अतिथी मोड (फक्त फोनवर जतन)",
                lastSyncedAt = lastSyncedAt,
                isOnline = online
            )
            _syncState.value.status == SyncStatus.SYNCING -> _syncState.value.copy(isOnline = online)
            !online -> SyncState(
                status = SyncStatus.OFFLINE_PENDING,
                message = if (pendingSync) "ऑफलाइन — बदल इंटरनेट आल्यावर सिंक होतील" else "ऑफलाइन मोड सुरू",
                lastSyncedAt = lastSyncedAt,
                isOnline = false
            )
            pendingSync -> SyncState(
                status = SyncStatus.OFFLINE_PENDING,
                message = "बदल सिंक होणे बाकी आहे",
                lastSyncedAt = lastSyncedAt,
                isOnline = true
            )
            else -> SyncState(
                status = SyncStatus.SYNCED,
                message = "ऑनलाइन — डेटा क्लाउडवर सुरक्षित",
                lastSyncedAt = lastSyncedAt,
                isOnline = true
            )
        }
        _syncState.value = state
    }

    fun startNetworkMonitor(onBackOnline: () -> Unit) {
        if (networkCallback != null) return
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                if (_currentUser.value != null) {
                    _syncState.value = _syncState.value.copy(isOnline = true)
                    onBackOnline()
                }
            }

            override fun onLost(network: Network) {
                if (_currentUser.value != null) {
                    _syncState.value = _syncState.value.copy(
                        status = SyncStatus.OFFLINE_PENDING,
                        message = "ऑफलाइन — बदल इंटरनेट आल्यावर सिंक होतील",
                        isOnline = false
                    )
                }
            }
        }
        networkCallback = callback
        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager.registerNetworkCallback(request, callback)
        }
    }

    fun stopNetworkMonitor() {
        networkCallback?.let { cb ->
            runCatching { connectivityManager.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
    }

    fun getGoogleSignInIntent(): Intent? {
        val webClientId = getWebClientId() ?: return null
        if (!_isConfigured.value) return null
        return runCatching {
            val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(webClientId)
                .requestEmail()
                .build()
            GoogleSignIn.getClient(context, gso).signInIntent
        }.getOrNull()
    }

    suspend fun completeGoogleSignIn(data: Intent?): Result<CloudUser> = withContext(Dispatchers.IO) {
        runCatching {
            val auth = authOrNull() ?: error("Firebase अद्याप सेटअप केलेले नाही.")
            val account = GoogleSignIn.getSignedInAccountFromIntent(data).getResult(ApiException::class.java)
            val idToken = account.idToken ?: error("Google टोकन मिळाले नाही. पुन्हा प्रयत्न करा.")
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = auth.signInWithCredential(credential).await()
            val fbUser = result.user ?: error("साइन इन पूर्ण झाले नाही.")
            val cloudUser = CloudUser(
                uid = fbUser.uid,
                displayName = fbUser.displayName?.takeIf { it.isNotBlank() } ?: (account.displayName ?: "शेतकरी"),
                email = fbUser.email ?: (account.email ?: "")
            )
            _currentUser.value = cloudUser
            settingsStore.markPendingSync()
            _syncState.value = SyncState(
                status = if (isOnline()) SyncStatus.SYNCING else SyncStatus.OFFLINE_PENDING,
                message = if (isOnline()) "सिंक सुरू आहे..." else "साइन इन झाले — इंटरनेट आल्यावर डेटा सिंक होईल",
                isOnline = isOnline()
            )
            cloudUser
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        runCatching { authOrNull()?.signOut() }
        runCatching {
            getWebClientId()?.let { id ->
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(id)
                    .requestEmail()
                    .build()
                GoogleSignIn.getClient(context, gso).signOut().await()
            }
        }
        _currentUser.value = null
        _syncState.value = SyncState(
            status = if (_isConfigured.value) SyncStatus.GUEST else SyncStatus.NOT_CONFIGURED,
            message = "अतिथी मोड (डेटा फोनवर सुरक्षित आहे)",
            isOnline = isOnline()
        )
    }

    /**
     * Bidirectional offline-first sync with Firestore.
     * Safe to call repeatedly — concurrent calls are serialized via Mutex.
     */
    suspend fun syncNow(): Boolean = withContext(Dispatchers.IO) {
        val user = readCurrentUser()
        _currentUser.value = user
        if (!_isConfigured.value || user == null) return@withContext false

        val db = firestoreOrNull() ?: return@withContext false
        if (!isOnline()) {
            val s = settingsStore.getSnapshot()
            _syncState.value = SyncState(
                status = SyncStatus.OFFLINE_PENDING,
                message = "ऑफलाइन — इंटरनेट आल्यावर आपोआप सिंक होईल",
                lastSyncedAt = s.lastSyncedAt,
                isOnline = false
            )
            return@withContext false
        }

        syncMutex.withLock {
            val now = System.currentTimeMillis()
            val prevSettings = settingsStore.getSnapshot()
            _syncState.value = SyncState(
                status = SyncStatus.SYNCING,
                message = "डेटा सिंक होत आहे...",
                lastSyncedAt = prevSettings.lastSyncedAt,
                isOnline = true
            )

            try {
                val userRef = db.collection("users").document(user.uid)
                val batchDao = database.cropBatchDao()
                val ledgerDao = database.ledgerDao()
                val historyDao = database.lilavHistoryDao()

                val pendingDeletes = settingsStore.getPendingDeletions()
                val writeOps = mutableListOf<Pair<DocumentReference, Map<String, Any?>>>()

                // 1) Sync Crop Batches
                val batchesCol = userRef.collection("batches")
                val remoteBatchesSnap = batchesCol.get().await()
                val remoteBatchMap = remoteBatchesSnap.documents.associateBy { it.id }
                val localBatchMap = batchDao.getAll().associateBy { it.id }

                val syncedDelBatches = mutableSetOf<String>()
                pendingDeletes.batches.forEach { id ->
                    writeOps.add(batchesCol.document(id) to mapOf("deleted" to true, "updatedAt" to now))
                    syncedDelBatches.add(id)
                }

                // Remote -> Local
                remoteBatchesSnap.documents.forEach { doc ->
                    val id = doc.id
                    if (pendingDeletes.batches.contains(id) || pendingDeletes.dirtyBatches.contains(id)) return@forEach
                    val isDeleted = doc.getBoolean("deleted") == true
                    val remoteUpdated = doc.getLong("updatedAt") ?: doc.getLong("createdAt") ?: 0L
                    val local = localBatchMap[id]
                    if (isDeleted) {
                        if (local != null) batchDao.delete(local)
                    } else if (local == null || remoteUpdated > local.createdAt) {
                        val name = doc.getString("name") ?: return@forEach
                        batchDao.insert(
                            CropBatch(
                                id = id,
                                name = name,
                                plot = doc.getString("plot") ?: "",
                                area = doc.getString("area") ?: "",
                                startDate = doc.getString("startDate") ?: "",
                                durationDays = (doc.getLong("durationDays") ?: 90L).toInt().coerceAtLeast(1),
                                endDate = doc.getString("endDate"),
                                status = doc.getString("status") ?: "active",
                                targetCrates = doc.getLong("targetCrates")?.toInt(),
                                notes = doc.getString("notes"),
                                createdAt = doc.getLong("createdAt") ?: remoteUpdated.takeIf { it > 0 } ?: now
                            )
                        )
                    }
                }

                // Local -> Remote
                val syncedDirtyBatches = mutableSetOf<String>()
                batchDao.getAll().forEach { b ->
                    val rDoc = remoteBatchMap[b.id]
                    val remoteUpdated = rDoc?.getLong("updatedAt") ?: rDoc?.getLong("createdAt") ?: -1L
                    val remoteDeleted = rDoc?.getBoolean("deleted") == true
                    val isDirty = pendingDeletes.dirtyBatches.contains(b.id)
                    if (rDoc == null || isDirty || (!remoteDeleted && b.createdAt > remoteUpdated)) {
                        writeOps.add(
                            batchesCol.document(b.id) to mapOf(
                                "id" to b.id,
                                "name" to b.name,
                                "plot" to b.plot,
                                "area" to b.area,
                                "startDate" to b.startDate,
                                "durationDays" to b.durationDays,
                                "endDate" to b.endDate,
                                "status" to b.status,
                                "targetCrates" to b.targetCrates,
                                "notes" to b.notes,
                                "createdAt" to b.createdAt,
                                "updatedAt" to if (isDirty) now else b.createdAt,
                                "deleted" to false
                            )
                        )
                        if (isDirty) syncedDirtyBatches.add(b.id)
                    }
                }

                // 2) Sync Ledger Entries (Last-Write-Wins by updatedAt)
                val entriesCol = userRef.collection("entries")
                val remoteEntriesSnap = entriesCol.get().await()
                val remoteEntryMap = remoteEntriesSnap.documents.associateBy { it.id }
                val localEntryMap = ledgerDao.getAll().associateBy { it.id }

                val syncedDelEntries = mutableSetOf<String>()
                pendingDeletes.entries.forEach { id ->
                    writeOps.add(entriesCol.document(id) to mapOf("deleted" to true, "updatedAt" to now))
                    syncedDelEntries.add(id)
                }

                remoteEntriesSnap.documents.forEach { doc ->
                    val id = doc.id
                    if (pendingDeletes.entries.contains(id)) return@forEach
                    val isDeleted = doc.getBoolean("deleted") == true
                    val remoteUpdated = doc.getLong("updatedAt") ?: 0L
                    val local = localEntryMap[id]
                    if (isDeleted) {
                        if (local != null) ledgerDao.delete(local)
                    } else if (local == null || remoteUpdated > local.updatedAt) {
                        val type = doc.getString("type") ?: return@forEach
                        ledgerDao.insert(
                            LedgerEntry(
                                id = id,
                                batchId = doc.getString("batchId") ?: "",
                                type = type,
                                date = doc.getString("date") ?: "",
                                amount = doc.getDouble("amount") ?: 0.0,
                                category = doc.getString("category"),
                                crates = doc.getLong("crates")?.toInt(),
                                rate = doc.getDouble("rate"),
                                grade = doc.getString("grade"),
                                counterparty = doc.getString("counterparty"),
                                note = doc.getString("note"),
                                createdAt = doc.getLong("createdAt") ?: remoteUpdated.takeIf { it > 0 } ?: now,
                                updatedAt = remoteUpdated.takeIf { it > 0 } ?: now,
                                hamaliAmount = doc.getDouble("hamaliAmount"),
                                dalaliAmount = doc.getDouble("dalaliAmount"),
                                bhadaAmount = doc.getDouble("bhadaAmount"),
                                grossAmount = doc.getDouble("grossAmount")
                            )
                        )
                    }
                }

                ledgerDao.getAll().forEach { e ->
                    val rDoc = remoteEntryMap[e.id]
                    val remoteUpdated = rDoc?.getLong("updatedAt") ?: -1L
                    val remoteDeleted = rDoc?.getBoolean("deleted") == true
                    if (rDoc == null || (!remoteDeleted && e.updatedAt > remoteUpdated)) {
                        writeOps.add(
                            entriesCol.document(e.id) to mapOf(
                                "id" to e.id,
                                "batchId" to e.batchId,
                                "type" to e.type,
                                "date" to e.date,
                                "amount" to e.amount,
                                "category" to e.category,
                                "crates" to e.crates,
                                "rate" to e.rate,
                                "grade" to e.grade,
                                "counterparty" to e.counterparty,
                                "note" to e.note,
                                "createdAt" to e.createdAt,
                                "updatedAt" to e.updatedAt,
                                "hamaliAmount" to e.hamaliAmount,
                                "dalaliAmount" to e.dalaliAmount,
                                "bhadaAmount" to e.bhadaAmount,
                                "grossAmount" to e.grossAmount,
                                "deleted" to false
                            )
                        )
                    }
                }

                // 3) Sync Lilav Slip History
                val slipsCol = userRef.collection("lilav_history")
                val remoteSlipsSnap = slipsCol.get().await()
                val remoteSlipMap = remoteSlipsSnap.documents.associateBy { it.id }
                val localSlipMap = historyDao.getAll().associateBy { it.id }

                val syncedDelSlips = mutableSetOf<String>()
                pendingDeletes.slips.forEach { id ->
                    writeOps.add(slipsCol.document(id) to mapOf("deleted" to true, "updatedAt" to now))
                    syncedDelSlips.add(id)
                }

                remoteSlipsSnap.documents.forEach { doc ->
                    val id = doc.id
                    if (pendingDeletes.slips.contains(id)) return@forEach
                    val isDeleted = doc.getBoolean("deleted") == true
                    val local = localSlipMap[id]
                    if (isDeleted) {
                        if (local != null) historyDao.delete(local)
                    } else if (local == null) {
                        historyDao.insert(
                            LilavSlipRecord(
                                id = id,
                                date = doc.getString("date") ?: "",
                                calcVersion = doc.getString("calcVersion") ?: CalcVersion.SIMPLE.key,
                                totalCrates = (doc.getLong("totalCrates") ?: 0L).toInt(),
                                grossTotal = doc.getDouble("grossTotal") ?: 0.0,
                                hamaliTotal = doc.getDouble("hamaliTotal") ?: 0.0,
                                dalaliTotal = doc.getDouble("dalaliTotal") ?: 0.0,
                                bhadaTotal = doc.getDouble("bhadaTotal") ?: 0.0,
                                netTotal = doc.getDouble("netTotal") ?: 0.0,
                                summaryText = doc.getString("summaryText") ?: "",
                                createdAt = doc.getLong("createdAt") ?: now
                            )
                        )
                    }
                }

                historyDao.getAll().forEach { h ->
                    val rDoc = remoteSlipMap[h.id]
                    if (rDoc == null) {
                        writeOps.add(
                            slipsCol.document(h.id) to mapOf(
                                "id" to h.id,
                                "date" to h.date,
                                "calcVersion" to h.calcVersion,
                                "totalCrates" to h.totalCrates,
                                "grossTotal" to h.grossTotal,
                                "hamaliTotal" to h.hamaliTotal,
                                "dalaliTotal" to h.dalaliTotal,
                                "bhadaTotal" to h.bhadaTotal,
                                "netTotal" to h.netTotal,
                                "summaryText" to h.summaryText,
                                "createdAt" to h.createdAt,
                                "updatedAt" to h.createdAt,
                                "deleted" to false
                            )
                        )
                    }
                }

                // 4) Sync Settings (Last-Write-Wins + merge saved farmer names)
                val settingsDocRef = userRef.collection("meta").document("settings")
                val remoteSettingsSnap = settingsDocRef.get().await()
                val localSettings = settingsStore.getSnapshot()
                val remoteSettingsUpdated = remoteSettingsSnap.getLong("updatedAt") ?: 0L

                val remoteNames = (remoteSettingsSnap.get("savedFarmerNames") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                val mergedNames = (localSettings.savedFarmerNames + remoteNames)
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinctBy { it.lowercase() }
                    .takeLast(SettingsStore.MAX_SAVED_NAMES)

                if (remoteSettingsSnap.exists() && remoteSettingsUpdated > localSettings.settingsUpdatedAt) {
                    settingsStore.restoreFromBackup(
                        hamali = remoteSettingsSnap.getDouble("hamaliPerCrate"),
                        bhada = remoteSettingsSnap.getDouble("bhadaPerCrate"),
                        dalaliMode = remoteSettingsSnap.getString("dalaliMode")?.let { DalaliMode.fromKey(it) },
                        dalaliValue = remoteSettingsSnap.getDouble("dalaliValue"),
                        bhadaMode = remoteSettingsSnap.getString("bhadaMode")?.let { BhadaMode.fromKey(it) },
                        savedNames = mergedNames,
                        appMode = remoteSettingsSnap.getString("appMode")?.let { k -> AppMode.entries.find { it.key == k } },
                        fontScale = remoteSettingsSnap.getString("fontScale")?.let { k -> FontScalePref.entries.find { it.key == k } },
                        buttonSize = remoteSettingsSnap.getString("buttonSize")?.let { k -> ButtonSizePref.entries.find { it.key == k } },
                        themeAccent = remoteSettingsSnap.getString("themeAccent")?.let { k -> ThemeAccent.entries.find { it.key == k } },
                        showMathDetail = remoteSettingsSnap.getBoolean("showMathDetail"),
                        showGuideHints = remoteSettingsSnap.getBoolean("showGuideHints"),
                        updatedAtOverride = remoteSettingsUpdated
                    )
                } else {
                    val pushTime = localSettings.settingsUpdatedAt.takeIf { it > 0L } ?: now
                    writeOps.add(
                        settingsDocRef to mapOf(
                            "hamaliPerCrate" to localSettings.hamaliPerCrate,
                            "dalaliMode" to localSettings.dalaliMode.key,
                            "dalaliValue" to localSettings.dalaliValue,
                            "bhadaMode" to localSettings.bhadaMode.key,
                            "bhadaPerCrate" to localSettings.bhadaPerCrate,
                            "appMode" to localSettings.appMode.key,
                            "fontScale" to localSettings.fontScale.key,
                            "buttonSize" to localSettings.buttonSize.key,
                            "themeAccent" to localSettings.themeAccent.key,
                            "showMathDetail" to localSettings.showMathDetail,
                            "showGuideHints" to localSettings.showGuideHints,
                            "savedFarmerNames" to mergedNames,
                            "updatedAt" to pushTime
                        )
                    )
                }

                // Commit Firestore writes in safe chunks of <= 400 (Firestore limit is 500 per batch)
                writeOps.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { (ref, data) -> batch.set(ref, data, SetOptions.merge()) }
                    batch.commit().await()
                }

                settingsStore.clearPendingDeletions(syncedDelBatches, syncedDelEntries, syncedDelSlips, syncedDirtyBatches)
                settingsStore.markSynced(now)

                _syncState.value = SyncState(
                    status = SyncStatus.SYNCED,
                    message = "ऑनलाइन — नुकतेच सिंक झाले",
                    lastSyncedAt = now,
                    isOnline = true
                )
                true
            } catch (e: Exception) {
                _syncState.value = SyncState(
                    status = SyncStatus.ERROR,
                    message = "सिंक करताना अडचण आली (इंटरनेट तपासा)",
                    lastSyncedAt = prevSettings.lastSyncedAt,
                    isOnline = isOnline()
                )
                false
            }
        }
    }
}
