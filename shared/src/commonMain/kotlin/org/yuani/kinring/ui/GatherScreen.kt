package org.yuani.kinring.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.yuani.kinring.encoding.ShareCode
import org.yuani.kinring.flow.CodeEntry
import org.yuani.kinring.flow.LineStatus
import org.yuani.kinring.flow.ShareCollector
import org.yuani.kinring.kit.DrillResult
import org.yuani.kinring.kit.KitCategory
import org.yuani.kinring.kit.KitContent
import org.yuani.kinring.kit.KitEntry
import org.yuani.kinring.kit.KitException
import org.yuani.kinring.kit.KitText
import org.yuani.kinring.kit.KitTextExport
import org.yuani.kinring.kit.KitVault
import org.yuani.kinring.platform.FileAccess
import org.yuani.kinring.platform.VoicePlayer
import org.yuani.kinring.print.Keepsake

/** Whether gathering ends by opening the kit or by practising. */
enum class GatherMode { OPEN, DRILL }

/**
 * Gather cards around the ring, then open the kit or practise.
 * Practice never shows the contents.
 *
 * On a wide window the cards are typed on the left and the ring and the
 * result sit on the right, so nothing moves out of sight. On a narrow
 * one everything is in a single column and the result is scrolled into
 * view when it appears.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GatherScreen(
    mode: GatherMode,
    vault: KitVault,
    kitFile: ByteArray?,
    kitName: String,
    files: FileAccess?,
    player: VoicePlayer?,
    onKitFile: (ByteArray, String) -> Unit,
    wide: Boolean,
) {
    var choosing by remember { mutableStateOf(false) }
    if (kitFile == null || choosing) {
        val choose: @Composable () -> Unit = {
            ChooseKit(
                vault = vault,
                files = files,
                onKitFile = { bytes, name ->
                    choosing = false
                    onKitFile(bytes, name)
                },
                onCancel = if (kitFile == null) null else ({ choosing = false }),
            )
        }
        if (wide) {
            // The left explains what opening takes, so the right can be
            // just the choice.
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
                Column(modifier = Modifier.weight(1f).paneScroll()) { HowItOpens(mode) }
                Column(modifier = Modifier.weight(1f).paneScroll()) { choose() }
            }
        } else {
            choose()
        }
        return
    }

    // Entered codes, one canonical code a line, and whatever is being
    // typed. Both survive switching tabs; what was opened does not, so a
    // kit never stays on screen after someone walks away from it.
    var codes by rememberSaveable { mutableStateOf("") }
    var input by rememberSaveable { mutableStateOf("") }
    var opened by remember { mutableStateOf<KitContent?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var passed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val gathered = remember(codes) { ShareCollector.collect(codes) }
    val entered = remember(codes) { codes.lines().filter { it.isNotBlank() } }
    val ring = gathered.ringState()
    val scope = rememberCoroutineScope()
    val result = remember { BringIntoViewRequester() }
    val ringSide by animateDpAsState(if (opened != null) 150.dp else 260.dp, tween(600), label = "ringSide")

    LaunchedEffect(opened, message) {
        if (opened != null || message != null) result.bringIntoView()
    }

    fun reset() {
        opened = null
        message = null
        passed = false
    }

    val intro: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Kit: $kitName",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(
                onClick = { choosing = true },
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            ) {
                Text("Use a different kit", style = MaterialTheme.typography.labelLarge)
            }
        }
        Text(
            if (mode == GatherMode.OPEN) {
                "Bring the cards together and add each card's code, in any order."
            } else {
                "Check that the cards still work, without opening the kit. Nothing inside is shown."
            },
            style = MaterialTheme.typography.bodyLarge,
        )
    }
    val entry: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((index, code) in entered.withIndex()) {
                val status = gathered.lines.firstOrNull { it.lineNumber == index + 1 }?.status
                InkIn(key = "$index-$code") {
                    EnteredCode(code, status, onRemove = {
                        codes = entered.filterIndexed { other, _ -> other != index }.joinToString("\n")
                        reset()
                    })
                }
            }
            OutlinedTextField(
                value = input,
                onValueChange = { typed ->
                    // Complete codes move to the list at once; anything else
                    // stays in the field, exactly as typed.
                    val absorbed = CodeEntry.absorb(typed)
                    if (absorbed.accepted.isEmpty()) {
                        input = typed
                    } else {
                        codes = (entered + absorbed.accepted).joinToString("\n")
                        input = absorbed.remaining
                    }
                    reset()
                },
                label = { Text(if (entered.isEmpty()) "Type or paste a card code" else "Add another card") },
                supportingText = {
                    val problem = CodeEntry.problem(input)
                    when {
                        problem != null -> Text(Messages.codeProblem(problem), color = MaterialTheme.colorScheme.error)
                        input.isNotBlank() -> Text("${CodeEntry.symbolCount(input)} of ${CodeEntry.CODE_SYMBOLS} characters")
                        else -> Text("Several codes can be pasted at once.")
                    }
                },
                isError = CodeEntry.problem(input) != null,
                minLines = 2,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                enabled = gathered.isComplete && !busy,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                onClick = {
                    busy = true
                    scope.launch {
                        try {
                            if (mode == GatherMode.OPEN) {
                                opened = vault.open(kitFile, gathered.shares)
                            } else {
                                val checked = vault.drill(kitFile, gathered.shares)
                                passed = checked == DrillResult.PASSED
                                message = Messages.practice(checked)
                            }
                        } catch (failure: KitException) {
                            message = Messages.openFailure(failure.reason)
                        } finally {
                            busy = false
                        }
                    }
                },
            ) {
                Text(
                    if (mode == GatherMode.OPEN) "Open the kit" else "Check the cards",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
    val outcome: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().bringIntoViewRequester(result),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            message?.let {
                if (passed) {
                    Text(
                        it,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = if (wide) TextAlign.Center else TextAlign.Start,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    ErrorText(it)
                }
            }
            opened?.let { content ->
                InkIn(content) {
                    KitContents(
                        content = content,
                        openedWith = Messages.openedWith(gathered.shares),
                        files = files,
                        player = player,
                        onClose = {
                            codes = ""
                            input = ""
                            reset()
                        },
                    )
                }
            }
        }
    }

    val reading = opened
    if (wide && reading != null) {
        // Once a kit is open, gathering is over: the whole width goes to
        // reading what was left, practical things on one side and letters
        // on the other.
        InkIn(reading) {
            ReadingView(
                content = reading,
                openedWith = Messages.openedWith(gathered.shares),
                files = files,
                player = player,
                onClose = {
                    codes = ""
                    input = ""
                    reset()
                },
            )
        }
    } else if (wide) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            Column(modifier = Modifier.weight(1f).paneScroll(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                intro()
                entry()
            }
            // The ring sits in the middle of its column, level with the
            // cards being entered, rather than pinned to the top.
            CenteredPane(Modifier.weight(1f)) {
                KeyRing(ring, side = ringSide)
                outcome()
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
            intro()
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                KeyRing(ring, side = ringSide.coerceAtMost(240.dp))
            }
            entry()
            outcome()
        }
    }
}

/**
 * One entered card: which card it is, the ends of its code so it can be
 * matched to the paper, and what is wrong with it, if anything.
 */
@Composable
private fun EnteredCode(code: String, status: LineStatus?, onRemove: () -> Unit) {
    val share = remember(code) { ShareCode.decode(code) }
    val problem = status?.let { Messages.entryProblem(it) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(
                1.dp,
                if (problem != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline,
                MaterialTheme.shapes.medium,
            )
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (share.isSealed) WaxSeal(side = 28.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(Messages.shareTitle(share), style = MaterialTheme.typography.titleSmall)
            Text(
                "${code.take(9)} \u2026 ${code.takeLast(4)}",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            problem?.let { ErrorText(it) }
        }
        TextButton(onClick = onRemove) { Text("Remove", style = MaterialTheme.typography.labelLarge) }
    }
}

/**
 * What opening a kit takes, as the same rail the Create tab uses, with
 * the first step current. Shown beside the choice of kit on wide windows.
 */
@Composable
private fun HowItOpens(mode: GatherMode) {
    Column {
        Step(1, "The kit", StepState.CURRENT) {
            Text(
                "The locked file made with the cards. It is safe to keep many copies, so look in email, " +
                    "shared drives and drawers.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Step(2, "Enough cards", StepState.UPCOMING) {
            Text(
                "Each person brings their card. The codes go in one at a time, in any order.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (mode == GatherMode.OPEN) {
            Step(3, "Read what was left", StepState.UPCOMING, last = true) {
                Text(
                    "Practical things on one side, letters and a voice message on the other.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            Step(3, "Check, without opening", StepState.UPCOMING, last = true) {
                Text(
                    "Practice confirms the cards work and shows nothing inside. Do it once a year.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Choosing which kit to open: a saved kit file, where the platform can
 * open files, or kit text pasted from a message, which works everywhere.
 *
 * @param onCancel returns to the kit already in use; null when there is none.
 */
@Composable
private fun ChooseKit(
    vault: KitVault,
    files: FileAccess?,
    onKitFile: (ByteArray, String) -> Unit,
    onCancel: (() -> Unit)?,
) {
    var error by remember { mutableStateOf<String?>(null) }
    var pasted by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            "Choose the kit",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "A file named something like \"Mei's kit.kinring\", or text beginning with ${KitText.FIRST_LINE}.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (files != null) {
            Button(
                modifier = Modifier.heightIn(min = 52.dp),
                onClick = scope.launchOnClick { error = pickKit(vault, files, onKitFile) },
            ) { Text("Open a kit file", style = MaterialTheme.typography.labelLarge) }
        }
        OutlinedTextField(
            value = pasted,
            onValueChange = {
                pasted = it
                error = null
            },
            label = { Text("Or paste the kit text") },
            minLines = 3,
            maxLines = 6,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                enabled = pasted.isNotBlank(),
                modifier = Modifier.heightIn(min = 52.dp),
                onClick = {
                    error = try {
                        val bytes = KitText.decode(pasted)
                        vault.inspect(bytes)
                        onKitFile(bytes, "pasted as text")
                        null
                    } catch (failure: KitException) {
                        Messages.openFailure(failure.reason)
                    }
                },
            ) { Text("Use this kit", style = MaterialTheme.typography.labelLarge) }
            if (onCancel != null) {
                TextButton(modifier = Modifier.heightIn(min = 52.dp), onClick = onCancel) {
                    Text("Keep the current kit", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        error?.let { ErrorText(it) }
    }
}

/**
 * Asks for a kit file and hands it on if it is one this version can read.
 *
 * @return a message to show if the file was not a usable kit; null if a
 *   kit was opened or the person cancelled.
 */
private suspend fun pickKit(vault: KitVault, files: FileAccess, onKitFile: (ByteArray, String) -> Unit): String? {
    val picked = files.open(KitVault.MAX_KIT_BYTES) ?: return null
    if (picked.tooLarge) return Messages.openFailure(KitException.Reason.TOO_LARGE)
    return try {
        vault.inspect(picked.bytes)
        onKitFile(picked.bytes, picked.name)
        null
    } catch (failure: KitException) {
        Messages.openFailure(failure.reason)
    }
}

/**
 * An opened kit on a wide window: who left it and when across the top,
 * with the actions, then what the family will need in one column and the
 * letters in the other, each scrolling on its own.
 */
@Composable
private fun ReadingView(
    content: KitContent,
    openedWith: String,
    files: FileAccess?,
    player: VoicePlayer?,
    onClose: () -> Unit,
) {
    val owner = content.ownerName.ifBlank { "Someone who loves you" }
    val (letters, practical) = content.entries.partition { it.category == KitCategory.LETTER }
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("$owner left this for you", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Updated ${KitTextExport.isoDate(content.updatedAtEpochSeconds)}. $openedWith",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            KitActions(content, openedWith, files, onClose)
        }
        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
            if (practical.isNotEmpty()) {
                Column(modifier = Modifier.weight(1f).paneScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("What you will need", style = MaterialTheme.typography.titleMedium)
                    for (entry in practical) PracticalEntry(entry)
                    WhereToStart(practical)
                }
            }
            val voice = content.voice
            if (letters.isNotEmpty() || voice != null) {
                Column(modifier = Modifier.weight(1f).paneScroll(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (voice != null) {
                        Text("In $owner's voice", style = MaterialTheme.typography.titleMedium)
                        VoicePlayback(voice, player)
                    }
                    if (letters.isNotEmpty()) {
                        Text(if (letters.size == 1) "A letter" else "Letters", style = MaterialTheme.typography.titleMedium)
                        for (entry in letters) LetterEntry(entry, owner)
                    }
                }
            }
        }
    }
}

/**
 * Keeping a copy and putting the kit away. The letter and the voice are
 * saved apart from the rest, as a page to keep for good; the practical
 * entries as text, with a plain word about keeping it private.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KitActions(content: KitContent, openedWith: String, files: FileAccess?, onClose: () -> Unit) {
    var saved by remember { mutableStateOf<String?>(null) }
    val stem = fileStem(content.ownerName)
    val scope = rememberCoroutineScope()
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (files != null && Keepsake.hasAny(content)) {
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = scope.launchOnClick {
                        val page = Keepsake.html(content, openedWith).encodeToByteArray()
                        files.save("From $stem.html", page)?.let {
                            saved = "Saved as $it. It opens in any web browser, and it is yours to keep and share."
                        }
                    },
                ) { Text(keepsakeLabel(content), style = MaterialTheme.typography.labelLarge) }
            }
            if (files != null) {
                OutlinedButton(
                    modifier = Modifier.heightIn(min = 48.dp),
                    onClick = scope.launchOnClick {
                        val text = KitTextExport.format(content, openedWith)
                        files.save("$stem.txt", text.encodeToByteArray())?.let {
                            saved = "Saved as $it. It holds what opens the accounts, unlocked: keep it on your own " +
                                "computer, do not send it to a group chat, and delete it when everything is done."
                        }
                    },
                ) { Text("Save as text", style = MaterialTheme.typography.labelLarge) }
            }
            Button(modifier = Modifier.heightIn(min = 48.dp), onClick = onClose) {
                Text("Close the kit", style = MaterialTheme.typography.labelLarge)
            }
        }
        saved?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private fun keepsakeLabel(content: KitContent): String {
    val letter = content.entries.any { it.category == KitCategory.LETTER }
    return when {
        letter && content.voice != null -> "Save the letter and voice"
        letter -> "Save the letter"
        else -> "Save the voice"
    }
}

/**
 * The opened kit: practical entries first, letters last and given room,
 * then a way to keep a copy and a way to put it away.
 */
@Composable
private fun KitContents(
    content: KitContent,
    openedWith: String,
    files: FileAccess?,
    player: VoicePlayer?,
    onClose: () -> Unit,
) {
    val owner = content.ownerName.ifBlank { "Someone who loves you" }
    val (letters, practical) = content.entries.partition { it.category == KitCategory.LETTER }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("$owner left this for you", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Updated ${KitTextExport.isoDate(content.updatedAtEpochSeconds)}. $openedWith",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        for (entry in practical) PracticalEntry(entry)
        content.voice?.let { VoicePlayback(it, player) }
        for (entry in letters) LetterEntry(entry, owner)
        if (practical.isNotEmpty()) WhereToStart(practical)
        KitActions(content, openedWith, files, onClose)
    }
}

/**
 * One practical entry, compact: what it is in small type, the value large
 * enough to read off the screen while typing it into a phone, and a way
 * to copy it.
 */
@Composable
private fun PracticalEntry(entry: KitEntry) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surface)
            .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "${entry.title} \u00b7 ${Messages.category(entry.category)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer { Text(entry.body, style = MaterialTheme.typography.titleMedium) }
        }
        CopyButton(entry.body)
    }
}

/**
 * A letter, given room: a quiet paper-coloured sheet, the greeting, the
 * words, and the writer's name at the foot, as a letter would have it.
 */
@Composable
private fun LetterEntry(entry: KitEntry, owner: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 28.dp, vertical = 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            if (entry.recipient.isNotBlank()) "To ${entry.recipient}," else entry.title,
            style = MaterialTheme.typography.titleMedium,
        )
        SelectionContainer {
            Text(entry.body, style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 30.sp))
        }
        Text(
            "\u2014 $owner",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.align(Alignment.End),
        )
    }
}

/**
 * Where a grieving family should begin, drawn from what the kit holds:
 * the phone first, because sign-in codes go to it; then the email, because
 * most other passwords reset through it; and a reminder to close the kit.
 */
@Composable
private fun WhereToStart(practical: List<KitEntry>) {
    val steps = buildList {
        if (practical.any { it.category == KitCategory.DEVICE_UNLOCK }) {
            add("Start with the phone. Many accounts send their sign-in codes to it.")
        }
        if (practical.any { it.category == KitCategory.EMAIL }) {
            add("Then the email account. Most other passwords can be reset through it.")
        }
        add("When you are done, close the kit. Anyone who can see this screen can read it.")
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Where to start", style = MaterialTheme.typography.titleMedium)
        for ((index, step) in steps.withIndex()) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "${index + 1}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(16.dp),
                )
                Text(step, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}
