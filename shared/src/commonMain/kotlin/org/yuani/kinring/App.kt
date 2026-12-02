package org.yuani.kinring

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import org.yuani.kinring.ui.theme.KinringTheme

/** Windows at least this wide get two columns instead of one. */
private val TWO_COLUMNS = 880.dp

/**
 * One screen with three tabs that walks through the whole cycle: make a
 * kit, open it, and practise opening it.
 */
@Composable
fun App() {
    KinringTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val services = remember { platformServices() }
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val wide = maxWidth >= TWO_COLUMNS
                Box(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // A readable column on narrow screens; two columns, still
                    // with a sensible limit, on wide ones.
                    Column(
                        modifier = Modifier
                            .widthIn(max = if (wide) 1120.dp else 600.dp)
                            .fillMaxWidth()
                            .safeContentPadding()
                            .padding(horizontal = if (wide) 40.dp else 20.dp, vertical = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        Header()
                        if (services == null) {
                            UnsupportedPlatform()
                        } else {
                            val vault = remember(services) { KitVault(services.cipher, services.random) }
                            var tab by remember { mutableStateOf(Tab.PREPARE) }
                            var kit by remember { mutableStateOf<CreatedKit?>(null) }
                            var kitOwner by remember { mutableStateOf("") }
                            var kitFile by remember { mutableStateOf<ByteArray?>(null) }
                            var kitName by remember { mutableStateOf("") }
                            // Bumped whenever a different kit is in hand, so codes
                            // typed for the old kit are not kept for the new one.
                            var generation by remember { mutableStateOf(0) }
                            val tabs = rememberSaveableStateHolder()

                            TabBar(selected = tab, onSelect = { tab = it })
                            val stateKey = if (tab == Tab.PREPARE) "create" else "${tab.name}-$generation"
                            tabs.SaveableStateProvider(stateKey) {
                                when (tab) {
                                    Tab.PREPARE -> CreateScreen(
                                        vault = vault,
                                        kit = kit,
                                        kitOwner = kitOwner,
                                        files = services.files,
                                        onCreated = { made, owner ->
                                            kit = made
                                            kitOwner = owner
                                            kitFile = made.kitFile
                                            kitName = "the one made just now"
                                            generation++
                                        },
                                        wide = wide,
                                    )
                                    Tab.OPEN, Tab.DRILL -> GatherScreen(
                                        mode = if (tab == Tab.OPEN) GatherMode.OPEN else GatherMode.DRILL,
                                        vault = vault,
                                        kitFile = kitFile,
                                        kitName = kitName,
                                        files = services.files,
                                        onKitFile = { bytes, name ->
                                            kitFile = bytes
                                            kitName = name
                                            generation++
                                        },
                                        wide = wide,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
