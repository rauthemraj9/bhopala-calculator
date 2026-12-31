package com.bhopala.hishob.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.ExpenseCategory
import com.bhopala.hishob.data.LedgerEntry
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.components.EntryBottomSheet
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextCharcoal
import com.bhopala.hishob.ui.theme.TextMuted

@Composable
fun TodayScreen(
    vm: MainViewModel,
    onGoToLilav: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer
    val selectedDate by vm.selectedDate.collectAsState()
    val allEntries by vm.entries.collectAsState()
    val batches by vm.batches.collectAsState()
    val settings by vm.settings.collectAsState()

    val isToday = selectedDate == MainViewModel.todayIso()
    val dayEntries = allEntries.filter { it.date == selectedDate }
    val income = dayEntries.filter { it.type == "income" }.sumOf { it.amount }
    val expense = dayEntries.filter { it.type == "expense" }.sumOf { it.amount }
    val net = income - expense
    val crates = dayEntries.filter { it.type == "income" }.sumOf { it.crates ?: 0 }
    val activeBatch = batches.firstOrNull { it.status == "active" }

    var showSheet by remember { mutableStateOf(false) }
    var sheetDefaultType by remember { mutableStateOf("income") }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Date Switcher
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { vm.shiftSelectedDate(-1) }) {
                    Icon(AppIcons.ArrowBack, contentDescription = "मागील दिवस")
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isToday) "आज ($selectedDate)" else selectedDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (!isToday) {
                        TextButton(onClick = { vm.setSelectedDate(MainViewModel.todayIso()) }) {
                            Text("आजवर या", color = primary, fontSize = 11.sp)
                        }
                    }
                }
                IconButton(onClick = { vm.shiftSelectedDate(1) }) {
                    Icon(AppIcons.ArrowForward, contentDescription = "पुढील दिवस")
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज")
                }
            }
        }

        // Daily Hero Summary
        Card(
            colors = CardDefaults.cardColors(containerColor = primarySoft),
            border = BorderStroke(1.dp, primary.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("निव्वळ नफा / तोटा", style = MaterialTheme.typography.labelMedium, color = primary)
                Text(
                    text = LilavMath.formatRs(net),
                    style = TabularNumberStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                    color = if (net >= 0) primary else ClayRed
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("एकूण विक्री", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(LilavMath.formatRs(income), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = primary)
                    }
                    Column {
                        Text("एकूण खर्च", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text(LilavMath.formatRs(expense), style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = ClayRed)
                    }
                    Column {
                        Text("विक्री क्रेट", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        Text("$crates", style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold), color = TextCharcoal)
                    }
                }
            }
        }

        // Active Crop Progress
        if (activeBatch != null) {
            val dayNum = MainViewModel.daysSince(activeBatch.startDate)
            val progress = (dayNum.toFloat() / activeBatch.durationDays.coerceAtLeast(1)).coerceIn(0f, 1f)
            Card(
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, CardBorder),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(activeBatch.name, fontWeight = FontWeight.SemiBold)
                        Text("दिवस $dayNum / ${activeBatch.durationDays}", color = primary, style = MaterialTheme.typography.labelMedium)
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = primary
                    )
                }
            }
        }

        // Quick Add Buttons
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { editingEntry = null; sheetDefaultType = "income"; showSheet = true },
                colors = ButtonDefaults.buttonColors(containerColor = primary),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) { Text("+ उत्पन्न / विक्री", fontWeight = FontWeight.Bold) }
            Button(
                onClick = { editingEntry = null; sheetDefaultType = "expense"; showSheet = true },
                colors = ButtonDefaults.buttonColors(containerColor = ClayRed),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
            ) { Text("+ खर्च", fontWeight = FontWeight.Bold) }
        }

        // Shortcut to Lilav
        Card(
            colors = CardDefaults.cardColors(containerColor = CardWhite),
            border = BorderStroke(1.dp, CardBorder),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onGoToLilav() }
        ) {
            Row(
                Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(AppIcons.Calculator, contentDescription = null, tint = primary)
                Column(Modifier.weight(1f)) {
                    Text("लिलाव कॅल्क्युलेटर उघडा", fontWeight = FontWeight.SemiBold)
                    Text("क्रेट वाटप आणि हमाली/दलाली/भाडे पटकन काढा", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                }
            }
        }

        Text("या दिवसाच्या नोंदी (${dayEntries.size})", style = MaterialTheme.typography.titleMedium)
        if (dayEntries.isEmpty()) {
            Text("या तारखेला अजून कोणतीही नोंद नाही.", color = TextMuted)
        } else {
            dayEntries.forEach { entry ->
                val isIncome = entry.type == "income"
                Card(
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingEntry = entry; showSheet = true }
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            val title = if (isIncome) {
                                "उत्पन्न" + (entry.crates?.let { " ($it क्रेट)" } ?: "")
                            } else {
                                ExpenseCategory.fromCode(entry.category).labelMr
                            }
                            Text(title, fontWeight = FontWeight.SemiBold)
                            entry.note?.let { Text(it, style = MaterialTheme.typography.labelMedium, color = TextMuted) }
                            val cutParts = buildList {
                                entry.hamaliAmount?.takeIf { it > 0 }?.let { add("हमाली ${LilavMath.formatRs(it)}") }
                                entry.dalaliAmount?.takeIf { it > 0 }?.let { add("दलाली ${LilavMath.formatRs(it)}") }
                                entry.bhadaAmount?.takeIf { it > 0 }?.let { add("भाडे ${LilavMath.formatRs(it)}") }
                            }
                            if (cutParts.isNotEmpty()) {
                                Text(cutParts.joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = ClayRed)
                            }
                        }
                        Text(
                            text = (if (isIncome && entry.amount >= 0) "+" else if (!isIncome) "-" else "") + LilavMath.formatRs(entry.amount),
                            style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 16.sp),
                            color = if (isIncome && entry.amount >= 0) primary else ClayRed
                        )
                        Icon(AppIcons.Edit, contentDescription = "दुरुस्त करा", tint = TextMuted, modifier = Modifier.padding(start = 8.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    if (showSheet) {
        EntryBottomSheet(
            initialEntry = editingEntry,
            defaultType = sheetDefaultType,
            defaultDate = selectedDate,
            batches = batches,
            settings = settings,
            onDismiss = { showSheet = false },
            onSave = { vm.saveEntry(it) },
            onDelete = { vm.deleteEntry(it) }
        )
    }
}
