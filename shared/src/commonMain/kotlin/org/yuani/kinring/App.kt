package org.yuani.kinring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.yuani.kinring.kit.CreatedKit
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.platform.platformServices
import org.yuani.kinring.ui.CreateScreen
import org.yuani.kinring.ui.GatherMode
import org.yuani.kinring.ui.GatherScreen
import org.yuani.kinring.ui.Header
import org.yuani.kinring.ui.Tab
import org.yuani.kinring.ui.TabBar
import org.yuani.kinring.ui.UnsupportedPlatform

/**
 * The first working version of the app: a single screen with three tabs
 * that walks through the whole cycle with a kit held in memory.
 */
@Composable
fun App() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val services = remember { platformServices() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeContentPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Header()
                if (services == null) {
                    UnsupportedPlatform()
                } else {
                    val vault = remember(services) { KitVault(services.cipher, services.random) }
                    var tab by remember { mutableStateOf(Tab.CREATE) }
                    var kit by remember { mutableStateOf<CreatedKit?>(null) }

                    TabBar(selected = tab, onSelect = { tab = it })
                    // A new kit resets what was typed on the other tabs.
                    key(kit) {
                        when (tab) {
                            Tab.CREATE -> CreateScreen(vault = vault, kit = kit, onCreated = { kit = it })
                            Tab.OPEN -> GatherScreen(GatherMode.OPEN, vault, kit?.kitFile)
                            Tab.DRILL -> GatherScreen(GatherMode.DRILL, vault, kit?.kitFile)
                        }
                    }
                }
            }
        }
    }
}
