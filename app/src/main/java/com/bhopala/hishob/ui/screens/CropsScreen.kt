package com.bhopala.hishob.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import com.bhopala.hishob.ui.components.AppIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bhopala.hishob.data.CropBatch
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.GourdGreen
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted

@Composable
fun CropsScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val batches by vm.batches.collectAsState()
    val entries by vm.entries.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CropBatch?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("पीक बॅच (~90 दिवस)", style = MaterialTheme.typography.headlineSmall, color = GourdGreen)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(
                    onClick = { editing = null; showDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GourdGreen)
                ) { Text("+ नवीन पीक") }
                IconButton(onClick = onOpenSettings) {
                    Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज")
                }
            }
        }

        if (batches.isEmpty()) {
            Text("अजून कोणतीही पीक बॅच जोडलेली नाही.", color = TextMuted)
        } else {
            batches.forEach { batch ->
                val batchEntries = entries.filter { it.batchId == batch.id }
                val inc = batchEntries.filter { it.type == "income" }.sumOf { it.amount }
                val exp = batchEntries.filter { it.type == "expense" }.sumOf { it.amount }
                val net = inc - exp
                val crates = batchEntries.filter { it.type == "income" }.sumOf { it.crates ?: 0 }
                val avgRate = if (crates > 0) inc / crates else 0.0
                val isActive = batch.status == "active"

                Card(
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(batch.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = if (isActive) "चालू" else "पूर्ण",
                                color = if (isActive) GourdGreen else TextMuted,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text("लागवड: ${batch.startDate} · ${batch.durationDays} दिवस", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("उत्पन्न: ${LilavMath.formatRs(inc)}", style = TabularNumberStyle, color = GourdGreen)
                            Text("खर्च: ${LilavMath.formatRs(exp)}", style = TabularNumberStyle, color = ClayRed)
                            Text("नफा: ${LilavMath.formatRs(net)}", style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = if (net >= 0) GourdGreen else ClayRed)
                        }
                        Text("एकूण क्रेट: $crates · सरासरी दर: ${LilavMath.formatRs(avgRate)}/क्रेट", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        batch.targetCrates?.takeIf { it > 0 }?.let { target ->
                            LinearProgressIndicator(
                                progress = { (crates.toFloat() / target).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                                color = GourdGreen
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { editing = batch; showDialog = true }) { Text("दुरुस्त करा") }
                            OutlinedButton(onClick = {
                                vm.saveBatch(batch.copy(status = if (isActive) "harvested" else "active"))
                            }) { Text(if (isActive) "पूर्ण करा" else "पुन्हा चालू") }
                        }
                    }
                }
            }
        }
    }

    if (showDialog) {
        BatchDialog(
            initial = editing,
            onDismiss = { showDialog = false },
            onSave = { vm.saveBatch(it); showDialog = false }
        )
    }
}

@Composable
private fun BatchDialog(
    initial: CropBatch?,
    onDismiss: () -> Unit,
    onSave: (CropBatch) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var plot by remember { mutableStateOf(initial?.plot ?: "") }
    var area by remember { mutableStateOf(initial?.area ?: "") }
    var startDate by remember { mutableStateOf(initial?.startDate ?: MainViewModel.todayIso()) }
    var duration by remember { mutableStateOf((initial?.durationDays ?: 90).toString()) }
    var targetCrates by remember { mutableStateOf(initial?.targetCrates?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "नवीन पीक बॅच" else "पीक दुरुस्त करा") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("पीक नाव") }, singleLine = true)
                OutlinedTextField(value = plot, onValueChange = { plot = it }, label = { Text("शेत / प्लॉट") }, singleLine = true)
                OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("क्षेत्र") }, singleLine = true)
                OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("लागवड तारीख (YYYY-MM-DD)") }, singleLine = true)
                OutlinedTextField(
                    value = duration,
                    onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) duration = it },
                    label = { Text("कालावधी (दिवस)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                OutlinedTextField(
                    value = targetCrates,
                    onValueChange = { if (it.isEmpty() || it.all { c -> c.isDigit() }) targetCrates = it },
                    label = { Text("टार्गेट क्रेट (ऐच्छिक)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) return@Button
                    val batch = (initial ?: CropBatch(name = name.trim(), startDate = startDate.ifBlank { MainViewModel.todayIso() })).copy(
                        name = name.trim(),
                        plot = plot.trim(),
                        area = area.trim(),
                        startDate = startDate.ifBlank { MainViewModel.todayIso() },
                        durationDays = duration.toIntOrNull()?.coerceAtLeast(1) ?: 90,
                        targetCrates = targetCrates.toIntOrNull()
                    )
                    onSave(batch)
                },
                colors = ButtonDefaults.buttonColors(containerColor = GourdGreen)
            ) { Text("जतन करा") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("रद्द करा") } }
    )
}
