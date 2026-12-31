package com.bhopala.hishob.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bhopala.hishob.data.AppSettings
import com.bhopala.hishob.data.CropBatch
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.data.Grade
import com.bhopala.hishob.data.InputMode
import com.bhopala.hishob.data.LedgerEntry
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryBottomSheet(
    initialEntry: LedgerEntry?,
    defaultType: String,
    defaultDate: String,
    batches: List<CropBatch>,
    settings: AppSettings = AppSettings(),
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onDelete: ((LedgerEntry) -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(initialEntry?.type ?: defaultType) }
    var fastMode by remember { mutableStateOf(initialEntry?.crates == null) }
    var applyDeductions by remember {
        mutableStateOf(
            initialEntry != null && (
                (initialEntry.hamaliAmount ?: 0.0) > 0.0 ||
                    (initialEntry.dalaliAmount ?: 0.0) > 0.0 ||
                    (initialEntry.bhadaAmount ?: 0.0) > 0.0
                )
        )
    }
    var amountText by remember {
        mutableStateOf(initialEntry?.amount?.takeIf { it != 0.0 }?.let { LilavMath.formatRsPlain(it) } ?: "")
    }
    var cratesText by remember { mutableStateOf(initialEntry?.crates?.toString() ?: "") }
    var rateText by remember {
        mutableStateOf(initialEntry?.rate?.takeIf { it > 0 }?.let { LilavMath.formatRsPlain(it) } ?: "")
    }
    var selectedGrade by remember { mutableStateOf(initialEntry?.grade ?: Grade.A.code) }
    var selectedCategory by remember {
        mutableStateOf(initialEntry?.category ?: ExpenseCategory.INSECTICIDE.code)
    }
    var dateText by remember { mutableStateOf(initialEntry?.date ?: defaultDate) }
    var batchId by remember {
        mutableStateOf(
            initialEntry?.batchId?.takeIf { it.isNotBlank() }
                ?: batches.firstOrNull { it.status == "active" }?.id
                ?: ""
        )
    }
    var counterparty by remember { mutableStateOf(initialEntry?.counterparty ?: "") }
    var note by remember { mutableStateOf(initialEntry?.note ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cVal = cratesText.toIntOrNull() ?: 0
    val rVal = rateText.toDoubleOrNull() ?: 0.0
    val calcLot = if (type == "income" && !fastMode && cVal > 0 && rVal > 0) {
        LilavMath.calculateLot(
            totalCrates = cVal,
            inputMode = InputMode.RATE,
            enteredValue = rVal,
            hamaliPerCrate = settings.hamaliPerCrate,
            bhadaPerCrate = settings.bhadaPerCrate,
            bhadaMode = settings.bhadaMode,
            dalaliMode = settings.dalaliMode,
            dalaliValue = settings.dalaliValue
        )
    } else null

    fun syncAmountFromCratesAndRate(crates: Int, rate: Double, deduct: Boolean) {
        if (crates > 0 && rate > 0) {
            val computed = if (deduct) {
                LilavMath.calculateLot(
                    totalCrates = crates,
                    inputMode = InputMode.RATE,
                    enteredValue = rate,
                    hamaliPerCrate = settings.hamaliPerCrate,
                    bhadaPerCrate = settings.bhadaPerCrate,
                    bhadaMode = settings.bhadaMode,
                    dalaliMode = settings.dalaliMode,
                    dalaliValue = settings.dalaliValue
                ).netLotTotal
            } else {
                crates * rate
            }
            amountText = computed.roundToLong().toString()
            errorMsg = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (initialEntry == null) "नवीन नोंद" else "नोंद दुरुस्त करा",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == "income",
                    onClick = { type = "income"; errorMsg = null },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("उत्पन्न (विक्री)") }
                SegmentedButton(
                    selected = type == "expense",
                    onClick = { type = "expense"; errorMsg = null },
                    shape = SegmentedButtonDefaults.itemShape(1, 2)
                ) { Text("खर्च") }
            }

            if (type == "income") {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = fastMode,
                        onClick = { fastMode = true },
                        shape = SegmentedButtonDefaults.itemShape(0, 2)
                    ) { Text("फक्त पैसे (पटकन)") }
                    SegmentedButton(
                        selected = !fastMode,
                        onClick = { fastMode = false },
                        shape = SegmentedButtonDefaults.itemShape(1, 2)
                    ) { Text("क्रेट तपशीलासह") }
                }
            }

            if (type == "income" && !fastMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cratesText,
                        onValueChange = { v ->
                            if (v.isEmpty() || v.all { it.isDigit() }) {
                                cratesText = v
                                syncAmountFromCratesAndRate(v.toIntOrNull() ?: 0, rateText.toDoubleOrNull() ?: 0.0, applyDeductions)
                            }
                        },
                        label = { Text("क्रेट संख्या") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { v ->
                            if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) {
                                rateText = v
                                syncAmountFromCratesAndRate(cratesText.toIntOrNull() ?: 0, v.toDoubleOrNull() ?: 0.0, applyDeductions)
                            }
                        },
                        label = { Text("दर (₹/क्रेट)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Surface(
                    color = CardWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("हमाली, दलाली व भाडे वजा करा", fontWeight = FontWeight.SemiBold)
                                Text(
                                    LilavMath.deductionHeaderLine(
                                        settings.hamaliPerCrate,
                                        settings.dalaliMode,
                                        settings.dalaliValue,
                                        settings.bhadaMode,
                                        settings.bhadaPerCrate
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted
                                )
                            }
                            Switch(
                                checked = applyDeductions,
                                onCheckedChange = { checked ->
                                    applyDeductions = checked
                                    syncAmountFromCratesAndRate(cVal, rVal, checked)
                                }
                            )
                        }
                        if (applyDeductions && calcLot != null) {
                            Text(
                                "मूळ ${LilavMath.formatRs(calcLot.grossTotal)} − हमाली ${LilavMath.formatRs(calcLot.hamaliTotal)} − दलाली ${LilavMath.formatRs(calcLot.dalaliTotal)} − भाडे ${LilavMath.formatRs(calcLot.bhadaTotal)} = ${LilavMath.formatRs(calcLot.netLotTotal)}",
                                style = TabularNumberStyle.copy(color = primary),
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Text("दर्जा", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Grade.entries.forEach { g ->
                        FilterChip(
                            selected = selectedGrade == g.code,
                            onClick = { selectedGrade = g.code },
                            label = { Text(g.labelMr) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { v ->
                    if (v.isEmpty() || v.matches(Regex("^-?\\d*\\.?\\d*$"))) {
                        amountText = v
                        errorMsg = null
                    }
                },
                label = { Text(if (type == "income" && !fastMode && applyDeductions) "निव्वळ रक्कम (₹)" else "रक्कम (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100, 500, 1000, 2000).forEach { add ->
                    SuggestionChip(
                        onClick = {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            val updated = current + add
                            amountText = LilavMath.formatRsPlain(updated)
                            errorMsg = null
                        },
                        label = { Text("+$add") }
                    )
                }
            }

            if (type == "expense") {
                Text("खर्च प्रकार", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.code,
                            onClick = { selectedCategory = cat.code },
                            label = { Text(cat.labelMr) }
                        )
                    }
                }
                OutlinedTextField(
                    value = counterparty,
                    onValueChange = { counterparty = it },
                    label = { Text("दुकान / मजूर नाव (ऐच्छिक)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = dateText,
                    onValueChange = { dateText = it; errorMsg = null },
                    label = { Text("तारीख (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { showDatePicker = true }) {
                    Icon(AppIcons.Calendar, contentDescription = "कॅलेंडर उघडा", tint = primary)
                }
            }

            if (batches.isNotEmpty()) {
                Text("पीक निवडा", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    batches.forEach { b ->
                        FilterChip(
                            selected = batchId == b.id,
                            onClick = { batchId = b.id },
                            label = { Text(b.name) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("टीप (ऐच्छिक)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            errorMsg?.let {
                Text(it, color = ClayRed, style = MaterialTheme.typography.labelMedium)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    if (amt == null || (type == "expense" && amt <= 0.0) || (type == "income" && amt == 0.0 && cVal == 0)) {
                        errorMsg = "कृपया योग्य रक्कम (₹) भरा."
                        return@Button
                    }
                    if (!MainViewModel.isValidIsoDate(dateText)) {
                        errorMsg = "तारीख योग्य नाही (उदा. 2026-12-31)."
                        return@Button
                    }
                    val deductLot = if (type == "income" && !fastMode && applyDeductions) calcLot else null
                    val entry = (initialEntry ?: LedgerEntry(type = type, date = dateText, amount = amt)).copy(
                        batchId = batchId,
                        type = type,
                        date = dateText,
                        amount = amt,
                        category = if (type == "expense") selectedCategory else null,
                        crates = if (type == "income" && !fastMode) cratesText.toIntOrNull() else null,
                        rate = if (type == "income" && !fastMode) rateText.toDoubleOrNull() else null,
                        grade = if (type == "income" && !fastMode) selectedGrade else null,
                        counterparty = if (type == "expense") counterparty.trim().takeIf { it.isNotEmpty() } else null,
                        note = note.trim().takeIf { it.isNotEmpty() },
                        hamaliAmount = deductLot?.hamaliTotal?.takeIf { it > 0.0 },
                        dalaliAmount = deductLot?.dalaliTotal?.takeIf { it > 0.0 },
                        bhadaAmount = deductLot?.bhadaTotal?.takeIf { it > 0.0 },
                        grossAmount = deductLot?.grossTotal?.takeIf { it > 0.0 }
                    )
                    onSave(entry)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == "income") primary else ClayRed
                )
            ) {
                Text("जतन करा", fontWeight = FontWeight.Bold)
            }

            if (initialEntry != null && onDelete != null) {
                if (!confirmDelete) {
                    TextButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("नोंद काढा", color = ClayRed)
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { confirmDelete = false },
                            modifier = Modifier.weight(1f)
                        ) { Text("रद्द करा") }
                        Button(
                            onClick = {
                                onDelete(initialEntry)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = ClayRed),
                            modifier = Modifier.weight(1f)
                        ) { Text("नक्की काढा") }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = MainViewModel.isoToUtcMillis(
                if (MainViewModel.isValidIsoDate(dateText)) dateText else defaultDate
            )
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        dateText = MainViewModel.utcMillisToIso(millis)
                        errorMsg = null
                    }
                    showDatePicker = false
                }) { Text("निवडा") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("रद्द करा") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
