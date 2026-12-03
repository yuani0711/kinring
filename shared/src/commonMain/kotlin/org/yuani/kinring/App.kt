package org.yuani.kinring

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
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
import org.yuani.kinring.platform.PlatformServices
import org.yuani.kinring.platform.platformServices
import org.yuani.kinring.platform.rememberFileAccess
import org.yuani.kinring.ui.CreateScreen
import org.yuani.kinring.ui.GatherMode
import org.yuani.kinring.ui.GatherScreen
import org.yuani.kinring.ui.Header
import org.yuani.kinring.ui.Tab
import org.yuani.kinring.ui.TabBar
import org.yuani.kinring.ui.UnsupportedPlatform
import org.yuani.kinring.ui.theme.KinringTheme
import org.yuani.kinring.voice.VoiceNote

/** Windows at least this wide get two columns instead of one. */
private val TWO_COLUMNS = 880.dp

/**
 * One screen with three tabs that walks through the whole cycle: make a
 * kit, open it, and practise opening it.
 *
 * On a wide window the header and tabs stay put and the two columns of
 * each screen scroll separately. On a narrow one the page scrolls as a
 * whole and the tabs stick to the top once the header has gone by.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun App() {
    KinringTheme {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val services = remember { platformServices() }
            var tab by remember { mutableStateOf(Tab.PREPARE) }
            val state = remember { KitState() }

            BoxWithConstraints(modifier = Modifier.fillMaxSize().safeContentPadding()) {
                val wide = maxWidth >= TWO_COLUMNS
                val tabs: @Composable () -> Unit = { TabBar(selected = tab, onSelect = { tab = it }) }
                val content: @Composable () -> Unit = {
                    if (services == null) UnsupportedPlatform() else Screens(tab, services, state, wide)
                }

                if (wide) {
                    Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                        val column = Modifier.widthIn(max = 1120.dp).fillMaxWidth().padding(horizontal = 40.dp)
                        Column(
                            modifier = column.padding(top = 24.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(24.dp),
                        ) {
                            Header()
                            tabs()
                        }
                        Box(modifier = column.weight(1f)) { content() }
                    }
                } else {
                    val column = Modifier.widthIn(max = 600.dp).fillMaxWidth().padding(horizontal = 20.dp)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        item { Box(column.padding(top = 24.dp, bottom = 16.dp)) { Header() } }
                        stickyHeader {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) { Box(column) { tabs() } }
                        }
                        item { Box(column.padding(top = 16.dp, bottom = 48.dp)) { content() } }
                    }
                }
            }
        }
    }
}

/** The kit in hand, shared by all three tabs. */
private class KitState {
    var kit by mutableStateOf<CreatedKit?>(null)
    var kitOwner by mutableStateOf("")
    var kitFile by mutableStateOf<ByteArray?>(null)
    var kitName by mutableStateOf("")

    /** A voice message recorded for the next kit, kept while switching tabs. */
    var draftVoice by mutableStateOf<VoiceNote?>(null)

    /**
     * Bumped whenever a different kit is in hand, so codes typed for the
     * old kit are not kept for the new one.
     */
    var generation by mutableStateOf(0)
}

/**
 * The selected tab's screen. Switching tabs slides the screens in the
 * direction of the tab, matching the pill that slides in the tab bar.
 */
@Composable
private fun Screens(tab: Tab, services: PlatformServices, state: KitState, wide: Boolean) {
    val vault = remember(services) { KitVault(services.cipher, services.random) }
    val files = rememberFileAccess(services)
    val saved = rememberSaveableStateHolder()

    AnimatedContent(targetState = tab, transitionSpec = { slideBetweenTabs() }, label = "tabs") { shown ->
        val key = if (shown == Tab.PREPARE) "create" else "${shown.name}-${state.generation}"
        saved.SaveableStateProvider(key) {
            when (shown) {
                Tab.PREPARE -> CreateScreen(
                    vault = vault,
                    kit = state.kit,
                    kitOwner = state.kitOwner,
                    files = files,
                    recorder = services.recorder,
                    player = services.player,
                    draftVoice = state.draftVoice,
                    onDraftVoice = { state.draftVoice = it },
                    onCreated = { made, owner ->
                        state.kit = made
                        state.kitOwner = owner
                        state.kitFile = made.kitFile
                        state.kitName = "the one made just now"
                        state.generation++
                    },
                    wide = wide,
                )
                Tab.OPEN, Tab.DRILL -> GatherScreen(
                    mode = if (shown == Tab.OPEN) GatherMode.OPEN else GatherMode.DRILL,
                    vault = vault,
                    kitFile = state.kitFile,
                    kitName = state.kitName,
                    files = files,
                    player = services.player,
                    onKitFile = { bytes, name ->
                        state.kitFile = bytes
                        state.kitName = name
                        state.generation++
                    },
                    wide = wide,
                )
            }
        }
    }
}

private fun AnimatedContentTransitionScope<Tab>.slideBetweenTabs(): ContentTransform {
    val direction = if (targetState.ordinal > initialState.ordinal) 1 else -1
    return (slideInHorizontally(tween(320)) { width -> direction * width / 5 } + fadeIn(tween(320))) togetherWith
        (slideOutHorizontally(tween(220)) { width -> -direction * width / 5 } + fadeOut(tween(220)))
}
