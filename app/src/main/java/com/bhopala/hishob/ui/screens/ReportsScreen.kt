package com.bhopala.hishob.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted

@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val batches by vm.batches.collectAsState()
    val allEntries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            vm.importJsonBackup(context, uri) { msg ->
                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) { vm.ensureSyncCode() }

    var selectedBatchId by remember { mutableStateOf("all") }
    val filtered = if (selectedBatchId == "all") allEntries else allEntries.filter { it.batchId == selectedBatchId }

    val incomeEntries = filtered.filter { it.type == "income" }
    val expenseEntries = filtered.filter { it.type == "expense" }
    val totalIncome = incomeEntries.sumOf { it.amount }
    val totalExpense = expenseEntries.sumOf { it.amount }
    val net = totalIncome - totalExpense

    // Only average over entries that actually have crate counts recorded (prevents inflated ₹/crate)
    val incomeWithCrates = incomeEntries.filter { (it.crates ?: 0) > 0 }
    val totalCrates = incomeWithCrates.sumOf { it.crates ?: 0 }
    val avgRate = if (totalCrates > 0) incomeWithCrates.sumOf { it.amount } / totalCrates else 0.0

    // Average over distinct sale/income dates rather than expense-only days
    val saleDaysCount = incomeEntries.map { it.date }.distinct().size.coerceAtLeast(1)
    val avgDailyIncome = totalIncome / saleDaysCount

    val totalHamali = incomeEntries.sumOf { it.hamaliAmount ?: 0.0 }
    val totalDalali = incomeEntries.sumOf { it.dalaliAmount ?: 0.0 }
    val totalBhada = incomeEntries.sumOf { it.bhadaAmount ?: 0.0 }
    val hasDeductionMeta = totalHamali > 0.0 || totalDalali > 0.0 || totalBhada > 0.0

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("रिपोर्ट आणि बॅकअप", style = MaterialTheme.typography.headlineSmall, color = primary)
            IconButton(onClick = onOpenSettings) {
                Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज")
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(selected = selectedBatchId == "all", onClick = { selectedBatchId = "all" }, label = { Text("सर्व पिके") })
            batches.forEach { b ->
                FilterChip(selected = selectedBatchId == b.id, onClick = { selectedBatchId = b.id }, label = { Text(b.name) })
            }
        }

        // KPI Card
        Card(
            colors = CardDefaults.cardColors(containerColor = primarySoft),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiItem("एकूण विक्री", LilavMath.formatRs(totalIncome), primary)
                    KpiItem("एकूण खर्च", LilavMath.formatRs(totalExpense), ClayRed)
                    KpiItem("निव्वळ नफा", LilavMath.formatRs(net), if (net >= 0) primary else ClayRed)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiItem("नोंदवलेले क्रेट", "$totalCrates", primary)
                    KpiItem("सरासरी दर", LilavMath.formatRs(avgRate), primary)
                    KpiItem("विक्री दिवस सरासरी", LilavMath.formatRs(avgDailyIncome), primary)
                }
            }
        }

        // Recorded Mandi Deductions Card
        if (hasDeductionMeta) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("लिलाव वजावट एकूण (नोंदवलेली)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        KpiItem("हमाली", LilavMath.formatRs(totalHamali), ClayRed)
                        KpiItem("दलाली / अडत", LilavMath.formatRs(totalDalali), ClayRed)
                        KpiItem("पिकअप भाडे", LilavMath.formatRs(totalBhada), ClayRed)
                    }
                }
            }
        }

        // Expense Breakdown Bars
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("खर्च विभागणी", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                ExpenseCategory.entries.forEach { cat ->
                    val sum = expenseEntries.filter { it.category == cat.code }.sumOf { it.amount }
                    val ratio = if (totalExpense > 0) (sum / totalExpense).toFloat().coerceIn(0f, 1f) else 0f
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(cat.labelMr, style = MaterialTheme.typography.labelMedium)
                            Text(LilavMath.formatRs(sum), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .background(CardBorder, RoundedCornerShape(4.dp))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(ratio)
                                    .height(8.dp)
                                    .background(ClayRed, RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // Backup & Export / Restore
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("डेटा बॅकअप आणि रिस्टोर", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { vm.exportJsonBackupAndShare(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = primary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(AppIcons.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON बॅकअप सेव्ह / शेअर करा")
                }
                OutlinedButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(AppIcons.Upload, contentDescription = null, tint = primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("JSON बॅकअप परत आणा (Restore)", color = primary)
                }
                OutlinedButton(
                    onClick = { vm.exportCsvAndShare(context, filtered) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("मराठी CSV एक्सपोर्ट करा (Excel)", color = primary) }
            }
        }

        // Optional Cloud Sync Code
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("क्लाउड सिंक कोड (भविष्यासाठी आरक्षित)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "सध्या सर्व डेटा तुमच्या फोनवर सुरक्षित ऑफलाइन आहे. ऑनलाइन सिंक अजून चालू केलेले नाही — आठवड्यातून एकदा JSON बॅकअप WhatsApp वर पाठवून ठेवा.",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextMuted
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = settings.farmSyncCode.ifBlank { "तयार होत आहे..." },
                        style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = primary
                    )
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("sync_code", settings.farmSyncCode))
                        Toast.makeText(context, "कोड कॉपी झाला", Toast.LENGTH_SHORT).show()
                    }) { Text("कॉपी", color = primary) }
                }
            }
        }
    }
}

@Composable
private fun KpiItem(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(value, style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp), color = color)
    }
}
