package com.bhopala.hishob

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.lilav.LilavScreen
import com.bhopala.hishob.ui.screens.CropsScreen
import com.bhopala.hishob.ui.screens.LedgerScreen
import com.bhopala.hishob.ui.screens.ReportsScreen
import com.bhopala.hishob.ui.screens.TodayScreen
import com.bhopala.hishob.ui.theme.BgOffWhite
import com.bhopala.hishob.ui.theme.BhopalaTheme
import com.bhopala.hishob.ui.theme.GourdGreen
import com.bhopala.hishob.ui.theme.GourdGreenSoft
import com.bhopala.hishob.ui.theme.TextMuted

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BhopalaTheme {
                BhopalaMainApp()
            }
        }
    }
}

@Composable
private fun BhopalaMainApp(vm: MainViewModel = viewModel()) {
    val tabs = listOf(
        NavTab("लिलाव", Icons.Default.Calculate),
        NavTab("आज", Icons.Default.Today),
        NavTab("हिशोब", Icons.Default.ReceiptLong),
        NavTab("पीक", Icons.Default.Eco),
        NavTab("रिपोर्ट", Icons.Default.BarChart)
    )
    // Default open on Tab 0: लिलाव
    var activeTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = BgOffWhite,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = activeTab == index,
                        onClick = { activeTab = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GourdGreen,
                            selectedTextColor = GourdGreen,
                            indicatorColor = GourdGreenSoft,
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        val mod = Modifier.padding(padding)
        when (activeTab) {
            0 -> LilavScreen(vm = vm, modifier = mod)
            1 -> TodayScreen(vm = vm, onGoToLilav = { activeTab = 0 }, modifier = mod)
            2 -> LedgerScreen(vm = vm, modifier = mod)
            3 -> CropsScreen(vm = vm, modifier = mod)
            4 -> ReportsScreen(vm = vm, modifier = mod)
        }
    }
}
