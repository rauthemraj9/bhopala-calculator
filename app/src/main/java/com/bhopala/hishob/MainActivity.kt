package com.bhopala.hishob

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bhopala.hishob.data.AppMode
import com.bhopala.hishob.ui.MainViewModel
import com.bhopala.hishob.ui.components.AppIcons
import com.bhopala.hishob.ui.lilav.LilavScreen
import com.bhopala.hishob.ui.screens.CropsScreen
import com.bhopala.hishob.ui.screens.LedgerScreen
import com.bhopala.hishob.ui.screens.ReportsScreen
import com.bhopala.hishob.ui.screens.SettingsScreen
import com.bhopala.hishob.ui.screens.TodayScreen
import com.bhopala.hishob.ui.theme.BgOffWhite
import com.bhopala.hishob.ui.theme.BhopalaTheme
import com.bhopala.hishob.ui.theme.TextMuted

private data class NavTab(val label: String, val icon: ImageVector)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.settings.collectAsState()
            BhopalaTheme(
                accent = settings.themeAccent,
                fontScale = settings.fontScale
            ) {
                BhopalaMainApp(vm = vm)
            }
        }
    }
}

@Composable
private fun BhopalaMainApp(vm: MainViewModel) {
    val settings by vm.settings.collectAsState()
    val tabs = listOf(
        NavTab("लिलाव", AppIcons.Calculator),
        NavTab("आज", AppIcons.Calendar),
        NavTab("हिशोब", AppIcons.Ledger),
        NavTab("पीक", AppIcons.Plant),
        NavTab("रिपोर्ट", AppIcons.Chart)
    )
    var activeTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    if (showSettings) {
        SettingsScreen(vm = vm, onClose = { showSettings = false })
        return
    }

    val isFullMode = settings.appMode == AppMode.FULL
    val primary = MaterialTheme.colorScheme.primary
    val primarySoft = MaterialTheme.colorScheme.primaryContainer

    Scaffold(
        containerColor = BgOffWhite,
        bottomBar = {
            if (isFullMode) {
                NavigationBar(containerColor = Color.White) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = activeTab == index,
                            onClick = { activeTab = index },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = primary,
                                selectedTextColor = primary,
                                indicatorColor = primarySoft,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        val mod = Modifier.padding(padding)
        if (!isFullMode || activeTab == 0) {
            LilavScreen(vm = vm, onOpenSettings = { showSettings = true }, modifier = mod)
        } else {
            when (activeTab) {
                1 -> TodayScreen(vm = vm, onGoToLilav = { activeTab = 0 }, onOpenSettings = { showSettings = true }, modifier = mod)
                2 -> LedgerScreen(vm = vm, onOpenSettings = { showSettings = true }, modifier = mod)
                3 -> CropsScreen(vm = vm, onOpenSettings = { showSettings = true }, modifier = mod)
                4 -> ReportsScreen(vm = vm, onOpenSettings = { showSettings = true }, modifier = mod)
            }
        }
    }
}
