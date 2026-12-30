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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import com.bhopala.hishob.data.CalcVersion
import com.bhopala.hishob.data.InputMode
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

data class SimpleFarmerRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val crates: Int = 0
)

data class MatrixFarmerRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val cratesA: Int = 0,
    val cratesB: Int = 0,
    val cratesC: Int = 0
)

@Composable
fun LilavScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val btnHeight = settings.buttonSize.minHeightDp.dp
    val showHints = settings.showGuideHints
    val showMath = settings.showMathDetail
    val canSaveToLedger = settings.appMode == AppMode.FULL

    val hamali = settings.hamaliPerCrate
    val bhada = settings.bhadaPerCrate
    var showRateDialog by remember { mutableStateOf(false) }
    var editRemoveNames by remember { mutableStateOf(false) }

    // --- State for Version 1: सोपा ---
    var simpleMode by remember { mutableStateOf(InputMode.CASH) }
    var simpleTotalCratesText by remember { mutableStateOf("") }
    var simpleValueText by remember { mutableStateOf("") }
    val simpleRows = remember { mutableStateListOf<SimpleFarmerRow>() }

    // --- State for Version 2: तक्ता ---
    var matrixMode by remember { mutableStateOf(InputMode.RATE) }
    var matrixValA by remember { mutableStateOf("") }
    var matrixValB by remember { mutableStateOf("") }
    var matrixValC by remember { mutableStateOf("") }
    val matrixRows = remember { mutableStateListOf<MatrixFarmerRow>() }

    // --- State for Version 3: तपशील ---
    var activeGradeIdx by remember { mutableIntStateOf(0) } // 0=A, 1=B, 2=C
    val detModes = remember { mutableStateListOf(InputMode.RATE, InputMode.RATE, InputMode.RATE) }
    val detValues = remember { mutableStateListOf("", "", "") }
    val detRowsA = remember { mutableStateListOf<SimpleFarmerRow>() }
    val detRowsB = remember { mutableStateListOf<SimpleFarmerRow>() }
    val detRowsC = remember { mutableStateListOf<SimpleFarmerRow>() }

    // Compute active total crates for bottom deductions summary card
    val activeTotalCrates: Int
    val activeHamaliTotal: Double
    val activeBhadaTotal: Double
    when (settings.lastCalcVersion) {
        CalcVersion.SIMPLE -> {
            val manual = simpleTotalCratesText.toIntOrNull() ?: 0
            val sumF = simpleRows.sumOf { it.crates }
            activeTotalCrates = if (manual > 0) manual else sumF
        }
        CalcVersion.MATRIX -> {
            activeTotalCrates = matrixRows.sumOf { it.cratesA + it.cratesB + it.cratesC }
        }
        CalcVersion.DETAILED -> {
            activeTotalCrates = detRowsA.sumOf { it.crates } + detRowsB.sumOf { it.crates } + detRowsC.sumOf { it.crates }
        }
    }
    activeHamaliTotal = activeTotalCrates * hamali
    activeBhadaTotal = activeTotalCrates * bhada

    fun currentSlipText(): String {
        return when (settings.lastCalcVersion) {
            CalcVersion.SIMPLE -> {
                val sumFarmers = simpleRows.sumOf { it.crates }
                val totalCrates = simpleTotalCratesText.toIntOrNull()?.takeIf { it > 0 } ?: sumFarmers
                val lot = LilavMath.calculateLot(totalCrates, simpleMode, simpleValueText.toDoubleOrNull() ?: 0.0, hamali, bhada)
                LilavMath.buildSimpleSlip(lot, simpleRows.filter { it.crates > 0 }.map { it.name to it.crates })
            }
            CalcVersion.MATRIX -> {
                val totA = matrixRows.sumOf { it.cratesA }
                val totB = matrixRows.sumOf { it.cratesB }
                val totC = matrixRows.sumOf { it.cratesC }
                val lotA = LilavMath.calculateLot(totA, matrixMode, matrixValA.toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotB = LilavMath.calculateLot(totB, matrixMode, matrixValB.toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotC = LilavMath.calculateLot(totC, matrixMode, matrixValC.toDoubleOrNull() ?: 0.0, hamali, bhada)
                val totalCrates = totA + totB + totC
                val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
                buildString {
                    appendLine("भोपळा लिलाव हिशोब (तक्ता)")
                    appendLine("हमाली: ${LilavMath.formatRs(hamali)}/क्रेट · भाडे: ${LilavMath.formatRs(bhada)}/क्रेट")
                    appendLine("-------------------")
                    if (totA > 0) appendLine("A चांगला ($totA): ${LilavMath.formatRs(lotA.netPerCrate)}/क्रेट")
                    if (totB > 0) appendLine("B वाकडा ($totB): ${LilavMath.formatRs(lotB.netPerCrate)}/क्रेट")
                    if (totC > 0) appendLine("C बदला ($totC): ${LilavMath.formatRs(lotC.netPerCrate)}/क्रेट")
                    appendLine()
                    matrixRows.forEach { r ->
                        val tc = r.cratesA + r.cratesB + r.cratesC
                        if (tc > 0) {
                            val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
                            appendLine("• ${r.name} ($tc): ${LilavMath.formatRs(net)}")
                        }
                    }
                    appendLine("-------------------")
                    appendLine("पिकअप भाडे ($totalCrates क्रेट): ${LilavMath.formatRs(totalCrates * bhada)}")
                    append("एकूण रोख: ${LilavMath.formatRs(totalCash)}")
                }
            }
            CalcVersion.DETAILED -> {
                val lotA = LilavMath.calculateLot(detRowsA.sumOf { it.crates }, detModes[0], detValues[0].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotB = LilavMath.calculateLot(detRowsB.sumOf { it.crates }, detModes[1], detValues[1].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotC = LilavMath.calculateLot(detRowsC.sumOf { it.crates }, detModes[2], detValues[2].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val merged = linkedMapOf<String, Pair<String, Double>>()
                fun add(list: List<SimpleFarmerRow>, lotNet: Double) {
                    list.forEach { r ->
                        if (r.crates > 0) {
                            val k = r.name.trim().lowercase()
                            val prev = merged[k]
                            merged[k] = (prev?.first ?: r.name) to ((prev?.second ?: 0.0) + r.crates * lotNet)
                        }
                    }
                }
                add(detRowsA, lotA.netPerCrate)
                add(detRowsB, lotB.netPerCrate)
                add(detRowsC, lotC.netPerCrate)
                val totalCrates = lotA.totalCrates + lotB.totalCrates + lotC.totalCrates
                val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
                buildString {
                    appendLine("भोपळा लिलाव हिशोब (तपशील)")
                    appendLine("हमाली: ${LilavMath.formatRs(hamali)}/क्रेट · भाडे: ${LilavMath.formatRs(bhada)}/क्रेट")
                    appendLine("-------------------")
                    merged.values.forEach { (name, net) -> appendLine("• $name: ${LilavMath.formatRs(net)}") }
                    appendLine("-------------------")
                    appendLine("पिकअप भाडे ($totalCrates क्रेट): ${LilavMath.formatRs(totalCrates * bhada)}")
                    append("एकूण रोख: ${LilavMath.formatRs(totalCash)}")
                }
            }
        }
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
                // Small subtle deduction info at top (tappable to edit)
                Text(
                    text = "हमाली ${LilavMath.formatRs(hamali)} · भाडे ${LilavMath.formatRs(bhada)} (एकूण कट ${LilavMath.formatRs(hamali + bhada)}/क्रेट)",
                    style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    color = TextMuted,
                    modifier = Modifier.clickable { showRateDialog = true }
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = {
                    when (settings.lastCalcVersion) {
                        CalcVersion.SIMPLE -> { simpleTotalCratesText = ""; simpleValueText = ""; simpleRows.clear() }
                        CalcVersion.MATRIX -> { matrixValA = ""; matrixValB = ""; matrixValC = ""; matrixRows.clear() }
                        CalcVersion.DETAILED -> {
                            detValues[0] = ""; detValues[1] = ""; detValues[2] = ""
                            detRowsA.clear(); detRowsB.clear(); detRowsC.clear()
                        }
                    }
                    Toast.makeText(context, "हिशोब रिकामा केला", Toast.LENGTH_SHORT).show()
                }) {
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
                    Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज", tint = TextCharcoal, modifier = Modifier.size(22.dp))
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
                    mode = simpleMode,
                    onModeChange = { simpleMode = it },
                    totalCratesText = simpleTotalCratesText,
                    onTotalCratesChange = { simpleTotalCratesText = it },
                    valueText = simpleValueText,
                    onValueChange = { simpleValueText = it },
                    hamali = hamali,
                    bhada = bhada,
                    rows = simpleRows,
                    savedNames = settings.savedFarmerNames,
                    editRemoveNames = editRemoveNames,
                    onToggleEditRemove = { editRemoveNames = !editRemoveNames },
                    onRemoveSavedName = { vm.removeFarmerName(it) },
                    onAddFarmer = { name ->
                        vm.saveFarmerName(name)
                        if (simpleRows.none { it.name.equals(name, ignoreCase = true) }) {
                            simpleRows.add(SimpleFarmerRow(name = name))
                        }
                    },
                    onSaveToLedger = if (canSaveToLedger) { name, crates, net ->
                        vm.addIncomeFromLilav(name, crates, net, "mixed")
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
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
                    mode = matrixMode,
                    onModeChange = { matrixMode = it },
                    valA = matrixValA, onValAChange = { matrixValA = it },
                    valB = matrixValB, onValBChange = { matrixValB = it },
                    valC = matrixValC, onValCChange = { matrixValC = it },
                    hamali = hamali,
                    bhada = bhada,
                    rows = matrixRows,
                    savedNames = settings.savedFarmerNames,
                    editRemoveNames = editRemoveNames,
                    onToggleEditRemove = { editRemoveNames = !editRemoveNames },
                    onRemoveSavedName = { vm.removeFarmerName(it) },
                    onAddFarmer = { name ->
                        vm.saveFarmerName(name)
                        if (matrixRows.none { it.name.equals(name, ignoreCase = true) }) {
                            matrixRows.add(MatrixFarmerRow(name = name))
                        }
                    },
                    onSaveToLedger = if (canSaveToLedger) { name, crates, net ->
                        vm.addIncomeFromLilav(name, crates, net, "mixed")
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    } else null,
                    showHints = showHints,
                    btnHeight = btnHeight,
                    primary = primary,
                    primarySoft = primarySoft
                )
            }

            CalcVersion.DETAILED -> {
                val activeList = when (activeGradeIdx) { 0 -> detRowsA; 1 -> detRowsB; else -> detRowsC }
                val counts = listOf(detRowsA.sumOf { it.crates }, detRowsB.sumOf { it.crates }, detRowsC.sumOf { it.crates })
                val labels = listOf("A (${counts[0]})", "B (${counts[1]})", "C (${counts[2]})")
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    labels.forEachIndexed { idx, lbl ->
                        SegmentedButton(
                            selected = activeGradeIdx == idx,
                            onClick = { activeGradeIdx = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) { Text(lbl, fontWeight = FontWeight.SemiBold) }
                    }
                }
                SimpleCalculatorSection(
                    mode = detModes[activeGradeIdx],
                    onModeChange = { detModes[activeGradeIdx] = it },
                    totalCratesText = counts[activeGradeIdx].takeIf { it > 0 }?.toString() ?: "",
                    onTotalCratesChange = {},
                    valueText = detValues[activeGradeIdx],
                    onValueChange = { detValues[activeGradeIdx] = it },
                    hamali = hamali,
                    bhada = bhada,
                    rows = activeList,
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
                    onSaveToLedger = if (canSaveToLedger) { name, crates, net ->
                        val gCode = listOf("A", "B", "C")[activeGradeIdx]
                        vm.addIncomeFromLilav(name, crates, net, gCode)
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    } else null,
                    totalCratesReadOnly = true,
                    showHints = showHints,
                    showMath = showMath,
                    btnHeight = btnHeight,
                    primary = primary,
                    primarySoft = primarySoft
                )

                // Combined Summary Card across A + B + C
                val lotA = LilavMath.calculateLot(counts[0], detModes[0], detValues[0].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotB = LilavMath.calculateLot(counts[1], detModes[1], detValues[1].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotC = LilavMath.calculateLot(counts[2], detModes[2], detValues[2].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val allCrates = lotA.totalCrates + lotB.totalCrates + lotC.totalCrates
                if (allCrates > 0) {
                    val allCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
                    val allBhada = allCrates * bhada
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
                    merge(detRowsA, lotA.netPerCrate)
                    merge(detRowsB, lotB.netPerCrate)
                    merge(detRowsC, lotC.netPerCrate)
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
                                    Text(LilavMath.formatRs(net), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = primary)
                                }
                            }
                            HorizontalDivider(color = primary.copy(alpha = 0.2f))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("पिकअप भाडे ($allCrates क्रेट)", color = ClayRed)
                                Text(LilavMath.formatRs(allBhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("वाटप + भाडे एकूण", fontWeight = FontWeight.Bold)
                                Text(LilavMath.formatRs(allCash), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = TextCharcoal)
                            }
                        }
                    }
                }
            }
        }

        // Bottom Deductions Summary Card (Hamali ₹3 & Bhada ₹25 clearly placed at bottom!)
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("वजावट माहिती (हमाली व भाडे)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { showRateDialog = true }) {
                        Text("दर बदला", color = primary, fontWeight = FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("हमाली दर", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            "${LilavMath.formatRs(hamali)} / क्रेट",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = ClayRed
                        )
                        if (activeTotalCrates > 0) {
                            Text(
                                "एकूण: ${LilavMath.formatRs(activeHamaliTotal)}",
                                style = TabularNumberStyle.copy(fontSize = 11.sp),
                                color = TextMuted
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("पिकअप भाडे दर", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            "${LilavMath.formatRs(bhada)} / क्रेट",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = ClayRed
                        )
                        if (activeTotalCrates > 0) {
                            Text(
                                "एकूण: ${LilavMath.formatRs(activeBhadaTotal)}",
                                style = TabularNumberStyle.copy(fontSize = 11.sp),
                                color = TextMuted
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("एकूण कट", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(
                            "${LilavMath.formatRs(hamali + bhada)} / क्रेट",
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                            color = ClayRed
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showRateDialog) {
        QuickRateEditDialog(
            initialHamali = hamali,
            initialBhada = bhada,
            onDismiss = { showRateDialog = false },
            onSave = { h, b ->
                vm.updateDeductions(h, b)
                showRateDialog = false
                Toast.makeText(context, "हमाली व भाडे दर जतन झाले", Toast.LENGTH_SHORT).show()
            }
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
    hamali: Double,
    bhada: Double,
    rows: MutableList<SimpleFarmerRow>,
    savedNames: List<String>,
    editRemoveNames: Boolean,
    onToggleEditRemove: () -> Unit,
    onRemoveSavedName: (String) -> Unit,
    onAddFarmer: (String) -> Unit,
    onSaveToLedger: ((String, Int, Double) -> Unit)?,
    totalCratesReadOnly: Boolean = false,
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
    val lot = LilavMath.calculateLot(effectiveCrates, mode, enteredVal, hamali, bhada)
    var newName by remember { mutableStateOf("") }

    if (showHints) {
        StepBadge("१. क्रेट आणि पैसे टाका", primary)
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("मिळालेली रोख (₹)") }
        SegmentedButton(
            selected = mode == InputMode.RATE,
            onClick = { onModeChange(InputMode.RATE) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("क्रेट दर (₹)") }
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
            label = { Text(if (mode == InputMode.CASH) "हातात आलेली रोख (₹)" else "१ क्रेटचा दर (₹)") },
            placeholder = { Text(if (mode == InputMode.CASH) "उदा. 4000" else "उदा. 200") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1.25f)
        )
    }

    if (!totalCratesReadOnly && manualCrates > 0 && sumFarmerCrates > 0 && manualCrates != sumFarmerCrates) {
        Surface(color = EarthyAmberSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "लक्षात घ्या: वरचे एकूण क्रेट ($manualCrates) आणि खालील शेतकऱ्यांची बेरीज ($sumFarmerCrates) वेगळी आहे.",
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
                color = primary
            )
            HorizontalDivider(color = primary.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCol("काउंटर रोख", LilavMath.formatRs(lot.cashAfterHamali), TextCharcoal)
                MetricCol("भाड्याआधी दर", LilavMath.formatRs(lot.rateAfterHamali), TextCharcoal)
                MetricCol("एकूण भाडे", LilavMath.formatRs(lot.bhadaTotal), ClayRed)
            }
            if (showMath && lot.totalCrates > 0 && lot.cashAfterHamali > 0) {
                Surface(color = CardWhite, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "${LilavMath.formatRs(lot.cashAfterHamali)} ÷ ${lot.totalCrates} क्रेट = ${LilavMath.formatRs(lot.rateAfterHamali)} → भाडे ${LilavMath.formatRs(bhada)} वजा = ${LilavMath.formatRs(lot.netPerCrate)}/क्रेट",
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
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (row.crates > 0) {
                            Text(
                                "${row.crates} क्रेट · भाडे ${LilavMath.formatRs(row.crates * bhada)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextMuted
                            )
                        }
                    }
                    Text(
                        text = LilavMath.formatRs(net),
                        style = TabularNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    IconButton(onClick = { rows.removeAt(idx) }) {
                        Icon(AppIcons.Delete, contentDescription = "काढा", tint = ClayRed, modifier = Modifier.size(20.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrateStepper(
                        value = row.crates,
                        btnHeight = btnHeight,
                        accent = primary,
                        accentSoft = primarySoft,
                        onChange = { rows[idx] = row.copy(crates = it) }
                    )
                    Spacer(Modifier.weight(1f))
                    if (net > 0 && onSaveToLedger != null) {
                        OutlinedButton(onClick = { onSaveToLedger(row.name, row.crates, net) }) {
                            Text("हिशोबात", fontWeight = FontWeight.Bold, color = primary)
                        }
                    }
                }
            }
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
    bhada: Double,
    rows: MutableList<MatrixFarmerRow>,
    savedNames: List<String>,
    editRemoveNames: Boolean,
    onToggleEditRemove: () -> Unit,
    onRemoveSavedName: (String) -> Unit,
    onAddFarmer: (String) -> Unit,
    onSaveToLedger: ((String, Int, Double) -> Unit)?,
    showHints: Boolean,
    btnHeight: Dp,
    primary: Color,
    primarySoft: Color
) {
    val totA = rows.sumOf { it.cratesA }
    val totB = rows.sumOf { it.cratesB }
    val totC = rows.sumOf { it.cratesC }
    val lotA = LilavMath.calculateLot(totA, mode, valA.toDoubleOrNull() ?: 0.0, hamali, bhada)
    val lotB = LilavMath.calculateLot(totB, mode, valB.toDoubleOrNull() ?: 0.0, hamali, bhada)
    val lotC = LilavMath.calculateLot(totC, mode, valC.toDoubleOrNull() ?: 0.0, hamali, bhada)
    var newName by remember { mutableStateOf("") }

    if (showHints) {
        StepBadge("१. A, B, C दर्जाची किंमत टाका", primary)
    }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.RATE,
            onClick = { onModeChange(InputMode.RATE) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("दरानुसार (₹/क्रेट)") }
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("रोखानुसार (एकूण ₹)") }
    }

    val fieldLabel = if (mode == InputMode.RATE) "१ क्रेट दर (₹)" else "एकूण रोख (₹)"
    // Clean, spacious stacked grade cards — impossible to get confused!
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
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "एकूण $tc क्रेट · भाडे ${LilavMath.formatRs(tc * bhada)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                    }
                    Text(
                        LilavMath.formatRs(net),
                        style = TabularNumberStyle.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
                        color = primary
                    )
                    IconButton(onClick = { rows.removeAt(idx) }) {
                        Icon(AppIcons.Delete, contentDescription = "काढा", tint = ClayRed, modifier = Modifier.size(20.dp))
                    }
                }
                // Clear labeled A / B / C crate boxes with color coding
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LabeledGradeCrateField("A चांगला", r.cratesA, primary, Modifier.weight(1f)) { rows[idx] = r.copy(cratesA = it) }
                    LabeledGradeCrateField("B वाकडा", r.cratesB, EarthyAmber, Modifier.weight(1f)) { rows[idx] = r.copy(cratesB = it) }
                    LabeledGradeCrateField("C बदला", r.cratesC, ClayRed, Modifier.weight(1f)) { rows[idx] = r.copy(cratesC = it) }
                }
                if (net > 0 && onSaveToLedger != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { onSaveToLedger(r.name, tc, net) }) {
                            Text("हिशोबात जोडा", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = primary)
                        }
                    }
                }
            }
        }
    }

    val allCrates = totA + totB + totC
    val allCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
    val allBhada = allCrates * bhada
    Card(
        colors = CardDefaults.cardColors(containerColor = primarySoft),
        border = BorderStroke(1.dp, primary.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("काउंटर रोख (हमाली वजा)")
                Text(LilavMath.formatRs(allCash), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("पिकअप भाडे ($allCrates क्रेट)", color = ClayRed)
                Text(LilavMath.formatRs(allBhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
            }
            HorizontalDivider(color = primary.copy(alpha = 0.2f))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("शेतकऱ्यांत एकूण वाटप", fontWeight = FontWeight.Bold, color = primary)
                Text(LilavMath.formatRs((allCash - allBhada).coerceAtLeast(0.0)), style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), color = primary)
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
                    color = accent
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
            modifier = Modifier.width(86.dp)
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
        Text(value, style = TabularNumberStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), color = color)
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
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
    initialBhada: Double,
    onDismiss: () -> Unit,
    onSave: (Double, Double) -> Unit
) {
    var hamaliText by remember { mutableStateOf(LilavMath.formatRsPlain(initialHamali)) }
    var bhadaText by remember { mutableStateOf(LilavMath.formatRsPlain(initialBhada)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("हमाली व भाडे दर बदला") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = hamaliText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) hamaliText = v },
                    label = { Text("हमाली (₹ / क्रेट)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = bhadaText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) bhadaText = v },
                    label = { Text("पिकअप भाडे (₹ / क्रेट)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    hamaliText.toDoubleOrNull() ?: initialHamali,
                    bhadaText.toDoubleOrNull() ?: initialBhada
                )
            }) { Text("जतन करा") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("रद्द करा") }
        }
    )
}
