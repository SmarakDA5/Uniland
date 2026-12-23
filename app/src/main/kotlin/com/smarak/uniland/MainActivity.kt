package com.smarak.uniland

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smarak.core.common.UnilandSettings
import com.smarak.core.datastore.UnilandPreferences
import com.smarak.core.design.UniDesign
import com.smarak.core.design.UniTheme
import com.smarak.uniland.feature.dragdrop.ShareShelfScreen
import com.smarak.uniland.feature.settings.CalibrationScreen
import com.smarak.uniland.feature.settings.UnilandHomeScreen
import com.smarak.uniland.feature.settings.UnilandSettingsScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = UnilandPreferences(applicationContext)

        setContent {
            val settings by prefs.settingsFlow.collectAsState(initial = UnilandSettings())
            UniTheme(
                darkTheme = settings.shared.darkTheme,
                followSystem = settings.shared.followSystemTheme,
                accentId = settings.shared.accentId,
                useDynamicColor = settings.themeMode.id == "dynamic",
            ) {
                UnilandAppShell(prefs = prefs)
            }
        }
    }
}

private data class NavTab(val label: String, val icon: ImageVector)

@Composable
private fun UnilandAppShell(prefs: UnilandPreferences) {
    val tabs = remember {
        listOf(
            NavTab("Island", Icons.Rounded.Home),
            NavTab("Calibrate", Icons.Rounded.Tune),
            NavTab("Shelf", Icons.Rounded.Share),
            NavTab("Settings", Icons.Rounded.Settings),
        )
    }
    var selectedTab by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(UniDesign.colors.background)
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            when (selectedTab) {
                0 -> UnilandHomeScreen(
                    prefs = prefs,
                    onNavigateCalibration = { selectedTab = 1 },
                    onNavigateShare = { selectedTab = 2 },
                )
                1 -> CalibrationScreen(prefs = prefs)
                2 -> ShareShelfScreen(prefs = prefs)
                else -> UnilandSettingsScreen(prefs = prefs)
            }
        }

        // Floating OriginOS-inspired pill bottom navigation
        Surface(
            color = UniDesign.colors.card.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, UniDesign.colors.border),
            shape = CircleShape,
            shadowElevation = 12.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { idx, tab ->
                    val active = idx == selectedTab
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) UniDesign.colors.accentSoft else Color.Transparent)
                            .clickable { selectedTab = idx }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (active) UniDesign.colors.accent else UniDesign.colors.textSecondary,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            fontSize = 10.sp,
                            color = if (active) UniDesign.colors.accent else UniDesign.colors.textSecondary,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
        }
    }
}
