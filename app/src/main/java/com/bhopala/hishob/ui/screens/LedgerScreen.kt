package com.bhopala.hishob.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.bhopala.hishob.data.LedgerEntry
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.components.EntryBottomSheet
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted

@Composable
fun LedgerScreen(
    vm: MainViewModel,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val allEntries by vm.entries.collectAsState()
    val batches by vm.batches.collectAsState()
    val settings by vm.settings.collectAsState()

    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") } // all, income, expense, or category code
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }

    val filtered = remember(allEntries, filter, query) {
        allEntries.filter { e ->
            val matchesFilter = when (filter) {
                "all" -> true
                "income" -> e.type == "income"
                "expense" -> e.type == "expense"
                else -> e.category == filter
            }
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                (e.note?.contains(q, ignoreCase = true) == true) ||
                (e.counterparty?.contains(q, ignoreCase = true) == true) ||
                e.date.contains(q)
            matchesFilter && matchesQuery
        }
    }

    val grouped = remember(filtered) { filtered.groupBy { it.date } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("संपूर्ण हिशोब", style = MaterialTheme.typography.headlineSmall, color = primary)
                Row {
                    IconButton(onClick = { vm.exportCsvAndShare(context, filtered) }) {
                        Icon(AppIcons.Download, contentDescription = "CSV एक्सपोर्ट", tint = primary)
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(AppIcons.Settings, contentDescription = "सेटिंग्ज")
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("शोधा (तारीख, टीप, नाव)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(selected = filter == "all", onClick = { filter = "all" }, label = { Text("सर्व") })
                FilterChip(selected = filter == "income", onClick = { filter = "income" }, label = { Text("उत्पन्न") })
                FilterChip(selected = filter == "expense", onClick = { filter = "expense" }, label = { Text("खर्च") })
                ExpenseCategory.entries.forEach { cat ->
                    FilterChip(selected = filter == cat.code, onClick = { filter = cat.code }, label = { Text(cat.labelMr) })
                }
            }
        }

        if (grouped.isEmpty()) {
            item {
                Text("कोणत्याही नोंदी सापडल्या नाहीत.", color = TextMuted)
            }
        } else {
            grouped.forEach { (date, list) ->
                item(key = "hdr_$date") {
                    Text(
                        date,
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(list, key = { it.id }) { entry ->
                    val isIncome = entry.type == "income"
                    Card(
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, CardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editingEntry = entry }
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                val title = if (isIncome) {
                                    buildString {
                                        append("उत्पन्न")
                                        entry.crates?.let { append(" · $it क्रेट") }
                                        entry.grade?.let { append(" · $it") }
                                    }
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
                                style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                                color = if (isIncome && entry.amount >= 0) primary else ClayRed
                            )
                            Icon(AppIcons.Edit, contentDescription = "दुरुस्त करा", tint = TextMuted, modifier = Modifier.padding(start = 6.dp))
                        }
                    }
                }
            }
        }
    }

    editingEntry?.let { entry ->
        EntryBottomSheet(
            initialEntry = entry,
            defaultType = entry.type,
            defaultDate = entry.date,
            batches = batches,
            settings = settings,
            onDismiss = { editingEntry = null },
            onSave = { vm.saveEntry(it) },
            onDelete = { vm.deleteEntry(it) }
        )
    }
}
