package com.bhopala.hishob.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bhopala.hishob.data.AppMode
import com.bhopala.hishob.data.ButtonSizePref
import com.bhopala.hishob.data.FontScalePref
import com.bhopala.hishob.data.ThemeAccent
import com.bhopala.hishob.domain.LilavMath
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.theme.BgOffWhite
import com.bhopala.hishob.ui.theme.CardBorder
import com.bhopala.hishob.ui.theme.CardWhite
import com.bhopala.hishob.ui.theme.ClayRed
import com.bhopala.hishob.ui.theme.GourdGreen
import com.bhopala.hishob.ui.theme.TabularNumberStyle
import com.bhopala.hishob.ui.theme.TextMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: MainViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsState()
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    var hamaliText by remember(settings.hamaliPerCrate) {
        mutableStateOf(LilavMath.formatRsPlain(settings.hamaliPerCrate))
    }
    var bhadaText by remember(settings.bhadaPerCrate) {
        mutableStateOf(LilavMath.formatRsPlain(settings.bhadaPerCrate))
    }
    var newFarmerName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgOffWhite)
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onClose) {
                    Icon(AppIcons.ArrowBack, contentDescription = "मागे", tint = primary)
                }
                Text("सेटिंग्ज", style = MaterialTheme.typography.headlineSmall, color = primary)
            }
            OutlinedButton(onClick = onClose) {
                Text("पूर्ण", fontWeight = FontWeight.Bold, color = primary)
            }
        }

        // 1. App Mode (Simple vs Full — respectful wording)
        SectionCard(title = "अ‍ॅप प्रकार", subtitle = "तुम्हाला जसे सोपे वाटेल तसे निवडा") {
            AppMode.entries.forEach { mode ->
                val selected = settings.appMode == mode
                Surface(
                    color = if (selected) primarySoft else CardWhite,
                    border = BorderStroke(1.dp, if (selected) primary else CardBorder),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.setAppMode(mode) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = { vm.setAppMode(mode) })
                        Column(Modifier.weight(1f)) {
                            Text(mode.labelMr, fontWeight = FontWeight.Bold)
                            Text(mode.descMr, style = MaterialTheme.typography.labelMedium, color = TextMuted)
                        }
                    }
                }
            }
        }

        // 2. Layout, Visuals & Readability
        SectionCard(title = "दिसणे आणि अक्षरे", subtitle = "वाचायला व वापरायला सोयीचे करा") {
            Text("अक्षराचा आकार", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontScalePref.entries.forEach { pref ->
                    FilterChip(
                        selected = settings.fontScale == pref,
                        onClick = { vm.setFontScale(pref) },
                        label = { Text(pref.labelMr) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("बटणांचा आकार", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ButtonSizePref.entries.forEach { pref ->
                    FilterChip(
                        selected = settings.buttonSize == pref,
                        onClick = { vm.setButtonSize(pref) },
                        label = { Text(pref.labelMr) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text("अ‍ॅपचा रंग", style = MaterialTheme.typography.labelMedium, color = TextMuted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val swatches = listOf(
                    ThemeAccent.GREEN to Color(0xFF1F6B3B),
                    ThemeAccent.BLUE to Color(0xFF1D5B8A),
                    ThemeAccent.BROWN to Color(0xFF6B4423)
                )
                swatches.forEach { (accent, color) ->
                    val active = settings.themeAccent == accent
                    Surface(
                        color = if (active) color.copy(alpha = 0.14f) else CardWhite,
                        border = BorderStroke(if (active) 2.dp else 1.dp, if (active) color else CardBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { vm.setThemeAccent(accent) }
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(color)
                            )
                            Text("  ${accent.labelMr}", fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
        }

        // 3. Guidance & Detail Level
        SectionCard(title = "माहिती व मदत", subtitle = "कॅल्क्युलेटरमध्ये किती तपशील दिसायचा ते ठरवा") {
            ToggleRow(
                title = "पायरी सूचना दाखवा",
                desc = "कोणत्या डब्यात काय भरायचे याची छोटी सूचना",
                checked = settings.showGuideHints,
                onCheckedChange = { vm.setShowGuideHints(it) }
            )
            ToggleRow(
                title = "गणिताचे स्पष्टीकरण दाखवा",
                desc = "रोख ÷ क्रेट = दर → भाडे वजा = निव्वळ",
                checked = settings.showMathDetail,
                onCheckedChange = { vm.setShowMathDetail(it) }
            )
        }

        // 4. Hamali & Bhada Rates
        SectionCard(title = "हमाली व भाडे दर (प्रति क्रेट)", subtitle = "सर्व कॅल्क्युलेटरमध्ये हे दर वापरले जातील") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hamaliText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) hamaliText = v },
                    label = { Text("हमाली (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = bhadaText,
                    onValueChange = { v -> if (v.isEmpty() || v.matches(Regex("^\\d*\\.?\\d*$"))) bhadaText = v },
                    label = { Text("भाडे (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            val totalCut = (hamaliText.toDoubleOrNull() ?: 0.0) + (bhadaText.toDoubleOrNull() ?: 0.0)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "एकूण कट: ${LilavMath.formatRs(totalCut)} / क्रेट",
                    style = TabularNumberStyle.copy(fontWeight = FontWeight.Bold),
                    color = ClayRed
                )
                Button(
                    onClick = {
                        vm.updateDeductions(
                            hamaliText.toDoubleOrNull() ?: settings.hamaliPerCrate,
                            bhadaText.toDoubleOrNull() ?: settings.bhadaPerCrate
                        )
                        Toast.makeText(context, "हमाली व भाडे दर जतन झाले", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) { Text("दर जतन करा") }
            }
        }

        // 5. Saved Farmer Names Manager
        SectionCard(title = "जतन केलेली शेतकरी नावे (${settings.savedFarmerNames.size}/24)", subtitle = "चुकीचे नाव काढण्यासाठी त्यावर टॅप करा") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newFarmerName,
                    onValueChange = { newFarmerName = it },
                    label = { Text("नवीन नाव जोडा") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val n = newFarmerName.trim()
                        if (n.isNotEmpty()) {
                            vm.saveFarmerName(n)
                            newFarmerName = ""
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primary)
                ) { Text("जोडा") }
            }
            if (settings.savedFarmerNames.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    settings.savedFarmerNames.forEach { name ->
                        FilterChip(
                            selected = false,
                            onClick = { vm.removeFarmerName(name) },
                            label = { Text(name) },
                            trailingIcon = {
                                Icon(AppIcons.Close, contentDescription = "काढा", modifier = Modifier.size(14.dp), tint = ClayRed)
                            }
                        )
                    }
                }
            }
        }

        // Reset Visual Defaults
        OutlinedButton(
            onClick = {
                vm.resetVisualSettings()
                Toast.makeText(context, "मूळ सेटिंग्ज परत आणल्या", Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("दिसणे व रंग मूळ स्थितीत आणा", color = GourdGreen)
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun SectionCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, CardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = TextMuted)
            content()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(desc, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
