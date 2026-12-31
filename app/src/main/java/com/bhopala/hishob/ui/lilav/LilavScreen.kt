@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.bhopala.hishob.ui.lilav

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.AppMode
import com.bhopala.hishob.data.BhadaMode
import com.bhopala.hishob.data.CalcVersion
import com.bhopala.hishob.data.DalaliMode
import com.bhopala.hishob.data.Grade
import com.bhopala.hishob.data.InputMode
import com.bhopala.hishob.data.LilavSlipRecord
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.domain.LotCalculation
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.ClayRedSoft
import com.bhopala.hishob.ui.theme.EarthyAmber
import com.bhopala.hishob.ui.theme.EarthyAmberSoft
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextCharcoal
import com.bhopala.hishob.ui.theme.TextMuted
import java.util.UUID
import kotlin.math.abs

data class SimpleFarmerRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val crates: Int = 0,
    val paid: Boolean = false
)

data class MatrixFarmerRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val cratesA: Int = 0,
    val cratesB: Int = 0,
    val cratesC: Int = 0,
    val paid: Boolean = false
)

@Composable
fun LilavScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val selectedDate by vm.selectedDate.collectAsState()
    val history by vm.lilavHistory.collectAsState()
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val btnHeight = settings.buttonSize.minHeightDp.dp
    val showHints = settings.showGuideHints
    val showMath = settings.showMathDetail
    val canSaveToLedger = settings.appMode == AppMode.FULL

    val hamali = settings.hamaliPerCrate
    val dalaliMode = settings.dalaliMode
    val dalaliValue = settings.dalaliValue
    val bhadaMode = settings.bhadaMode
    val bhada = settings.bhadaPerCrate

    var showRateDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var editRemoveNames by remember { mutableStateOf(false) }

    // Active lot totals for bottom deduction summary card
    val activeLotSummary: LotCalculation = when (settings.lastCalcVersion) {
        CalcVersion.SIMPLE -> {
            val manual = vm.simpleTotalCratesText.toIntOrNull() ?: 0
            val sumF = vm.simpleRows.sumOf { it.crates }
            val totalCrates = if (manual > 0) manual else sumF
            LilavMath.calculateLot(
                totalCrates = totalCrates,
                inputMode = vm.simpleMode,
                enteredValue = vm.simpleValueText.toDoubleOrNull() ?: 0.0,
                hamaliPerCrate = hamali,
                bhadaPerCrate = bhada,
                bhadaMode = bhadaMode,
                dalaliMode = dalaliMode,
                dalaliValue = dalaliValue
            )
        }
        CalcVersion.MATRIX -> {
            val totA = vm.matrixRows.sumOf { it.cratesA }
            val totB = vm.matrixRows.sumOf { it.cratesB }
            val totC = vm.matrixRows.sumOf { it.cratesC }
            val allCrates = totA + totB + totC
            val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
            val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode
            val lotA = LilavMath.calculateLot(totA, vm.matrixMode, vm.matrixValA.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val lotB = LilavMath.calculateLot(totB, vm.matrixMode, vm.matrixValB.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val lotC = LilavMath.calculateLot(totC, vm.matrixMode, vm.matrixValC.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
            val totalBhada = lotA.bhadaTotal + lotB.bhadaTotal + lotC.bhadaTotal
            val anyInput = lotA.hasEnteredValue || lotB.hasEnteredValue || lotC.hasEnteredValue
            LotCalculation(
                totalCrates = allCrates,
                hamaliPerCrate = hamali,
                dalaliMode = dalaliMode,
                dalaliValue = dalaliValue,
                bhadaMode = bhadaMode,
                bhadaValue = bhada,
                bhadaPerCrate = if (allCrates > 0) totalBhada / allCrates else 0.0,
                hamaliTotal = lotA.hamaliTotal + lotB.hamaliTotal + lotC.hamaliTotal,
                dalaliTotal = lotA.dalaliTotal + lotB.dalaliTotal + lotC.dalaliTotal,
                bhadaTotal = totalBhada,
                grossTotal = lotA.grossTotal + lotB.grossTotal + lotC.grossTotal,
                cashAfterHamali = totalCash,
                rateAfterHamali = if (allCrates > 0) totalCash / allCrates else 0.0,
                netPerCrate = if (allCrates > 0 && anyInput) (totalCash - totalBhada) / allCrates else 0.0,
                hasEnteredValue = anyInput
            )
        }
        CalcVersion.DETAILED -> {
            val totA = vm.detRowsA.sumOf { it.crates }
            val totB = vm.detRowsB.sumOf { it.crates }
            val totC = vm.detRowsC.sumOf { it.crates }
            val allCrates = totA + totB + totC
            val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
            val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode
            val lotA = LilavMath.calculateLot(totA, vm.detModes[0], vm.detValues[0].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val lotB = LilavMath.calculateLot(totB, vm.detModes[1], vm.detValues[1].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val lotC = LilavMath.calculateLot(totC, vm.detModes[2], vm.detValues[2].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
            val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
            val totalBhada = lotA.bhadaTotal + lotB.bhadaTotal + lotC.bhadaTotal
            val anyInput = lotA.hasEnteredValue || lotB.hasEnteredValue || lotC.hasEnteredValue
            LotCalculation(
                totalCrates = allCrates,
                hamaliPerCrate = hamali,
                dalaliMode = dalaliMode,
                dalaliValue = dalaliValue,
                bhadaMode = bhadaMode,
                bhadaValue = bhada,
                bhadaPerCrate = if (allCrates > 0) totalBhada / allCrates else 0.0,
                hamaliTotal = lotA.hamaliTotal + lotB.hamaliTotal + lotC.hamaliTotal,
                dalaliTotal = lotA.dalaliTotal + lotB.dalaliTotal + lotC.dalaliTotal,
                bhadaTotal = totalBhada,
                grossTotal = lotA.grossTotal + lotB.grossTotal + lotC.grossTotal,
                cashAfterHamali = totalCash,
                rateAfterHamali = if (allCrates > 0) totalCash / allCrates else 0.0,
                netPerCrate = if (allCrates > 0 && anyInput) (totalCash - totalBhada) / allCrates else 0.0,
                hasEnteredValue = anyInput
            )
        }
    }

    fun currentSlipText(): String {
        return when (settings.lastCalcVersion) {
            CalcVersion.SIMPLE -> {
                val gLabel = Grade.fromCode(vm.simpleGradeCode)?.labelMr
                LilavMath.buildSimpleSlip(
                    date = selectedDate,
                    lot = activeLotSummary,
                    rows = vm.simpleRows.filter { it.crates > 0 }.map { Triple(it.name, it.crates, it.paid) },
                    gradeLabel = gLabel
                )
            }
            CalcVersion.MATRIX -> {
                val totA = vm.matrixRows.sumOf { it.cratesA }
                val totB = vm.matrixRows.sumOf { it.cratesB }
                val totC = vm.matrixRows.sumOf { it.cratesC }
                val allCrates = totA + totB + totC
                val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
                val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode
                val lotA = LilavMath.calculateLot(totA, vm.matrixMode, vm.matrixValA.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                val lotB = LilavMath.calculateLot(totB, vm.matrixMode, vm.matrixValB.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                val lotC = LilavMath.calculateLot(totC, vm.matrixMode, vm.matrixValC.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                LilavMath.buildMatrixSlip(
                    date = selectedDate,
                    lotA = lotA,
                    lotB = lotB,
                    lotC = lotC,
                    rows = vm.matrixRows.map { LilavMath.MatrixSlipRow(it.name, it.cratesA, it.cratesB, it.cratesC, it.paid) }
                )
            }
            CalcVersion.DETAILED -> {
                val totA = vm.detRowsA.sumOf { it.crates }
                val totB = vm.detRowsB.sumOf { it.crates }
                val totC = vm.detRowsC.sumOf { it.crates }
                val allCrates = totA + totB + totC
                val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
                val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode
                val lotA = LilavMath.calculateLot(totA, vm.detModes[0], vm.detValues[0].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                val lotB = LilavMath.calculateLot(totB, vm.detModes[1], vm.detValues[1].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                val lotC = LilavMath.calculateLot(totC, vm.detModes[2], vm.detValues[2].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)

                val merged = linkedMapOf<String, LilavMath.MatrixSlipRow>()
                fun merge(list: List<SimpleFarmerRow>, grade: String) {
                    list.forEach { r ->
                        if (r.crates > 0) {
                            val k = r.name.trim().lowercase()
                            val prev = merged[k] ?: LilavMath.MatrixSlipRow(r.name, 0, 0, 0, true)
                            merged[k] = when (grade) {
                                "A" -> prev.copy(cratesA = prev.cratesA + r.crates, paid = prev.paid && r.paid)
                                "B" -> prev.copy(cratesB = prev.cratesB + r.crates, paid = prev.paid && r.paid)
                                else -> prev.copy(cratesC = prev.cratesC + r.crates, paid = prev.paid && r.paid)
                            }
                        }
                    }
                }
                merge(vm.detRowsA, "A")
                merge(vm.detRowsB, "B")
                merge(vm.detRowsC, "C")
                LilavMath.buildMatrixSlip(
                    date = selectedDate,
                    lotA = lotA,
                    lotB = lotB,
                    lotC = lotC,
                    rows = merged.values.toList()
                )
            }
        }
    }

    fun saveSlipSnapshot() {
        if (activeLotSummary.totalCrates <= 0 || !activeLotSummary.hasEnteredValue) {
            Toast.makeText(context, "आधी क्रेट आणि दर/रोख भरा", Toast.LENGTH_SHORT).show()
            return
        }
        vm.saveLilavSlip(
            LilavSlipRecord(
                date = selectedDate,
                calcVersion = settings.lastCalcVersion.key,
                totalCrates = activeLotSummary.totalCrates,
                grossTotal = activeLotSummary.grossTotal,
                hamaliTotal = activeLotSummary.hamaliTotal,
                dalaliTotal = activeLotSummary.dalaliTotal,
                bhadaTotal = activeLotSummary.bhadaTotal,
                netTotal = activeLotSummary.netLotTotal,
                summaryText = currentSlipText()
            )
        )
        Toast.makeText(context, "स्लिप इतिहासात जतन झाली", Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clean Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "भोपळा हिशोब",
                    style = MaterialTheme.typography.headlineSmall,
                    color = primary
                )
                Text(
                    text = LilavMath.deductionHeaderLine(hamali, dalaliMode, dalaliValue, bhadaMode, bhada),
                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = TextMuted,
                    modifier = Modifier.clickable { showRateDialog = true }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                IconButton(onClick = { showHistoryDialog = true }) {
                    Icon(AppIcons.History, contentDescription = "मागील स्लिप", tint = primary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = { showClearConfirm = true }) {
                    Icon(AppIcons.Refresh, contentDescription = "रिकामे करा", tint = ClayRed, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("lilav_slip", currentSlipText()))
                    Toast.makeText(context, "स्लिप कॉपी झाली", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(AppIcons.Copy, contentDescription = "कॉपी करा", tint = primary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = { vm.shareText(context, currentSlipText()) }) {
                    Icon(AppIcons.Share, contentDescription = "शेअर करा", tint = primary, modifier = Modifier.size(21.dp))
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज", tint = TextCharcoal, modifier = Modifier.size(21.dp))
                }
            }
        }

        // 3-Segment Calculator Switcher
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CalcVersion.entries.forEachIndexed { idx, ver ->
                SegmentedButton(
                    selected = settings.lastCalcVersion == ver,
                    onClick = { vm.setCalcVersion(ver) },
                    shape = SegmentedButtonDefaults.itemShape(idx, CalcVersion.entries.size)
                ) {
                    Text(ver.labelMr, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (showHints) {
            val hintText = when (settings.lastCalcVersion) {
                CalcVersion.SIMPLE -> "एकाच लिलावासाठी सर्वात सोपा हिशोब — क्रेट व पैसे टाका, लगेच दर मिळतो."
                CalcVersion.MATRIX -> "A, B, C तिन्ही दर्जे एकाच स्क्रीनवर — प्रत्येक शेतकऱ्याचे क्रेट वेगवेगळे टाका."
                CalcVersion.DETAILED -> "प्रत्येक दर्जाचा वेगळा स्वतंत्र हिशोब आणि खाली सर्वांची एकत्र बेरीज."
            }
            Text(
                text = hintText,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }

        when (settings.lastCalcVersion) {
            CalcVersion.SIMPLE -> {
                SimpleCalculatorSection(
                    mode = vm.simpleMode,
                    onModeChange = {
                        vm.simpleMode = it
                        vm.clearSavedRowKeysWithPrefix("simple:")
                    },
                    totalCratesText = vm.simpleTotalCratesText,
                    onTotalCratesChange = {
                        vm.simpleTotalCratesText = it
                        vm.clearSavedRowKeysWithPrefix("simple:")
                    },
                    valueText = vm.simpleValueText,
                    onValueChange = {
                        vm.simpleValueText = it
                        vm.clearSavedRowKeysWithPrefix("simple:")
                    },
                    gradeCode = vm.simpleGradeCode,
                    onGradeChange = { vm.simpleGradeCode = it },
                    hamali = hamali,
                    dalaliMode = dalaliMode,
                    dalaliValue = dalaliValue,
                    bhadaMode = bhadaMode,
                    bhada = bhada,
                    rows = vm.simpleRows,
                    savedRowKeys = vm.savedRowKeys,
                    savedPrefix = "simple:",
                    onRowChanged = { id -> vm.clearSavedRowKey("simple:$id") },
                    savedNames = settings.savedFarmerNames,
                    editRemoveNames = editRemoveNames,
                    onToggleEditRemove = { editRemoveNames = !editRemoveNames },
                    onRemoveSavedName = { vm.removeFarmerName(it) },
                    onAddFarmer = { name ->
                        vm.saveFarmerName(name)
                        if (vm.simpleRows.none { it.name.equals(name, ignoreCase = true) }) {
                            vm.simpleRows.add(SimpleFarmerRow(name = name))
                        }
                    },
                    onSaveToLedger = if (canSaveToLedger) { row, lot ->
                        val ratio = if (lot.totalCrates > 0) row.crates.toDouble() / lot.totalCrates else 0.0
                        vm.addIncomeFromLilav(
                            farmerName = row.name,
                            crates = row.crates,
                            netAmount = lot.farmerNet(row.crates),
                            gradeCode = vm.simpleGradeCode,
                            hamaliAmount = lot.hamaliTotal * ratio,
                            dalaliAmount = lot.dalaliTotal * ratio,
                            bhadaAmount = lot.bhadaTotal * ratio,
                            grossAmount = lot.grossTotal * ratio,
                            date = selectedDate
                        )
                        vm.markRowSaved("simple:${row.id}")
                        Toast.makeText(context, "${row.name} चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    } else null,
                    onSaveAllToLedger = if (canSaveToLedger) { lot ->
                        var added = 0
                        vm.simpleRows.filter { it.crates > 0 }.forEach { row ->
                            val key = "simple:${row.id}"
                            if (!vm.savedRowKeys.contains(key)) {
                                val ratio = if (lot.totalCrates > 0) row.crates.toDouble() / lot.totalCrates else 0.0
                                vm.addIncomeFromLilav(
                                    farmerName = row.name,
                                    crates = row.crates,
                                    netAmount = lot.farmerNet(row.crates),
                                    gradeCode = vm.simpleGradeCode,
                                    hamaliAmount = lot.hamaliTotal * ratio,
                                    dalaliAmount = lot.dalaliTotal * ratio,
                                    bhadaAmount = lot.bhadaTotal * ratio,
                                    grossAmount = lot.grossTotal * ratio,
                                    date = selectedDate
                                )
                                vm.markRowSaved(key)
                                added++
                            }
                        }
                        if (added > 0) {
                            Toast.makeText(context, "$added शेतकरी हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, "सर्व नोंदी आधीच जोडलेल्या आहेत", Toast.LENGTH_SHORT).show()
                        }
                    } else null,
                    showHints = showHints,
                    showMath = showMath,
                    btnHeight = btnHeight,
                    primary = primary,
                    primarySoft = primarySoft
                )
            }

            CalcVersion.MATRIX -> {
                EasyMatrixSection(
                    mode = vm.matrixMode,
                    onModeChange = {
                        vm.matrixMode = it
                        vm.clearSavedRowKeysWithPrefix("matrix:")
                    },
                    valA = vm.matrixValA, onValAChange = { vm.matrixValA = it; vm.clearSavedRowKeysWithPrefix("matrix:") },
                    valB = vm.matrixValB, onValBChange = { vm.matrixValB = it; vm.clearSavedRowKeysWithPrefix("matrix:") },
                    valC = vm.matrixValC, onValCChange = { vm.matrixValC = it; vm.clearSavedRowKeysWithPrefix("matrix:") },
                    hamali = hamali,
                    dalaliMode = dalaliMode,
                    dalaliValue = dalaliValue,
                    bhadaMode = bhadaMode,
                    bhada = bhada,
                    rows = vm.matrixRows,
                    savedRowKeys = vm.savedRowKeys,
                    onRowChanged = { id -> vm.clearSavedRowKey("matrix:$id") },
                    savedNames = settings.savedFarmerNames,
                    editRemoveNames = editRemoveNames,
                    onToggleEditRemove = { editRemoveNames = !editRemoveNames },
                    onRemoveSavedName = { vm.removeFarmerName(it) },
                    onAddFarmer = { name ->
                        vm.saveFarmerName(name)
                        if (vm.matrixRows.none { it.name.equals(name, ignoreCase = true) }) {
                            vm.matrixRows.add(MatrixFarmerRow(name = name))
                        }
                    },
                    onSaveToLedger = if (canSaveToLedger) { r, lotA, lotB, lotC ->
                        val tc = r.cratesA + r.cratesB + r.cratesC
                        val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
                        val rA = if (lotA.totalCrates > 0) r.cratesA.toDouble() / lotA.totalCrates else 0.0
                        val rB = if (lotB.totalCrates > 0) r.cratesB.toDouble() / lotB.totalCrates else 0.0
                        val rC = if (lotC.totalCrates > 0) r.cratesC.toDouble() / lotC.totalCrates else 0.0
                        val gradeCode = when {
                            r.cratesA > 0 && r.cratesB == 0 && r.cratesC == 0 -> "A"
                            r.cratesB > 0 && r.cratesA == 0 && r.cratesC == 0 -> "B"
                            r.cratesC > 0 && r.cratesA == 0 && r.cratesB == 0 -> "C"
                            else -> "mixed"
                        }
                        vm.addIncomeFromLilav(
                            farmerName = r.name,
                            crates = tc,
                            netAmount = net,
                            gradeCode = gradeCode,
                            hamaliAmount = lotA.hamaliTotal * rA + lotB.hamaliTotal * rB + lotC.hamaliTotal * rC,
                            dalaliAmount = lotA.dalaliTotal * rA + lotB.dalaliTotal * rB + lotC.dalaliTotal * rC,
                            bhadaAmount = lotA.bhadaTotal * rA + lotB.bhadaTotal * rB + lotC.bhadaTotal * rC,
                            grossAmount = lotA.grossTotal * rA + lotB.grossTotal * rB + lotC.grossTotal * rC,
                            date = selectedDate
                        )
                        vm.markRowSaved("matrix:${r.id}")
                        Toast.makeText(context, "${r.name} चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    } else null,
                    showHints = showHints,
                    showMath = showMath,
                    btnHeight = btnHeight,
                    primary = primary,
                    primarySoft = primarySoft
                )
            }

            CalcVersion.DETAILED -> {
                val activeList = when (vm.activeGradeIdx) { 0 -> vm.detRowsA; 1 -> vm.detRowsB; else -> vm.detRowsC }
                val counts = listOf(vm.detRowsA.sumOf { it.crates }, vm.detRowsB.sumOf { it.crates }, vm.detRowsC.sumOf { it.crates })
                val allCrates = counts.sum()
                val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
                val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode
                val gradeCode = listOf("A", "B", "C")[vm.activeGradeIdx]
                val prefix = "det:$gradeCode:"

                val labels = listOf("A (${counts[0]})", "B (${counts[1]})", "C (${counts[2]})")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    labels.forEachIndexed { idx, lbl ->
                        SegmentedButton(
                            selected = vm.activeGradeIdx == idx,
                            onClick = { vm.activeGradeIdx = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(lbl, fontWeight = FontWeight.SemiBold) }
                    }
                }
                SimpleCalculatorSection(
                    mode = vm.detModes[vm.activeGradeIdx],
                    onModeChange = {
                        vm.detModes[vm.activeGradeIdx] = it
                        vm.clearSavedRowKeysWithPrefix(prefix)
                    },
                    totalCratesText = counts[vm.activeGradeIdx].takeIf { it > 0 }?.toString() ?: "",
                    onTotalCratesChange = {},
                    valueText = vm.detValues[vm.activeGradeIdx],
                    onValueChange = {
                        vm.detValues[vm.activeGradeIdx] = it
                        vm.clearSavedRowKeysWithPrefix(prefix)
                    },
                    gradeCode = gradeCode,
                    onGradeChange = {},
                    hamali = hamali,
                    dalaliMode = dalaliMode,
                    dalaliValue = dalaliValue,
                    bhadaMode = effBhadaMode,
                    bhada = perLotBhada,
                    rows = activeList,
                    savedRowKeys = vm.savedRowKeys,
                    savedPrefix = prefix,
                    onRowChanged = { id -> vm.clearSavedRowKey("$prefix$id") },
                    savedNames = settings.savedFarmerNames,
                    editRemoveNames = editRemoveNames,
                    onToggleEditRemove = { editRemoveNames = !editRemoveNames },
                    onRemoveSavedName = { vm.removeFarmerName(it) },
                    onAddFarmer = { name ->
                        vm.saveFarmerName(name)
                        if (activeList.none { it.name.equals(name, ignoreCase = true) }) {
                            activeList.add(SimpleFarmerRow(name = name))
                        }
                    },
                    onSaveToLedger = if (canSaveToLedger) { row, lot ->
                        val ratio = if (lot.totalCrates > 0) row.crates.toDouble() / lot.totalCrates else 0.0
                        vm.addIncomeFromLilav(
                            farmerName = row.name,
                            crates = row.crates,
                            netAmount = lot.farmerNet(row.crates),
                            gradeCode = gradeCode,
                            hamaliAmount = lot.hamaliTotal * ratio,
                            dalaliAmount = lot.dalaliTotal * ratio,
                            bhadaAmount = lot.bhadaTotal * ratio,
                            grossAmount = lot.grossTotal * ratio,
                            date = selectedDate
                        )
                        vm.markRowSaved("$prefix${row.id}")
                        Toast.makeText(context, "${row.name} चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    } else null,
                    onSaveAllToLedger = null,
                    totalCratesReadOnly = true,
                    showGradePicker = false,
                    showHints = showHints,
                    showMath = showMath,
                    btnHeight = btnHeight,
                    primary = primary,
                    primarySoft = primarySoft
                )

                // Combined Summary Card across A + B + C
                if (allCrates > 0) {
                    val lotA = LilavMath.calculateLot(counts[0], vm.detModes[0], vm.detValues[0].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                    val lotB = LilavMath.calculateLot(counts[1], vm.detModes[1], vm.detValues[1].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                    val lotC = LilavMath.calculateLot(counts[2], vm.detModes[2], vm.detValues[2].toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
                    val allCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
                    val allBhada = lotA.bhadaTotal + lotB.bhadaTotal + lotC.bhadaTotal
                    val allNet = allCash - allBhada
                    val merged = linkedMapOf<String, Pair<String, Double>>()
                    fun merge(list: List<SimpleFarmerRow>, rate: Double) {
                        list.forEach { r ->
                            if (r.crates > 0) {
                                val k = r.name.trim().lowercase()
                                val prev = merged[k]
                                merged[k] = (prev?.first ?: r.name) to ((prev?.second ?: 0.0) + r.crates * rate)
                            }
                        }
                    }
                    merge(vm.detRowsA, lotA.netPerCrate)
                    merge(vm.detRowsB, lotB.netPerCrate)
                    merge(vm.detRowsC, lotC.netPerCrate)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = primarySoft),
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("एकूण वाटप (A + B + C)", fontWeight = FontWeight.Bold, color = primary)
                            merged.values.forEach { (name, net) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name, fontWeight = FontWeight.Medium)
                                    Text(
                                        LilavMath.formatRs(net),
                                        style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                                        color = if (net >= 0) primary else ClayRed
                                    )
                                }
                            }
                            HorizontalDivider(color = primary.copy(alpha = 0.2f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("काउंटर रोख (हमाली/दलाली वजा)", color = TextMuted)
                                Text(LilavMath.formatRs(allCash), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("पिकअप भाडे ($allCrates क्रेट)", color = ClayRed)
                                Text(LilavMath.formatRs(allBhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("शेतकऱ्यांत एकूण वाटप", fontWeight = FontWeight.Bold, color = primary)
                                Text(
                                    LilavMath.formatRs(allNet),
                                    style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                                    color = if (allNet >= 0) primary else ClayRed
                                )
                            }
                        }
                    }
                }
            }
        }

        // Save Slip Snapshot Button
        if (activeLotSummary.totalCrates > 0 && activeLotSummary.hasEnteredValue) {
            OutlinedButton(
                onClick = { saveSlipSnapshot() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(AppIcons.History, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("ही स्लिप इतिहासात जतन करा", fontWeight = FontWeight.Bold, color = primary)
            }
        }

        // Bottom Deductions Summary Card (Hamali, Dalali & Bhada)
        val usingCashMode = when (settings.lastCalcVersion) {
            CalcVersion.SIMPLE -> vm.simpleMode == InputMode.CASH
            CalcVersion.MATRIX -> vm.matrixMode == InputMode.CASH
            CalcVersion.DETAILED -> vm.detModes[vm.activeGradeIdx] == InputMode.CASH
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("वजावट माहिती (हमाली, दलाली, भाडे)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showRateDialog = true }) {
                        Text("दर बदला", color = primary, fontWeight = FontWeight.Bold)
                    }
                }
                if (usingCashMode) {
                    Surface(color = EarthyAmberSoft, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "टीप: रोख मोडमध्ये हमाली/दलाली आधीच वजा मानली जाते. फक्त पिकअप भाडे रोखेतून वजा केले जाते.",
                            style = MaterialTheme.typography.labelMedium,
                            color = EarthyAmber,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("हमाली", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            "${LilavMath.formatRs(hamali)}/क्रेट",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = ClayRed
                        )
                        if (activeLotSummary.totalCrates > 0) {
                            Text("एकूण: ${LilavMath.formatRs(activeLotSummary.hamaliTotal)}", style = TabularNumberStyle.copy(fontSize = 11.sp), color = TextMuted)
                        }
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("दलाली / अडत", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            if (dalaliValue > 0) LilavMath.formatDalaliLabel(dalaliMode, dalaliValue) else "बंद",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = if (dalaliValue > 0) ClayRed else TextMuted
                        )
                        if (dalaliValue > 0 && activeLotSummary.hasEnteredValue) {
                            Text("एकूण: ${LilavMath.formatRs(activeLotSummary.dalaliTotal)}", style = TabularNumberStyle.copy(fontSize = 11.sp), color = TextMuted)
                        }
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("पिकअप भाडे", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            if (bhadaMode == BhadaMode.PER_CRATE) "${LilavMath.formatRs(bhada)}/क्रेट" else "${LilavMath.formatRs(bhada)} गाडी",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = ClayRed
                        )
                        if (activeLotSummary.totalCrates > 0) {
                            Text(
                                "एकूण: ${LilavMath.formatRs(activeLotSummary.bhadaTotal)}",
                                style = TabularNumberStyle.copy(fontSize = 11.sp),
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("हिशोब रिकामा करायचा का?") },
            text = { Text("या टॅबमधील सर्व भरलेले क्रेट, दर आणि शेतकरी नावे पुसली जातील.") },
            confirmButton = {
                Button(
                    onClick = {
                        vm.clearCurrentLilav(settings.lastCalcVersion)
                        showClearConfirm = false
                        Toast.makeText(context, "हिशोब रिकामा केला", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClayRed)
                ) { Text("हो, रिकामा करा") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("रद्द करा") } }
        )
    }

    if (showRateDialog) {
        QuickRateEditDialog(
            initialHamali = hamali,
            initialDalaliMode = dalaliMode,
            initialDalaliValue = dalaliValue,
            initialBhadaMode = bhadaMode,
            initialBhada = bhada,
            onDismiss = { showRateDialog = false },
            onSave = { h, b, dm, dv, bm ->
                vm.updateDeductions(h, b, dm, dv, bm)
                showRateDialog = false
                Toast.makeText(context, "हमाली, दलाली व भाडे दर जतन झाले", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showHistoryDialog) {
        SlipHistoryDialog(
            records = history,
            primary = primary,
            onCopy = { text ->
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("lilav_slip", text))
                Toast.makeText(context, "स्लिप कॉपी झाली", Toast.LENGTH_SHORT).show()
            },
            onShare = { text -> vm.shareText(context, text) },
            onDelete = { rec -> vm.deleteLilavSlip(rec) },
            onDismiss = { showHistoryDialog = false }
        )
    }
}

@Composable
private fun SimpleCalculatorSection(
    mode: InputMode,
    onModeChange: (InputMode) -> Unit,
    totalCratesText: String,
    onTotalCratesChange: (String) -> Unit,
    valueText: String,
    onValueChange: (String) -> Unit,
    gradeCode: String,
    onGradeChange: (String) -> Unit,
    hamali: Double,
    dalaliMode: DalaliMode,
    dalaliValue: Double,
    bhadaMode: BhadaMode,
    bhada: Double,
    rows: MutableList<SimpleFarmerRow>,
    savedRowKeys: List<String>,
    savedPrefix: String,
    onRowChanged: (String) -> Unit,
    savedNames: List<String>,
    editRemoveNames: Boolean,
    onToggleEditRemove: () -> Unit,
    onRemoveSavedName: (String) -> Unit,
    onAddFarmer: (String) -> Unit,
    onSaveToLedger: ((SimpleFarmerRow, LotCalculation) -> Unit)?,
    onSaveAllToLedger: ((LotCalculation) -> Unit)?,
    totalCratesReadOnly: Boolean = false,
    showGradePicker: Boolean = true,
    showHints: Boolean,
    showMath: Boolean,
    btnHeight: Dp,
    primary: Color,
    primarySoft: Color
) {
    val sumFarmerCrates = rows.sumOf { it.crates }
    val manualCrates = totalCratesText.toIntOrNull() ?: 0
    val effectiveCrates = if (manualCrates > 0) manualCrates else sumFarmerCrates
    val enteredVal = valueText.toDoubleOrNull() ?: 0.0
    val lot = LilavMath.calculateLot(effectiveCrates, mode, enteredVal, hamali, bhada, bhadaMode, dalaliMode, dalaliValue)
    var newName by remember { mutableStateOf("") }

    if (showHints) {
        StepBadge("१. क्रेट आणि पैसे टाका", primary)
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("रोख (हमाली वजा)", fontSize = 13.sp) }
        SegmentedButton(
            selected = mode == InputMode.RATE,
            onClick = { onModeChange(InputMode.RATE) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("क्रेट दर (मूळ)", fontSize = 13.sp) }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = totalCratesText,
            onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) onTotalCratesChange(v) },
            label = { Text("एकूण क्रेट") },
            placeholder = { Text(if (totalCratesReadOnly) "खाली नावे जोडा" else "उदा. 20") },
            readOnly = totalCratesReadOnly,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = valueText,
            onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(v) },
            label = { Text(if (mode == InputMode.CASH) "काउंटर रोख (₹)" else "१ क्रेट दर (₹)") },
            placeholder = { Text(if (mode == InputMode.CASH) "उदा. 4000" else "उदा. 200") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.25f)
        )
    }

    if (showGradePicker) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("दर्जा:", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Grade.entries.forEach { g ->
                FilterChip(
                    selected = gradeCode == g.code,
                    onClick = { onGradeChange(g.code) },
                    label = { Text(g.labelMr) }
                )
            }
        }
    }

    if (!totalCratesReadOnly && manualCrates > 0 && sumFarmerCrates > 0 && manualCrates != sumFarmerCrates) {
        val diff = manualCrates - sumFarmerCrates
        val diffAmt = if (lot.hasEnteredValue) " (${LilavMath.formatRs(diff * lot.netPerCrate)})" else ""
        Surface(color = EarthyAmberSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "तफावत: एकूण क्रेट $manualCrates, शेतकरी बेरीज $sumFarmerCrates → ${abs(diff)} क्रेट ${if (diff > 0) "वाटायचे बाकी" else "जास्त"}$diffAmt",
                color = EarthyAmber,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    // Instant Result Card
    Card(
        colors = CardDefaults.cardColors(containerColor = primarySoft),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("१ क्रेटला हातात मिळणारे रुपये (भाडे वजा)", style = MaterialTheme.typography.labelMedium, color = primary)
            Text(
                text = LilavMath.formatRs(lot.netPerCrate),
                style = TabularNumberStyle.copy(fontSize = 36.sp, fontWeight = FontWeight.Bold),
                color = if (lot.netPerCrate < 0) ClayRed else primary
            )
            HorizontalDivider(color = primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCol("काउंटर रोख", LilavMath.formatRs(lot.cashAfterHamali), TextCharcoal)
                MetricCol("भाड्याआधी दर", LilavMath.formatRs(lot.rateAfterHamali), TextCharcoal)
                MetricCol("एकूण भाडे", LilavMath.formatRs(lot.bhadaTotal), ClayRed)
            }
            if (lot.hasEnteredValue && (lot.grossTotal > 0.0 || lot.dalaliTotal > 0.0)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricCol("मूळ विक्री", LilavMath.formatRs(lot.grossTotal), TextMuted)
                    if (lot.hamaliTotal > 0.0) MetricCol("हमाली", LilavMath.formatRs(lot.hamaliTotal), ClayRed)
                    if (lot.dalaliTotal > 0.0) MetricCol("दलाली", LilavMath.formatRs(lot.dalaliTotal), ClayRed)
                }
            }
            if (showMath && lot.totalCrates > 0 && lot.hasEnteredValue) {
                Surface(color = CardWhite, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    val mathText = if (mode == InputMode.RATE) {
                        val dalaliPart = if (lot.dalaliTotal > 0.0) " - दलाली ${LilavMath.formatRs(lot.dalaliTotal)}" else ""
                        "${LilavMath.formatRs(lot.grossTotal)} - हमाली ${LilavMath.formatRs(lot.hamaliTotal)}$dalaliPart = ${LilavMath.formatRs(lot.cashAfterHamali)} ÷ ${lot.totalCrates} = ${LilavMath.formatRs(lot.rateAfterHamali)} - भाडे ${LilavMath.formatRs(lot.bhadaPerCrate)} = ${LilavMath.formatRs(lot.netPerCrate)}/क्रेट"
                    } else {
                        "${LilavMath.formatRs(lot.cashAfterHamali)} ÷ ${lot.totalCrates} क्रेट = ${LilavMath.formatRs(lot.rateAfterHamali)} → भाडे ${LilavMath.formatRs(lot.bhadaPerCrate)} वजा = ${LilavMath.formatRs(lot.netPerCrate)}/क्रेट"
                    }
                    Text(
                        text = mathText,
                        style = TabularNumberStyle.copy(fontSize = 11.sp),
                        color = TextMuted,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
    }

    if (showHints) {
        StepBadge("२. शेतकऱ्यांत पैसे वाटा (ऐच्छिक)", primary)
    }

    SavedNamesBar(
        savedNames = savedNames,
        editRemoveNames = editRemoveNames,
        onToggleEditRemove = onToggleEditRemove,
        onAddName = onAddFarmer,
        onRemoveName = onRemoveSavedName,
        primary = primary
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text("शेतकऱ्याचे नाव लिहा") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val n = newName.trim()
                if (n.isNotEmpty()) { onAddFarmer(n); newName = "" }
            },
            colors = ButtonDefaults.buttonColors(containerColor = primary),
            modifier = Modifier.height(btnHeight)
        ) {
            Icon(AppIcons.Add, contentDescription = "जोडा", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("जोडा", fontWeight = FontWeight.Bold)
        }
    }

    rows.forEachIndexed { idx, row ->
        val net = lot.farmerNet(row.crates)
        val isSaved = savedRowKeys.contains("$savedPrefix${row.id}")
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, if (row.paid) primary.copy(alpha = 0.45f) else CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (row.crates > 0) {
                            Text(
                                "${row.crates} क्रेट · भाडे ${LilavMath.formatRs(lot.farmerBhada(row.crates))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                    }
                    Text(
                        text = LilavMath.formatRs(net),
                        style = TabularNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = if (net < 0) ClayRed else primary
                    )
                    IconButton(onClick = {
                        onRowChanged(row.id)
                        rows.removeAt(idx)
                    }) {
                        Icon(AppIcons.Delete, contentDescription = "काढा", tint = ClayRed, modifier = Modifier.size(20.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrateStepper(
                        value = row.crates,
                        btnHeight = btnHeight,
                        accent = primary,
                        accentSoft = primarySoft,
                        onChange = {
                            onRowChanged(row.id)
                            rows[idx] = row.copy(crates = it)
                        }
                    )
                    Spacer(Modifier.weight(1f))
                    FilterChip(
                        selected = row.paid,
                        onClick = { rows[idx] = row.copy(paid = !row.paid) },
                        label = { Text(if (row.paid) "दिले ✓" else "बाकी", fontSize = 11.sp) }
                    )
                    if (row.crates > 0 && lot.hasEnteredValue && onSaveToLedger != null) {
                        OutlinedButton(
                            onClick = { if (!isSaved) onSaveToLedger(row, lot) },
                            enabled = !isSaved
                        ) {
                            Text(
                                if (isSaved) "जोडले ✓" else "हिशोबात",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (isSaved) TextMuted else primary
                            )
                        }
                    }
                }
            }
        }
    }

    if (onSaveAllToLedger != null && lot.hasEnteredValue && rows.any { it.crates > 0 }) {
        Button(
            onClick = { onSaveAllToLedger(lot) },
            colors = ButtonDefaults.buttonColors(containerColor = primary),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(AppIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("सर्व शेतकरी हिशोबात जोडा", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EasyMatrixSection(
    mode: InputMode,
    onModeChange: (InputMode) -> Unit,
    valA: String, onValAChange: (String) -> Unit,
    valB: String, onValBChange: (String) -> Unit,
    valC: String, onValCChange: (String) -> Unit,
    hamali: Double,
    dalaliMode: DalaliMode,
    dalaliValue: Double,
    bhadaMode: BhadaMode,
    bhada: Double,
    rows: MutableList<MatrixFarmerRow>,
    savedRowKeys: List<String>,
    onRowChanged: (String) -> Unit,
    savedNames: List<String>,
    editRemoveNames: Boolean,
    onToggleEditRemove: () -> Unit,
    onRemoveSavedName: (String) -> Unit,
    onAddFarmer: (String) -> Unit,
    onSaveToLedger: ((MatrixFarmerRow, LotCalculation, LotCalculation, LotCalculation) -> Unit)?,
    showHints: Boolean,
    showMath: Boolean,
    btnHeight: Dp,
    primary: Color,
    primarySoft: Color
) {
    val totA = rows.sumOf { it.cratesA }
    val totB = rows.sumOf { it.cratesB }
    val totC = rows.sumOf { it.cratesC }
    val allCrates = totA + totB + totC
    val perLotBhada = if (bhadaMode == BhadaMode.FLAT_TRIP && allCrates > 0) bhada / allCrates else bhada
    val effBhadaMode = if (bhadaMode == BhadaMode.FLAT_TRIP) BhadaMode.PER_CRATE else bhadaMode

    val lotA = LilavMath.calculateLot(totA, mode, valA.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
    val lotB = LilavMath.calculateLot(totB, mode, valB.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
    val lotC = LilavMath.calculateLot(totC, mode, valC.toDoubleOrNull() ?: 0.0, hamali, perLotBhada, effBhadaMode, dalaliMode, dalaliValue)
    var newName by remember { mutableStateOf("") }

    if (showHints) {
        StepBadge("१. A, B, C दर्जाची किंमत टाका", primary)
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.RATE,
            onClick = { onModeChange(InputMode.RATE) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("दरानुसार (मूळ ₹)") }
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("रोख (हमाली वजा)") }
    }

    val fieldLabel = if (mode == InputMode.RATE) "१ क्रेट दर (₹)" else "काउंटर रोख (₹)"
    GradeRowCard("A", "चांगला", valA, onValAChange, fieldLabel, totA, lotA, primary, primarySoft)
    GradeRowCard("B", "वाकडा", valB, onValBChange, fieldLabel, totB, lotB, EarthyAmber, EarthyAmberSoft)
    GradeRowCard("C", "बदला", valC, onValCChange, fieldLabel, totC, lotC, ClayRed, ClayRedSoft)

    if (showHints) {
        StepBadge("२. शेतकरी जोडा आणि त्यांचे क्रेट टाका", primary)
    }

    SavedNamesBar(savedNames, editRemoveNames, onToggleEditRemove, onAddFarmer, onRemoveSavedName, primary)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text("शेतकऱ्याचे नाव लिहा") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val n = newName.trim()
                if (n.isNotEmpty()) { onAddFarmer(n); newName = "" }
            },
            colors = ButtonDefaults.buttonColors(containerColor = primary),
            modifier = Modifier.height(btnHeight)
        ) {
            Icon(AppIcons.Add, contentDescription = "जोडा", modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("जोडा", fontWeight = FontWeight.Bold)
        }
    }

    rows.forEachIndexed { idx, r ->
        val tc = r.cratesA + r.cratesB + r.cratesC
        val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
        val bhadaForFarmer = lotA.farmerBhada(r.cratesA) + lotB.farmerBhada(r.cratesB) + lotC.farmerBhada(r.cratesC)
        val isSaved = savedRowKeys.contains("matrix:${r.id}")
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, if (r.paid) primary.copy(alpha = 0.45f) else CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "एकूण $tc क्रेट · भाडे ${LilavMath.formatRs(bhadaForFarmer)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    Text(
                        LilavMath.formatRs(net),
                        style = TabularNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = if (net < 0) ClayRed else primary
                    )
                    IconButton(onClick = {
                        onRowChanged(r.id)
                        rows.removeAt(idx)
                    }) {
                        Icon(AppIcons.Delete, contentDescription = "काढा", tint = ClayRed, modifier = Modifier.size(20.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledGradeCrateField("A चांगला", r.cratesA, primary, Modifier.weight(1f)) {
                        onRowChanged(r.id); rows[idx] = r.copy(cratesA = it)
                    }
                    LabeledGradeCrateField("B वाकडा", r.cratesB, EarthyAmber, Modifier.weight(1f)) {
                        onRowChanged(r.id); rows[idx] = r.copy(cratesB = it)
                    }
                    LabeledGradeCrateField("C बदला", r.cratesC, ClayRed, Modifier.weight(1f)) {
                        onRowChanged(r.id); rows[idx] = r.copy(cratesC = it)
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = r.paid,
                        onClick = { rows[idx] = r.copy(paid = !r.paid) },
                        label = { Text(if (r.paid) "दिले ✓" else "बाकी", fontSize = 11.sp) }
                    )
                    if (tc > 0 && onSaveToLedger != null && (lotA.hasEnteredValue || lotB.hasEnteredValue || lotC.hasEnteredValue)) {
                        OutlinedButton(
                            onClick = { if (!isSaved) onSaveToLedger(r, lotA, lotB, lotC) },
                            enabled = !isSaved
                        ) {
                            Text(
                                if (isSaved) "जोडले ✓" else "हिशोबात जोडा",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSaved) TextMuted else primary
                            )
                        }
                    }
                }
            }
        }
    }

    val allGross = lotA.grossTotal + lotB.grossTotal + lotC.grossTotal
    val allHamali = lotA.hamaliTotal + lotB.hamaliTotal + lotC.hamaliTotal
    val allDalali = lotA.dalaliTotal + lotB.dalaliTotal + lotC.dalaliTotal
    val allCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
    val allBhada = lotA.bhadaTotal + lotB.bhadaTotal + lotC.bhadaTotal
    val anyEntered = lotA.hasEnteredValue || lotB.hasEnteredValue || lotC.hasEnteredValue
    val allNet = if (anyEntered) allCash - allBhada else 0.0

    Card(
        colors = CardDefaults.cardColors(containerColor = primarySoft),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (showMath && allGross > 0.0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("मूळ विक्री", color = TextMuted)
                    Text(LilavMath.formatRs(allGross), style = TabularNumberStyle.copy(fontWeight = FontWeight.Medium))
                }
                if (allHamali > 0.0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("हमाली वजा", color = ClayRed)
                        Text(LilavMath.formatRs(allHamali), style = TabularNumberStyle.copy(fontWeight = FontWeight.Medium), color = ClayRed)
                    }
                }
                if (allDalali > 0.0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("दलाली वजा", color = ClayRed)
                        Text(LilavMath.formatRs(allDalali), style = TabularNumberStyle.copy(fontWeight = FontWeight.Medium), color = ClayRed)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("काउंटर रोख (हमाली/दलाली वजा)")
                Text(LilavMath.formatRs(allCash), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("पिकअप भाडे ($allCrates क्रेट)", color = ClayRed)
                Text(LilavMath.formatRs(allBhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
            }
            HorizontalDivider(color = primary.copy(alpha = 0.2f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("शेतकऱ्यांत एकूण वाटप ($allCrates क्रेट)", fontWeight = FontWeight.Bold, color = primary)
                Text(
                    LilavMath.formatRs(allNet),
                    style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                    color = if (allNet < 0) ClayRed else primary
                )
            }
        }
    }
}

@Composable
private fun GradeRowCard(
    code: String,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    fieldLabel: String,
    crates: Int,
    lot: LotCalculation,
    accent: Color,
    accentSoft: Color
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(color = accentSoft, shape = RoundedCornerShape(10.dp)) {
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(code, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
                    Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = accent)
                }
            }
            OutlinedTextField(
                value = value,
                onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(v) },
                label = { Text(fieldLabel) },
                placeholder = { Text("0") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Column(horizontalAlignment = Alignment.End, modifier = Modifier.width(74.dp)) {
                Text("$crates क्रेट", style = TabularNumberStyle.copy(fontSize = 11.sp), color = TextMuted)
                Text(
                    LilavMath.formatRs(lot.netPerCrate),
                    style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = if (lot.netPerCrate < 0) ClayRed else accent
                )
                Text("निव्वळ दर", fontSize = 10.sp, color = TextMuted)
            }
        }
    }
}

@Composable
private fun LabeledGradeCrateField(
    label: String,
    value: Int,
    accent: Color,
    modifier: Modifier = Modifier,
    onChange: (Int) -> Unit
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = accent)
        Spacer(Modifier.height(2.dp))
        OutlinedTextField(
            value = if (value == 0) "" else value.toString(),
            onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) onChange(v.toIntOrNull() ?: 0) },
            placeholder = { Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CrateStepper(
    value: Int,
    btnHeight: Dp,
    accent: Color,
    accentSoft: Color,
    onChange: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(btnHeight)
                .background(Color(0xFFEEF2EB), RoundedCornerShape(10.dp))
                .clickable { if (value > 0) onChange(value - 1) }
        ) {
            Icon(AppIcons.Remove, contentDescription = "कमी करा", tint = TextCharcoal)
        }
        OutlinedTextField(
            value = if (value == 0) "" else value.toString(),
            onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) onChange(v.toIntOrNull() ?: 0) },
            placeholder = { Text("क्रेट", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.width(82.dp)
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(btnHeight)
                .background(accentSoft, RoundedCornerShape(10.dp))
                .clickable { onChange(value + 1) }
        ) {
            Icon(AppIcons.Add, contentDescription = "वाढवा", tint = accent)
        }
    }
}

@Composable
private fun StepBadge(text: String, color: Color) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier.padding(top = 2.dp)
    )
}

@Composable
private fun MetricCol(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(value, style = TabularNumberStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = color)
    }
}

@Composable
private fun SavedNamesBar(
    savedNames: List<String>,
    editRemoveNames: Boolean,
    onToggleEditRemove: () -> Unit,
    onAddName: (String) -> Unit,
    onRemoveName: (String) -> Unit,
    primary: Color
) {
    if (savedNames.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("जतन केलेली नावे (१ टॅपमध्ये जोडा)", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Text(
                text = if (editRemoveNames) "पूर्ण" else "नाव काढा",
                color = if (editRemoveNames) primary else ClayRed,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onToggleEditRemove() }
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            savedNames.forEach { name ->
                FilterChip(
                    selected = editRemoveNames,
                    onClick = { if (editRemoveNames) onRemoveName(name) else onAddName(name) },
                    label = { Text(if (editRemoveNames) name else "+ $name") },
                    trailingIcon = if (editRemoveNames) {
                        { Icon(AppIcons.Close, contentDescription = "काढा", modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }
    }
}

@Composable
private fun QuickRateEditDialog(
    initialHamali: Double,
    initialDalaliMode: DalaliMode,
    initialDalaliValue: Double,
    initialBhadaMode: BhadaMode,
    initialBhada: Double,
    onDismiss: () -> Unit,
    onSave: (hamali: Double, bhada: Double, dalaliMode: DalaliMode, dalaliValue: Double, bhadaMode: BhadaMode) -> Unit
) {
    var hamaliText by remember { mutableStateOf(LilavMath.formatRsPlain(initialHamali)) }
    var dalaliMode by remember { mutableStateOf(initialDalaliMode) }
    var dalaliText by remember { mutableStateOf(LilavMath.formatRsPlain(initialDalaliValue)) }
    var bhadaMode by remember { mutableStateOf(initialBhadaMode) }
    var bhadaText by remember { mutableStateOf(LilavMath.formatRsPlain(initialBhada)) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("हमाली, दलाली व भाडे दर") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = hamaliText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) { hamaliText = v; errorMsg = null } },
                    label = { Text("हमाली (₹ / क्रेट)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("दलाली / अडत प्रकार", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    DalaliMode.entries.forEachIndexed { idx, dm ->
                        SegmentedButton(
                            selected = dalaliMode == dm,
                            onClick = { dalaliMode = dm },
                            shape = SegmentedButtonDefaults.itemShape(idx, DalaliMode.entries.size)
                        ) { Text(if (dm == DalaliMode.PERCENT) "% टक्के" else "₹/क्रेट", fontSize = 12.sp) }
                    }
                }
                OutlinedTextField(
                    value = dalaliText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) { dalaliText = v; errorMsg = null } },
                    label = { Text(if (dalaliMode == DalaliMode.PERCENT) "दलाली (% · 0 = बंद)" else "दलाली (₹/क्रेट · 0 = बंद)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("पिकअप भाडे प्रकार", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BhadaMode.entries.forEachIndexed { idx, bm ->
                        SegmentedButton(
                            selected = bhadaMode == bm,
                            onClick = { bhadaMode = bm },
                            shape = SegmentedButtonDefaults.itemShape(idx, BhadaMode.entries.size)
                        ) { Text(if (bm == BhadaMode.PER_CRATE) "₹/क्रेट" else "एकूण गाडी", fontSize = 12.sp) }
                    }
                }
                OutlinedTextField(
                    value = bhadaText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) { bhadaText = v; errorMsg = null } },
                    label = { Text(if (bhadaMode == BhadaMode.PER_CRATE) "पिकअप भाडे (₹ / क्रेट)" else "एकूण गाडी भाडे (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                errorMsg?.let { Text(it, color = ClayRed, style = MaterialTheme.typography.labelMedium) }
            }
        },
        confirmButton = {
            Button(onClick = {
                val h = hamaliText.toDoubleOrNull()
                val d = dalaliText.toDoubleOrNull() ?: 0.0
                val b = bhadaText.toDoubleOrNull()
                if (h == null || b == null) {
                    errorMsg = "कृपया हमाली व भाडे योग्य अंकात भरा (0 चालेल)."
                    return@Button
                }
                if (dalaliMode == DalaliMode.PERCENT && d >= 100.0) {
                    errorMsg = "दलाली टक्केवारी 100 पेक्षा कमी असावी."
                    return@Button
                }
                onSave(h, b, dalaliMode, d, bhadaMode)
            }) { Text("जतन करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}

@Composable
private fun SlipHistoryDialog(
    records: List<LilavSlipRecord>,
    primary: Color,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onDelete: (LilavSlipRecord) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("मागील लिलाव स्लिप (${records.size})") },
        text = {
            if (records.isEmpty()) {
                Text("अजून कोणतीही स्लिप जतन केलेली नाही. लिलाव केल्यावर \"ही स्लिप इतिहासात जतन करा\" वर टॅप करा.", color = TextMuted)
            } else {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    records.forEach { rec ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            border = BorderStroke(1.dp, CardBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${rec.date} · ${rec.totalCrates} क्रेट", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        LilavMath.formatRs(rec.netTotal),
                                        style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                                        color = if (rec.netTotal < 0) ClayRed else primary
                                    )
                                }
                                Text(
                                    "हमाली ${LilavMath.formatRs(rec.hamaliTotal)} · दलाली ${LilavMath.formatRs(rec.dalaliTotal)} · भाडे ${LilavMath.formatRs(rec.bhadaTotal)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    TextButton(onClick = { onCopy(rec.summaryText) }) { Text("कॉपी", color = primary) }
                                    TextButton(onClick = { onShare(rec.summaryText) }) { Text("शेअर", color = primary) }
                                    Spacer(Modifier.weight(1f))
                                    IconButton(onClick = { onDelete(rec) }) {
                                        Icon(AppIcons.Delete, contentDescription = "काढा", tint = ClayRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("बंद करा") } }
    )
}
