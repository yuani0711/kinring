package org.yuani.kinring.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.launch
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.kit.CreatedKit
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.KitText
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.platform.FileAccess
import org.yuani.kinring.platform.VoicePlayer
import org.yuani.kinring.platform.VoiceRecorder
import org.yuani.kinring.print.FamilyGuide
import org.yuani.kinring.print.PrintSheet
import org.yuani.kinring.qr.ShareQr
import org.yuani.kinring.sharing.KeyShare
import org.yuani.kinring.ui.theme.KinringColors
import org.yuani.kinring.voice.VoiceNote

private const val MAX_CARDS = 10

/**
 * Preparing a kit is a real sequence, so it is shown as numbered steps:
 * write what the family needs, choose who holds a card, make the cards.
 *
 * On a wide window the steps stay on the left and the cards appear on
 * the right, beside the choices that produced them.
 */
@Composable
fun CreateScreen(
    vault: KitVault,
    kit: CreatedKit?,
    kitOwner: String,
    files: FileAccess?,
    recorder: VoiceRecorder?,
    player: VoicePlayer?,
    draftVoice: VoiceNote?,
    onDraftVoice: (VoiceNote?) -> Unit,
    onCreated: (CreatedKit, String) -> Unit,
    wide: Boolean,
) {
    // Saveable, so switching tabs and coming back keeps what was written.
    var owner by rememberSaveable { mutableStateOf("") }
    var unlock by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var letter by rememberSaveable { mutableStateOf("") }
    var threshold by rememberSaveable { mutableStateOf(3) }
    var cardCount by rememberSaveable { mutableStateOf(5) }
    var sealed by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    // The kit made during this visit to the tab; its cards are revealed
    // with a little ceremony. Coming back to the tab later just shows them.
    var justMade by remember { mutableStateOf<CreatedKit?>(null) }
    val scope = rememberCoroutineScope()

    val written = unlock.isNotBlank() || email.isNotBlank() || letter.isNotBlank() || draftVoice != null
    val steps: @Composable () -> Unit = {
        Column {
            Step(1, "Write what your family will need", if (written) StepState.DONE else StepState.CURRENT) {
                OutlinedTextField(owner, { owner = it }, label = { Text("Your name") }, modifier = Modifier.fillMaxWidth())
                GroupLabel("Practical things")
                OutlinedTextField(
                    unlock, { unlock = it },
                    label = { Text("How to unlock your phone") },
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    email, { email = it },
                    label = { Text("Your main email account") },
                    modifier = Modifier.fillMaxWidth(),
                )
                GroupLabel("Words for your family")
                OutlinedTextField(
                    letter, { letter = it },
                    label = { Text("A letter") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                VoiceRecorderPanel(recorder, player, draftVoice, onDraftVoice)
            }
            Step(
                2,
                "Choose who holds a card",
                when {
                    kit != null -> StepState.DONE
                    written -> StepState.CURRENT
                    else -> StepState.UPCOMING
                },
            ) {
                Counter("Cards to hand out", cardCount, 2..MAX_CARDS) {
                    cardCount = it
                    threshold = threshold.coerceAtMost(it)
                }
                Counter("Cards needed to open", threshold, 2..cardCount) { threshold = it }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    WaxSeal(side = 40.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Add a sealed card", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Kept in a bank box or with a lawyer. Without it, even the whole family cannot open the kit.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = sealed,
                        onCheckedChange = { sealed = it },
                        // The theme's outline is a pale hairline colour, too faint
                        // for the thumb of a switch that is off.
                        colors = SwitchDefaults.colors(
                            uncheckedThumbColor = KinringColors.InkSoft,
                            uncheckedBorderColor = KinringColors.InkSoft,
                            uncheckedTrackColor = KinringColors.Paper,
                        ),
                    )
                }
                // On a narrow screen there is no preview beside the steps, so
                // the rule is spelled out here instead.
                if (!wide) Text(Messages.plan(threshold, cardCount, sealed), style = MaterialTheme.typography.bodyLarge)
            }
            Step(
                3,
                "Make the cards",
                when {
                    kit != null -> StepState.DONE
                    written -> StepState.CURRENT
                    else -> StepState.UPCOMING
                },
                last = true,
            ) {
                Button(
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    onClick = {
                        val entries = buildEntries(unlock, email, letter)
                        if (entries.isEmpty() && draftVoice == null) {
                            error = "Write at least one thing for your family first."
                            return@Button
                        }
                        error = null
                        busy = true
                        scope.launch {
                            try {
                                val content = KitContent(owner.trim(), nowEpochSeconds(), entries, draftVoice)
                                val made = vault.create(content, threshold, cardCount, sealed)
                                justMade = made
                                onCreated(made, owner.trim())
                            } catch (tooMuch: KitException) {
                                error = "That is more than one kit can hold. Shorten the letter or the recording."
                            } finally {
                                busy = false
                            }
                        }
                    },
                ) {
                    Text(
                        if (kit == null) "Make the cards" else "Make new cards",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                error?.let { ErrorText(it) }
            }
        }
    }

    if (wide) {
        // Each column scrolls on its own, so a long set of cards never
        // leaves the steps scrolled out of sight, or the other way round.
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Column(modifier = Modifier.weight(1f).paneScroll()) { steps() }
            Column(modifier = Modifier.weight(1f).paneScroll(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (kit == null) PlanPreview(threshold, cardCount, sealed) else ShareCards(kit, kitOwner, files, reveal = kit === justMade)
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            steps()
            if (kit != null) ShareCards(kit, kitOwner, files, reveal = kit === justMade)
        }
    }
}

/** A labelled number with large minus and plus buttons. */
@Composable
private fun Counter(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        OutlinedIconButton(
            enabled = value > range.first,
            onClick = { onChange(value - 1) },
            modifier = Modifier.semantics { contentDescription = "Fewer" },
        ) { Text("−", style = MaterialTheme.typography.titleLarge) }
        Text("$value", style = MaterialTheme.typography.headlineSmall)
        OutlinedIconButton(
            enabled = value < range.last,
            onClick = { onChange(value + 1) },
            modifier = Modifier.semantics { contentDescription = "More" },
        ) { Text("+", style = MaterialTheme.typography.titleLarge) }
    }
}

/** A small heading inside a step. */
@Composable
private fun GroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/**
 * The right-hand side before any cards exist: the choices in step 2 drawn
 * as the ring the family will see, updating as the numbers change, with
 * a few plain sentences on how the cards work.
 */
@Composable
private fun PlanPreview(threshold: Int, cardCount: Int, sealed: Boolean) {
    val held = (1..threshold).toSet() + if (sealed) setOf(KeyShare.SEALED_INDEX) else emptySet()
    val ring = RingState(cardCount = cardCount, needed = threshold, held = held, sealedRequired = sealed, complete = true)
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        KeyRing(ring, side = 240.dp, title = "$threshold of $cardCount", subtitle = "cards open it")
        // A narrower measure than the column, with room between points, so
        // the explanation reads as a few calm sentences rather than a block.
        Column(
            modifier = Modifier.widthIn(max = 440.dp).padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("How the cards will work", style = MaterialTheme.typography.titleMedium)
            Text(Messages.plan(threshold, cardCount, sealed), style = MaterialTheme.typography.bodyLarge)
            for (line in Messages.planDetails(sealed)) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(
                        Modifier.padding(top = 11.dp).size(6.dp).clip(CircleShape).background(KinringColors.Brass),
                    )
                    Text(
                        line,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShareCards(kit: CreatedKit, owner: String, files: FileAccess?, reveal: Boolean) {
    val cards = remember(kit) { kit.shares.map { Triple(it, ShareCode.encode(it), ShareQr.encode(it)) } }
    val here = remember { BringIntoViewRequester() }
    LaunchedEffect(kit) { if (reveal) here.bringIntoView() }

    Column(
        modifier = Modifier.bringIntoViewRequester(here),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        KeepTheKit(kit, owner, files)
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Hand out the cards", style = MaterialTheme.typography.titleLarge)
            Text("Give one card to each person, and only one.", style = MaterialTheme.typography.bodyLarge)
            for ((index, card) in cards.withIndex()) {
                val (share, code, qr) = card
                if (reveal) InkIn(key = index) { ShareCard(share, code, qr) } else ShareCard(share, code, qr)
            }
        }
        TryIt(cards.joinToString("\n") { it.second })
    }
}

/**
 * The kit itself and the ways to keep it, as one compact panel: a title
 * with an "i" for the explanation, one short line, and three buttons of
 * the same size in a row. The longer explanation is there for whoever
 * wants it, without making everyone read it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KeepTheKit(kit: CreatedKit, owner: String, files: FileAccess?) {
    var saved by remember(kit) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    var explained by remember { mutableStateOf(false) }
    val compact = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(20.dp)
            .animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Keep the kit", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Locked, so it is safe to copy. Losing every copy is the one mistake that cannot be undone.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            InfoButton(explained, "keeping the kit") { explained = !explained }
        }
        if (explained) {
            Text(
                "The kit holds everything you wrote and recorded, encrypted. It does not need hiding; it needs " +
                    "keeping. Put copies where your family will look: a shared drive, an email to each of them, a " +
                    "USB stick in a drawer. What must stay apart are the cards: never keep them all with the kit. " +
                    "The family guide explains, in plain words, what the kit is and how to open it. Print it, write " +
                    "in who holds each card and how to reach them, sign it, and keep it with the kit. Copy as text gives the same locked kit as letters, to send by message or email; " +
                    "with a voice message it is long, so saving the file is easier.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        // A 2×2 grid of equal buttons: the kit itself on the first row
        // (as a file, or as text), what goes to the family on the second.
        val kitText = remember(kit) { KitText.encode(kit.kitFile) }
        val cell = Modifier.fillMaxWidth()
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (files != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        contentPadding = compact,
                        onClick = scope.launchOnClick {
                            files.save("${fileStem(owner)}.kinring", kit.kitFile)?.let { saved = "Kit saved as $it." }
                        },
                    ) { Text("Save kit file", style = MaterialTheme.typography.labelLarge) }
                    // Text works on every platform and carries the kit to
                    // another device by any messenger.
                    Box(Modifier.weight(1f)) { CopyButton(kitText, label = "Copy as text", modifier = cell) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = compact,
                        onClick = scope.launchOnClick {
                            val sheet = PrintSheet.html(kit.shares, owner).encodeToByteArray()
                            files.save("${fileStem(owner)} cards.html", sheet)?.let {
                                saved = "Cards saved as $it. Open it in a browser and print."
                            }
                        },
                    ) { Text("Print cards", style = MaterialTheme.typography.labelLarge) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = compact,
                        onClick = scope.launchOnClick {
                            val kitName = "${fileStem(owner)}.kinring"
                            val content = kit.content
                            val guide = FamilyGuide.html(
                                shares = kit.shares,
                                ownerName = owner,
                                kitFileName = kitName,
                                letter = content.entries.any { it.category == KitCategory.LETTER },
                                voice = content.voice != null,
                                practical = content.entries.any { it.category != KitCategory.LETTER },
                                madeOnEpochSeconds = content.updatedAtEpochSeconds,
                            ).encodeToByteArray()
                            files.save("How to open ${fileStem(owner)}.html", guide)?.let {
                                saved = "Guide saved as $it. Print it, write in who holds each card, and sign it."
                            }
                        },
                    ) { Text("Family guide", style = MaterialTheme.typography.labelLarge) }
                }
            } else {
                // Without file dialogs, text is the only way to keep the kit.
                CopyButton(kitText, label = "Copy as text", modifier = cell)
            }
        }
        saved?.let {
            Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** A quiet panel at the end for trying Kinring out with every code at once. */
@Composable
private fun TryIt(allCodes: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Try it", style = MaterialTheme.typography.titleMedium)
        Text(
            "Copy every code and paste some of them into Open or Practice to see the kit come back. " +
                "This is only for trying Kinring out: in real use, the codes are never kept together.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CopyButton(allCodes, label = "Copy all codes")
    }
}

private fun buildEntries(unlock: String, email: String, letter: String): List<KitEntry> = listOfNotNull(
    unlock.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.DEVICE_UNLOCK, "Phone", it) },
    email.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.EMAIL, "Main email", it) },
    letter.trim().takeIf { it.isNotEmpty() }?.let { KitEntry(KitCategory.LETTER, "To my family", it, "my family") },
)

@OptIn(ExperimentalTime::class)
private fun nowEpochSeconds(): Long = Clock.System.now().epochSeconds
