package com.bhopala.hishob.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bhopala.hishob.data.CropBatch
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.data.Grade
import com.bhopala.hishob.data.LedgerEntry
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.GourdGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntryBottomSheet(
    initialEntry: LedgerEntry?,
    defaultType: String,
    defaultDate: String,
    batches: List<CropBatch>,
    onDismiss: () -> Unit,
    onSave: (LedgerEntry) -> Unit,
    onDelete: ((LedgerEntry) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember { mutableStateOf(initialEntry?.type ?: defaultType) }
    var fastMode by remember { mutableStateOf(initialEntry?.crates == null) }
    var amountText by remember {
        mutableStateOf(initialEntry?.amount?.takeIf { it > 0 }?.let {
            if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
        } ?: "")
    }
    var cratesText by remember { mutableStateOf(initialEntry?.crates?.toString() ?: "") }
    var rateText by remember {
        mutableStateOf(initialEntry?.rate?.takeIf { it > 0 }?.let {
            if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
        } ?: "")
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
                    onClick = { type = "income" },
                    shape = SegmentedButtonDefaults.itemShape(0, 2)
                ) { Text("उत्पन्न (विक्री)") }
                SegmentedButton(
                    selected = type == "expense",
                    onClick = { type = "expense" },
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

            OutlinedTextField(
                value = amountText,
                onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) amountText = v },
                label = { Text("रक्कम (₹)") },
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
                            amountText = if (updated % 1.0 == 0.0) updated.toLong().toString() else updated.toString()
                        },
                        label = { Text("+$add") }
                    )
                }
            }

            if (type == "income" && !fastMode) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cratesText,
                        onValueChange = { v ->
                            if (v.isEmpty() || v.all { it.isDigit() }) {
                                cratesText = v
                                val c = v.toIntOrNull() ?: 0
                                val r = rateText.toDoubleOrNull() ?: 0.0
                                if (c > 0 && r > 0) {
                                    amountText = (c * r).toLong().toString()
                                }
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
                                val c = cratesText.toIntOrNull() ?: 0
                                val r = v.toDoubleOrNull() ?: 0.0
                                if (c > 0 && r > 0) {
                                    amountText = (c * r).toLong().toString()
                                }
                            }
                        },
                        label = { Text("दर (₹/क्रेट)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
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

            OutlinedTextField(
                value = dateText,
                onValueChange = { dateText = it },
                label = { Text("तारीख (YYYY-MM-DD)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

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

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt <= 0.0) return@Button
                    val entry = (initialEntry ?: LedgerEntry(type = type, date = dateText, amount = amt)).copy(
                        batchId = batchId,
                        type = type,
                        date = dateText.ifBlank { defaultDate },
                        amount = amt,
                        category = if (type == "expense") selectedCategory else null,
                        crates = if (type == "income" && !fastMode) cratesText.toIntOrNull() else null,
                        rate = if (type == "income" && !fastMode) rateText.toDoubleOrNull() else null,
                        grade = if (type == "income" && !fastMode) selectedGrade else null,
                        counterparty = if (type == "expense") counterparty.trim().takeIf { it.isNotEmpty() } else null,
                        note = note.trim().takeIf { it.isNotEmpty() }
                    )
                    onSave(entry)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (type == "income") GourdGreen else ClayRed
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
}
