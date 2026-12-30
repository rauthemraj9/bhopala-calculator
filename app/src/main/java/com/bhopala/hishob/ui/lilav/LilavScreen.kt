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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.CalcVersion
import com.bhopala.hishob.data.InputMode
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.ClayRedSoft
import com.bhopala.hishob.ui.theme.EarthyAmber
import com.bhopala.hishob.ui.theme.EarthyAmberSoft
import com.bhopala.hishob.ui.theme.GourdGreen
import com.bhopala.hishob.ui.theme.GourdGreenSoft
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
fun LilavScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()

    var hamaliText by remember(settings.hamaliPerCrate) {
        mutableStateOf(LilavMath.formatRsPlain(settings.hamaliPerCrate))
    }
    var bhadaText by remember(settings.bhadaPerCrate) {
        mutableStateOf(LilavMath.formatRsPlain(settings.bhadaPerCrate))
    }
    val hamali = hamaliText.toDoubleOrNull() ?: settings.hamaliPerCrate
    val bhada = bhadaText.toDoubleOrNull() ?: settings.bhadaPerCrate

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
                val sb = StringBuilder()
                sb.appendLine("भोपळा लिलाव हिशोब (तक्ता)")
                sb.appendLine("हमाली: ${LilavMath.formatRs(hamali)} · भाडे: ${LilavMath.formatRs(bhada)}")
                sb.appendLine("-------------------")
                if (totA > 0) sb.appendLine("A चांगला ($totA): ${LilavMath.formatRs(lotA.netPerCrate)}/क्रेट")
                if (totB > 0) sb.appendLine("B वाकडा ($totB): ${LilavMath.formatRs(lotB.netPerCrate)}/क्रेट")
                if (totC > 0) sb.appendLine("C बदला ($totC): ${LilavMath.formatRs(lotC.netPerCrate)}/क्रेट")
                sb.appendLine()
                matrixRows.forEach { r ->
                    val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
                    val tc = r.cratesA + r.cratesB + r.cratesC
                    if (tc > 0) sb.appendLine("• ${r.name} ($tc): ${LilavMath.formatRs(net)}")
                }
                sb.appendLine("-------------------")
                sb.appendLine("पिकअप भाडे ($totalCrates क्रेट): ${LilavMath.formatRs(totalCrates * bhada)}")
                sb.append("एकूण रोख: ${LilavMath.formatRs(totalCash)}")
                sb.toString()
            }
            CalcVersion.DETAILED -> {
                val lotA = LilavMath.calculateLot(detRowsA.sumOf { it.crates }, detModes[0], detValues[0].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotB = LilavMath.calculateLot(detRowsB.sumOf { it.crates }, detModes[1], detValues[1].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotC = LilavMath.calculateLot(detRowsC.sumOf { it.crates }, detModes[2], detValues[2].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val merged = linkedMapOf<String, Pair<String, Double>>()
                fun add(list: List<SimpleFarmerRow>, lotNet: Double) {
                    list.forEach { r ->
                        if (r.crates > 0) {
                            val key = r.name.trim().lowercase()
                            val prev = merged[key]
                            merged[key] = (prev?.first ?: r.name) to ((prev?.second ?: 0.0) + r.crates * lotNet)
                        }
                    }
                }
                add(detRowsA, lotA.netPerCrate)
                add(detRowsB, lotB.netPerCrate)
                add(detRowsC, lotC.netPerCrate)
                val totalCrates = lotA.totalCrates + lotB.totalCrates + lotC.totalCrates
                val totalCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
                val sb = StringBuilder()
                sb.appendLine("भोपळा लिलाव हिशोब (तपशील)")
                sb.appendLine("हमाली: ${LilavMath.formatRs(hamali)} · भाडे: ${LilavMath.formatRs(bhada)}")
                sb.appendLine("-------------------")
                merged.values.forEach { (name, net) ->
                    sb.appendLine("• $name: ${LilavMath.formatRs(net)}")
                }
                sb.appendLine("-------------------")
                sb.appendLine("पिकअप भाडे ($totalCrates क्रेट): ${LilavMath.formatRs(totalCrates * bhada)}")
                sb.append("एकूण रोख: ${LilavMath.formatRs(totalCash)}")
                sb.toString()
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "भोपळा हिशोब",
                style = MaterialTheme.typography.headlineSmall,
                color = GourdGreen
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                    onClick = {
                        when (settings.lastCalcVersion) {
                            CalcVersion.SIMPLE -> {
                                simpleTotalCratesText = ""
                                simpleValueText = ""
                                simpleRows.clear()
                            }
                            CalcVersion.MATRIX -> {
                                matrixValA = ""
                                matrixValB = ""
                                matrixValC = ""
                                matrixRows.clear()
                            }
                            CalcVersion.DETAILED -> {
                                detValues[0] = ""; detValues[1] = ""; detValues[2] = ""
                                detRowsA.clear(); detRowsB.clear(); detRowsC.clear()
                            }
                        }
                        Toast.makeText(context, "हिशोब रिकामा केला", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "रिकामे करा", tint = ClayRed)
                }
                IconButton(onClick = {
                    val slip = currentSlipText()
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("lilav_slip", slip))
                    Toast.makeText(context, "स्लिप कॉपी झाली", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(Icons.Default.ContentCopy, contentDescription = "कॉपी करा", tint = GourdGreen)
                }
                IconButton(onClick = { vm.shareText(context, currentSlipText()) }) {
                    Icon(Icons.Default.Share, contentDescription = "शेअर करा", tint = GourdGreen)
                }
            }
        }

        // Shared Deductions Bar
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hamaliText,
                    onValueChange = { v ->
                        if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) {
                            hamaliText = v
                            vm.updateDeductions(v.toDoubleOrNull() ?: 0.0, bhada)
                        }
                    },
                    label = { Text("हमाली ₹/क्रेट") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bhadaText,
                    onValueChange = { v ->
                        if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) {
                            bhadaText = v
                            vm.updateDeductions(hamali, v.toDoubleOrNull() ?: 0.0)
                        }
                    },
                    label = { Text("भाडे ₹/क्रेट") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = ClayRedSoft,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("एकूण कट", style = MaterialTheme.typography.labelMedium, color = ClayRed)
                        Text(
                            text = LilavMath.formatRs(hamali + bhada),
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                            color = ClayRed
                        )
                    }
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
                    Text(ver.labelMr, fontWeight = FontWeight.SemiBold)
                }
            }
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
                    onSaveToLedger = { name, crates, net ->
                        vm.addIncomeFromLilav(name, crates, net, "mixed")
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    }
                )
            }
            CalcVersion.MATRIX -> {
                MatrixCalculatorSection(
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
                    onSaveToLedger = { name, crates, net ->
                        vm.addIncomeFromLilav(name, crates, net, "mixed")
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    }
                )
            }
            CalcVersion.DETAILED -> {
                val gradeLabels = listOf("A चांगला", "B वाकडा", "C बदला")
                val activeList = when (activeGradeIdx) {
                    0 -> detRowsA
                    1 -> detRowsB
                    else -> detRowsC
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    gradeLabels.forEachIndexed { idx, lbl ->
                        SegmentedButton(
                            selected = activeGradeIdx == idx,
                            onClick = { activeGradeIdx = idx },
                            shape = SegmentedButtonDefaults.itemShape(idx, 3)
                        ) {
                            Text(lbl)
                        }
                    }
                }
                val lot = LilavMath.calculateLot(
                    totalCrates = activeList.sumOf { it.crates },
                    inputMode = detModes[activeGradeIdx],
                    enteredValue = detValues[activeGradeIdx].toDoubleOrNull() ?: 0.0,
                    hamaliPerCrate = hamali,
                    bhadaPerCrate = bhada
                )
                SimpleCalculatorSection(
                    mode = detModes[activeGradeIdx],
                    onModeChange = { detModes[activeGradeIdx] = it },
                    totalCratesText = activeList.sumOf { it.crates }.takeIf { it > 0 }?.toString() ?: "",
                    onTotalCratesChange = { /* auto-calculated from farmer rows in detailed mode */ },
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
                    onSaveToLedger = { name, crates, net ->
                        val gCode = listOf("A", "B", "C")[activeGradeIdx]
                        vm.addIncomeFromLilav(name, crates, net, gCode)
                        Toast.makeText(context, "$name चे उत्पन्न हिशोबात जोडले", Toast.LENGTH_SHORT).show()
                    },
                    totalCratesReadOnly = true
                )

                // Combined Summary Card across A + B + C
                val lotA = LilavMath.calculateLot(detRowsA.sumOf { it.crates }, detModes[0], detValues[0].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotB = LilavMath.calculateLot(detRowsB.sumOf { it.crates }, detModes[1], detValues[1].toDoubleOrNull() ?: 0.0, hamali, bhada)
                val lotC = LilavMath.calculateLot(detRowsC.sumOf { it.crates }, detModes[2], detValues[2].toDoubleOrNull() ?: 0.0, hamali, bhada)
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
                        colors = CardDefaults.cardColors(containerColor = GourdGreenSoft),
                        border = BorderStroke(1.dp, GourdGreen.copy(alpha = 0.3f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("एकूण वाटप (A + B + C)", fontWeight = FontWeight.Bold, color = GourdGreen)
                            merged.values.forEach { (name, net) ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(name)
                                    Text(LilavMath.formatRs(net), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = GourdGreen)
                                }
                            }
                            HorizontalDivider()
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
        Spacer(Modifier.height(16.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
    onSaveToLedger: (String, Int, Double) -> Unit,
    totalCratesReadOnly: Boolean = false
) {
    val sumFarmerCrates = rows.sumOf { it.crates }
    val manualCrates = totalCratesText.toIntOrNull() ?: 0
    val effectiveCrates = if (manualCrates > 0) manualCrates else sumFarmerCrates
    val enteredVal = valueText.toDoubleOrNull() ?: 0.0
    val lot = LilavMath.calculateLot(effectiveCrates, mode, enteredVal, hamali, bhada)
    var newName by remember { mutableStateOf("") }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("काउंटर रोख (₹)") }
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
            readOnly = totalCratesReadOnly,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = valueText,
            onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(v) },
            label = { Text(if (mode == InputMode.CASH) "मिळालेली रोख (₹)" else "क्रेट दर (₹)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    if (!totalCratesReadOnly && manualCrates > 0 && sumFarmerCrates > 0 && manualCrates != sumFarmerCrates) {
        Surface(color = EarthyAmberSoft, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "वरील एकूण क्रेट ($manualCrates) आणि शेतकऱ्यांची बेरीज ($sumFarmerCrates) वेगळी आहे.",
                color = EarthyAmber,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(10.dp)
            )
        }
    }

    // Instant Big Result Card
    Card(
        colors = CardDefaults.cardColors(containerColor = GourdGreenSoft),
        border = BorderStroke(1.dp, GourdGreen.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("प्रति क्रेट निव्वळ (भाडे वजा)", style = MaterialTheme.typography.labelMedium, color = GourdGreen)
            Text(
                text = LilavMath.formatRs(lot.netPerCrate),
                style = TabularNumberStyle.copy(fontSize = 32.sp, fontWeight = FontWeight.Bold),
                color = GourdGreen
            )
            HorizontalDivider(color = GourdGreen.copy(alpha = 0.2f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricCol("काउंटर रोख", LilavMath.formatRs(lot.cashAfterHamali), TextCharcoal)
                MetricCol("भाड्याआधी दर", LilavMath.formatRs(lot.rateAfterHamali), TextCharcoal)
                MetricCol("एकूण भाडे", LilavMath.formatRs(lot.bhadaTotal), ClayRed)
            }
        }
    }

    // Saved Names Quick-Add Section
    SavedNamesBar(
        savedNames = savedNames,
        editRemoveNames = editRemoveNames,
        onToggleEditRemove = onToggleEditRemove,
        onAddName = onAddFarmer,
        onRemoveName = onRemoveSavedName
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text("नवीन शेतकरी नाव") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val n = newName.trim()
                if (n.isNotEmpty()) {
                    onAddFarmer(n)
                    newName = ""
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = GourdGreen),
            modifier = Modifier.height(52.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "जोडा")
            Spacer(Modifier.width(4.dp))
            Text("जोडा")
        }
    }

    // Farmer Rows
    rows.forEachIndexed { idx, row ->
        val net = lot.farmerNet(row.crates)
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(row.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(
                        text = LilavMath.formatRs(net),
                        style = TabularNumberStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = GourdGreen
                    )
                    IconButton(onClick = { rows.removeAt(idx) }) {
                        Icon(Icons.Default.Delete, contentDescription = "काढा", tint = ClayRed)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(
                        onClick = { if (row.crates > 0) rows[idx] = row.copy(crates = row.crates - 1) },
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0xFFEEF2EB), RoundedCornerShape(8.dp))
                    ) { Icon(Icons.Default.Remove, contentDescription = "कमी करा") }

                    OutlinedTextField(
                        value = if (row.crates == 0) "" else row.crates.toString(),
                        onValueChange = { v ->
                            if (v.isEmpty() || v.all { it.isDigit() }) {
                                rows[idx] = row.copy(crates = v.toIntOrNull() ?: 0)
                            }
                        },
                        placeholder = { Text("0", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.width(84.dp)
                    )

                    IconButton(
                        onClick = { rows[idx] = row.copy(crates = row.crates + 1) },
                        modifier = Modifier
                            .size(44.dp)
                            .background(GourdGreenSoft, RoundedCornerShape(8.dp))
                    ) { Icon(Icons.Default.Add, contentDescription = "वाढवा", tint = GourdGreen) }

                    Spacer(Modifier.weight(1f))
                    if (net > 0) {
                        OutlinedButton(onClick = { onSaveToLedger(row.name, row.crates, net) }) {
                            Text("हिशोबात", fontSize = 12.sp, color = GourdGreen)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MatrixCalculatorSection(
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
    onSaveToLedger: (String, Int, Double) -> Unit
) {
    val totA = rows.sumOf { it.cratesA }
    val totB = rows.sumOf { it.cratesB }
    val totC = rows.sumOf { it.cratesC }
    val lotA = LilavMath.calculateLot(totA, mode, valA.toDoubleOrNull() ?: 0.0, hamali, bhada)
    val lotB = LilavMath.calculateLot(totB, mode, valB.toDoubleOrNull() ?: 0.0, hamali, bhada)
    val lotC = LilavMath.calculateLot(totC, mode, valC.toDoubleOrNull() ?: 0.0, hamali, bhada)
    var newName by remember { mutableStateOf("") }

    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        SegmentedButton(
            selected = mode == InputMode.RATE,
            onClick = { onModeChange(InputMode.RATE) },
            shape = SegmentedButtonDefaults.itemShape(0, 2)
        ) { Text("दरानुसार") }
        SegmentedButton(
            selected = mode == InputMode.CASH,
            onClick = { onModeChange(InputMode.CASH) },
            shape = SegmentedButtonDefaults.itemShape(1, 2)
        ) { Text("रोखानुसार") }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        GradeInputBox("A चांगला", valA, onValAChange, totA, lotA.netPerCrate, GourdGreen, Modifier.weight(1f))
        GradeInputBox("B वाकडा", valB, onValBChange, totB, lotB.netPerCrate, EarthyAmber, Modifier.weight(1f))
        GradeInputBox("C बदला", valC, onValCChange, totC, lotC.netPerCrate, ClayRed, Modifier.weight(1f))
    }

    rows.forEachIndexed { idx, r ->
        val tc = r.cratesA + r.cratesB + r.cratesC
        val net = lotA.farmerNet(r.cratesA) + lotB.farmerNet(r.cratesB) + lotC.farmerNet(r.cratesC)
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(10.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(r.name, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    Text(LilavMath.formatRs(net), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = GourdGreen)
                    IconButton(onClick = { rows.removeAt(idx) }) {
                        Icon(Icons.Default.Delete, contentDescription = "काढा", tint = ClayRed)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SmallCrateInput("A", r.cratesA, Modifier.weight(1f)) { rows[idx] = r.copy(cratesA = it) }
                    SmallCrateInput("B", r.cratesB, Modifier.weight(1f)) { rows[idx] = r.copy(cratesB = it) }
                    SmallCrateInput("C", r.cratesC, Modifier.weight(1f)) { rows[idx] = r.copy(cratesC = it) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("क्रेट: $tc · भाडे: ${LilavMath.formatRs(tc * bhada)}", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                    if (net > 0) {
                        TextButton(onClick = { onSaveToLedger(r.name, tc, net) }) {
                            Text("हिशोबात जोडा", fontSize = 12.sp, color = GourdGreen)
                        }
                    }
                }
            }
        }
    }

    SavedNamesBar(savedNames, editRemoveNames, onToggleEditRemove, onAddFarmer, onRemoveSavedName)

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = newName,
            onValueChange = { newName = it },
            label = { Text("शेतकरी नाव") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = {
                val n = newName.trim()
                if (n.isNotEmpty()) { onAddFarmer(n); newName = "" }
            },
            colors = ButtonDefaults.buttonColors(containerColor = GourdGreen),
            modifier = Modifier.height(52.dp)
        ) { Text("जोडा") }
    }

    val allCrates = totA + totB + totC
    val allCash = lotA.cashAfterHamali + lotB.cashAfterHamali + lotC.cashAfterHamali
    Card(
        colors = CardDefaults.cardColors(containerColor = GourdGreenSoft),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("काउंटर रोख (हमाली वजा)")
                Text(LilavMath.formatRs(allCash), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("पिकअप भाडे ($allCrates क्रेट)", color = ClayRed)
                Text(LilavMath.formatRs(allCrates * bhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("एकूण वाटप", fontWeight = FontWeight.Bold, color = GourdGreen)
                Text(LilavMath.formatRs(allCash - allCrates * bhada), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = GourdGreen)
            }
        }
    }
}

@Composable
private fun GradeInputBox(
    title: String,
    value: String,
    onValueChange: (String) -> Unit,
    crates: Int,
    netRate: Double,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        OutlinedTextField(
            value = value,
            onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) onValueChange(v) },
            label = { Text(title, maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true
        )
        Text("$crates क्रेट · ${LilavMath.formatRs(netRate)}", style = TabularNumberStyle.copy(fontSize = 11.sp, fontWeight = FontWeight.Bold), color = accent)
    }
}

@Composable
private fun SmallCrateInput(label: String, value: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    OutlinedTextField(
        value = if (value == 0) "" else value.toString(),
        onValueChange = { v -> if (v.isEmpty() || v.all { it.isDigit() }) onChange(v.toIntOrNull() ?: 0) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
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
    onRemoveName: (String) -> Unit
) {
    if (savedNames.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("जतन केलेली नावे", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Text(
                text = if (editRemoveNames) "पूर्ण" else "नाव काढा",
                color = if (editRemoveNames) GourdGreen else ClayRed,
                style = MaterialTheme.typography.labelMedium,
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
                        { Icon(Icons.Default.Close, contentDescription = "काढा", modifier = Modifier.size(14.dp)) }
                    } else null
                )
            }
        }
    }
}
