package com.bhopala.hishob.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import com.bhopala.hishob.ui.components.AppIcons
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.GourdGreen
import com.bhopala.hishob.ui.theme.GourdGreenSoft
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted

@Composable
fun ReportsScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val batches by vm.batches.collectAsState()
    val allEntries by vm.entries.collectAsState()
    val settings by vm.settings.collectAsState()

    LaunchedEffect(Unit) { vm.ensureSyncCode() }

    var selectedBatchId by remember { mutableStateOf("all") }
    val filtered = if (selectedBatchId == "all") allEntries else allEntries.filter { it.batchId == selectedBatchId }

    val totalIncome = filtered.filter { it.type == "income" }.sumOf { it.amount }
    val totalExpense = filtered.filter { it.type == "expense" }.sumOf { it.amount }
    val net = totalIncome - totalExpense
    val totalCrates = filtered.filter { it.type == "income" }.sumOf { it.crates ?: 0 }
    val avgRate = if (totalCrates > 0) totalIncome / totalCrates else 0.0
    val daysCount = filtered.map { it.date }.distinct().size.coerceAtLeast(1)
    val avgDailyIncome = totalIncome / daysCount

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("रिपोर्ट आणि बॅकअप", style = MaterialTheme.typography.headlineSmall, color = GourdGreen)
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
            colors = CardDefaults.cardColors(containerColor = GourdGreenSoft),
            border = BorderStroke(1.dp, GourdGreen.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiItem("एकूण विक्री", LilavMath.formatRs(totalIncome), GourdGreen)
                    KpiItem("एकूण खर्च", LilavMath.formatRs(totalExpense), ClayRed)
                    KpiItem("निव्वळ नफा", LilavMath.formatRs(net), if (net >= 0) GourdGreen else ClayRed)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    KpiItem("एकूण क्रेट", "$totalCrates", GourdGreen)
                    KpiItem("सरासरी दर", LilavMath.formatRs(avgRate), GourdGreen)
                    KpiItem("दिवसाचे उत्पन्न", LilavMath.formatRs(avgDailyIncome), GourdGreen)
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
                    val sum = filtered.filter { it.type == "expense" && it.category == cat.code }.sumOf { it.amount }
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

        // Backup & Export
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("डेटा बॅकअप आणि एक्सपोर्ट", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Button(
                    onClick = { vm.exportJsonBackupAndShare(context) },
                    colors = ButtonDefaults.buttonColors(containerColor = GourdGreen),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("JSON बॅकअप सेव्ह / शेअर करा") }
                OutlinedButton(
                    onClick = { vm.exportCsvAndShare(context) },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("मराठी CSV एक्सपोर्ट करा (Excel)") }
            }
        }

        // Optional Cloud Sync Code
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("क्लाउड सिंक कोड (पर्यायी)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("हा खास कोड जतन करून ठेवा. Firebase Firestore जोडल्यावर लॉगिनशिवाय डेटा सिंक करता येईल.", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = settings.farmSyncCode.ifBlank { "तयार होत आहे..." },
                        style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 14.sp),
                        color = GourdGreen
                    )
                    OutlinedButton(onClick = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("sync_code", settings.farmSyncCode))
                        Toast.makeText(context, "कोड कॉपी झाला", Toast.LENGTH_SHORT).show()
                    }) { Text("कॉपी") }
                }
            }
        }
    }
}

@Composable
private fun KpiItem(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(value, style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp), color = color)
    }
}
