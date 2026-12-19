package com.asmodeus.dialer.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.asmodeus.dialer.data.CallNote
import com.asmodeus.dialer.data.CallNotesStore
import com.asmodeus.dialer.data.NoteChecklistItem
import com.asmodeus.dialer.telephony.NoteReminderScheduler
import com.asmodeus.dialer.ui.components.ContactAvatar
import com.asmodeus.dialer.ui.components.DialerHeader
import com.asmodeus.dialer.ui.components.GlassSurfaceRole
import com.asmodeus.dialer.ui.components.GlassTier
import com.asmodeus.dialer.ui.components.SimPickerDialog
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.TactileListCard
import com.asmodeus.dialer.ui.components.TactileListIconButton
import com.asmodeus.dialer.ui.components.liquidGlass
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

private enum class NotesFilter(val label: String) {
    ALL("ALL"),
    PINNED("PINNED"),
    TASKS("TASKS"),
    REMINDERS("REMINDERS"),
    RECORDED("NI-REC"),
    WITH_CALL("CALLS"),
}

private enum class NotesSort(val label: String) {
    NEWEST("NEWEST"),
    DURATION("DURATION"),
    NAME("A–Z"),
}

private val PRESET_TAGS = listOf("FOLLOW-UP", "IMPORTANT", "WORK", "PERSONAL", "CALLBACK")

private val NOTE_TEMPLATES = listOf(
    "Meeting Summary" to "Summary:\n• \n\nKey Decisions:\n• \n\nNext Steps:\n• ",
    "Follow-up Call" to "Discussed:\n\nPromised:\n\nFollow up on:",
    "Price / Quote" to "Item / Service:\nPrice:\nNotes:",
    "Action Items" to "Notes:\n\nFollow-ups:\n• ",
)

/**
 * From-scratch spacious Click Horological Call Journal:
 * - Floating frosted glass top bar (title + sort + filter strip) matching Recents v14
 * - Generously padded cards, readable body blocks, full-width bottom action row
 * - Nearly full-screen distraction-free CallNoteEditorDialog with big padded inputs
 */
@Composable
fun CallNotesScreen(
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    simCount: Int = 1,
    onCall: (String, Int?) -> Unit = { _, _ -> },
    isCurrentTab: Boolean = true,
    openNewNoteTrigger: Int = 0,
    onConsumedNewNoteTrigger: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val headerHaze = rememberHazeState()
    val notes by CallNotesStore.notes.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(NotesFilter.ALL) }
    var activeSort by remember { mutableStateOf(NotesSort.NEWEST) }
    var editingNote by remember { mutableStateOf<CallNote?>(null) }
    var simPickerTarget by remember { mutableStateOf<CallNote?>(null) }
    var deletedUndoNote by remember { mutableStateOf<CallNote?>(null) }

    LaunchedEffect(Unit) {
        NoteReminderScheduler.ensureChannel(context)
        CallNotesStore.load(context)
    }

    LaunchedEffect(openNewNoteTrigger, isCurrentTab) {
        if (openNewNoteTrigger > 0 && isCurrentTab) {
            editingNote = CallNote(
                contactName = "",
                number = "",
                callDurationSec = 0L,
                noteText = "",
                callDirection = "NOTE",
            )
            onConsumedNewNoteTrigger()
        }
    }

    LaunchedEffect(deletedUndoNote) {
        if (deletedUndoNote != null) {
            delay(5000L)
            deletedUndoNote = null
        }
    }

    val pinnedCount = remember(notes) { notes.count { it.pinned } }
    val openTasksCount = remember(notes) { notes.sumOf { n -> n.checklist.count { !it.done } } }
    val totalCallSec = remember(notes) { notes.sumOf { it.callDurationSec } }
    val totalDurationText = remember(totalCallSec) {
        val m = totalCallSec / 60
        if (m >= 60) "${m / 60}h ${m % 60}m" else if (m > 0) "${m}m" else "${totalCallSec}s"
    }

    val grouped = remember(notes, query, activeFilter, activeSort) {
        val now = System.currentTimeMillis()
        val byFilter = when (activeFilter) {
            NotesFilter.ALL -> notes
            NotesFilter.PINNED -> notes.filter { it.pinned }
            NotesFilter.TASKS -> notes.filter { it.checklist.isNotEmpty() }
            NotesFilter.REMINDERS -> notes.filter { it.reminderAtMillis > 0L }
            NotesFilter.RECORDED -> notes.filter { it.wasRecording }
            NotesFilter.WITH_CALL -> notes.filter { it.number.isNotBlank() || it.callDurationSec > 0L }
        }
        val byQuery = if (query.isBlank()) byFilter else {
            val q = query.trim().lowercase()
            byFilter.filter { n ->
                n.contactName.lowercase().contains(q) ||
                    n.number.lowercase().contains(q) ||
                    n.noteText.lowercase().contains(q) ||
                    n.simSlotLabel.lowercase().contains(q) ||
                    n.formattedDateTime.lowercase().contains(q) ||
                    n.tags.any { it.lowercase().contains(q) } ||
                    n.checklist.any { it.text.lowercase().contains(q) }
            }
        }
        val sorted = when (activeSort) {
            NotesSort.NEWEST -> byQuery.sortedWith(compareByDescending<CallNote> { it.pinned }.thenByDescending { it.takenAtMillis })
            NotesSort.DURATION -> byQuery.sortedWith(compareByDescending<CallNote> { it.pinned }.thenByDescending { it.callDurationSec })
            NotesSort.NAME -> byQuery.sortedWith(compareByDescending<CallNote> { it.pinned }.thenBy { it.contactName.lowercase() })
        }
        val order = listOf("PINNED", "TODAY", "YESTERDAY", "THIS WEEK", "EARLIER")
        sorted.groupBy { CallNotesStore.computeGroupLabel(it, now) }
            .entries
            .sortedBy { order.indexOf(it.key).takeIf { i -> i >= 0 } ?: 99 }
            .map { it.key to it.value }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().hazeSource(headerHaze),
            contentPadding = PaddingValues(top = 166.dp, bottom = 168.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Spacious Hero Summary Card
            item(key = "notes_summary", contentType = "summary") {
                TactileCard(
                    variant = TactileCardVariant.Hero,
                    cornerRadius = 28.dp,
                    contentPadding = 20.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ClickTokens.Space.screenPad),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SummaryStat(value = notes.size.toString(), label = "NOTES")
                        Box(modifier = Modifier.width(1.dp).height(34.dp).background(colors.hairline))
                        SummaryStat(value = pinnedCount.toString(), label = "PINNED")
                        Box(modifier = Modifier.width(1.dp).height(34.dp).background(colors.hairline))
                        SummaryStat(value = openTasksCount.toString(), label = "TASKS")
                        Box(modifier = Modifier.width(1.dp).height(34.dp).background(colors.hairline))
                        SummaryStat(value = totalDurationText, label = "TIME")
                    }
                }
            }

            // Big Padded Search Field (52dp height)
            item(key = "notes_search", contentType = "search") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ClickTokens.Space.screenPad)
                        .height(52.dp)
                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                        .background(if (colors.isDark) colors.surfaceRecessed else Color.White)
                        .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search notes, contacts, tags, tasks...", fontFamily = font, color = colors.textTertiary, fontSize = 15.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 15.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            modifier = Modifier.size(32.dp).clip(CircleShape).tactileClickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            if (grouped.isEmpty()) {
                item(key = "notes_empty") {
                    TactileCard(
                        variant = TactileCardVariant.Recessed,
                        cornerRadius = 28.dp,
                        contentPadding = 32.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.size(64.dp).clip(CircleShape).background(colors.accentSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.EditNote, contentDescription = null, tint = colors.accent, modifier = Modifier.size(32.dp))
                            }
                            Text(
                                text = if (notes.isEmpty()) "Your Call Journal is Empty" else "No matching notes",
                                fontFamily = font,
                                color = colors.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.5.sp,
                            )
                            Text(
                                text = "Tap ADD NOTE during any call to auto-capture contact, duration, SIM & recording state—or tap + below to write a note with checklists & reminders.",
                                fontFamily = font,
                                color = colors.textSecondary,
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                            )
                        }
                    }
                }
            } else {
                grouped.forEach { (groupLabel, groupNotes) ->
                    item(key = "header_$groupLabel", contentType = "group_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = ClickTokens.Space.screenPad + 4.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = groupLabel,
                                fontFamily = GeistMonoFamily,
                                color = if (groupLabel == "PINNED") colors.accent else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                            )
                            Text(
                                text = "${groupNotes.size}",
                                fontFamily = GeistMonoFamily,
                                color = colors.textTertiary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    items(groupNotes, key = { it.id }, contentType = { "call_note" }) { note ->
                        NoteJournalCard(
                            note = note,
                            onEdit = { editingNote = note },
                            onCallBack = {
                                if (note.number.isNotBlank()) {
                                    if (simCount > 1) simPickerTarget = note else onCall(note.number, 0)
                                }
                            },
                            onTogglePin = { scope.launch { CallNotesStore.togglePin(context, note.id) } },
                            onToggleChecklist = { itemId ->
                                scope.launch { CallNotesStore.toggleChecklistItem(context, note.id, itemId) }
                            },
                            onShare = {
                                val body = buildString {
                                    appendLine("Contact: ${note.contactName.ifBlank { note.number.ifBlank { "General Note" } }}")
                                    if (note.number.isNotBlank()) appendLine("Number: ${note.number}")
                                    appendLine("Type: ${note.callDirection}")
                                    if (note.callDurationSec > 0L) appendLine("Duration: ${note.formattedDuration}")
                                    if (note.simSlotLabel.isNotBlank()) appendLine("SIM: ${note.simSlotLabel}")
                                    if (note.audioRouteLabel.isNotBlank()) appendLine("Audio: ${note.audioRouteLabel}")
                                    if (note.tags.isNotEmpty()) appendLine("Tags: ${note.tags.joinToString(", ")}")
                                    if (note.formattedReminder.isNotBlank()) appendLine("Reminder: ${note.formattedReminder}")
                                    appendLine("Recorded (NI-Rec): ${if (note.wasRecording) "YES" else "NO"}")
                                    appendLine("Saved: ${note.formattedDateTime}")
                                    appendLine()
                                    if (note.noteText.isNotBlank()) appendLine(note.noteText)
                                    if (note.checklist.isNotEmpty()) {
                                        appendLine()
                                        note.checklist.forEach { appendLine("${if (it.done) "[x]" else "[ ]"} ${it.text}") }
                                    }
                                }
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, body)
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                runCatching { context.startActivity(Intent.createChooser(share, "Share Call Note").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            },
                            onDelete = {
                                deletedUndoNote = note
                                NoteReminderScheduler.cancel(context, note.id)
                                scope.launch { CallNotesStore.delete(context, note.id) }
                            },
                            modifier = Modifier.padding(horizontal = ClickTokens.Space.screenPad),
                        )
                    }
                }
            }
        }

        // Floating Twitter-style frosted glass top bar with filter chips inside
        DialerHeader(
            title = "Notes",
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            blurSourceState = headerHaze,
            modifier = Modifier.align(Alignment.TopCenter),
            extraAction = {
                Row(
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                        .background(if (colors.isDark) colors.surfaceButton else Color.White)
                        .border(1.dp, if (colors.isDark) Color(0x28FFFFFF) else Color(0x16000000), RoundedCornerShape(ClickTokens.Radius.pill))
                        .tactileClickable(feedback = ClickTokens.Feedback.SNAP) {
                            val entries = NotesSort.entries
                            activeSort = entries[(entries.indexOf(activeSort) + 1) % entries.size]
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort", tint = colors.accent, modifier = Modifier.size(16.dp))
                    Text(activeSort.label, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            },
            bottomContent = {
                LazyRow(
                    contentPadding = PaddingValues(start = ClickTokens.Space.screenPad, end = ClickTokens.Space.screenPad, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(NotesFilter.entries) { f ->
                        val active = f == activeFilter
                        Box(
                            modifier = Modifier
                                .height(36.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(
                                    when {
                                        active -> colors.accent
                                        colors.isDark -> colors.surfaceButton
                                        else -> Color.White
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (active) colors.accent else colors.surfaceButtonBorder,
                                    RoundedCornerShape(ClickTokens.Radius.pill),
                                )
                                .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { activeFilter = f }
                                .padding(horizontal = 15.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = f.label,
                                fontFamily = GeistMonoFamily,
                                color = if (active) colors.onAccent else colors.textPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                            )
                        }
                    }
                }
            },
        )

        // Floating 5-second Undo Delete Pill
        val undoNote = deletedUndoNote
        if (undoNote != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 108.dp, start = 20.dp, end = 20.dp)
                    .height(44.dp)
                    .liquidGlass(
                        shape = RoundedCornerShape(ClickTokens.Radius.pill),
                        tier = GlassTier.BLUR,
                        role = GlassSurfaceRole.ELEVATED,
                        hazeState = headerHaze,
                    )
                    .tactileClickable {
                        val restoreMe = undoNote
                        deletedUndoNote = null
                        scope.launch {
                            CallNotesStore.restore(context, restoreMe)
                            if (restoreMe.reminderAtMillis > System.currentTimeMillis()) {
                                NoteReminderScheduler.schedule(context, restoreMe)
                            }
                        }
                    }
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Undo, contentDescription = "Undo delete", tint = colors.accent, modifier = Modifier.size(18.dp))
                Text("Note deleted · TAP TO UNDO", fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }

    val draft = editingNote
    if (draft != null) {
        CallNoteEditorDialog(
            initial = draft,
            onDismiss = { editingNote = null },
            onSave = { saved ->
                scope.launch {
                    CallNotesStore.upsert(context, saved)
                    if (saved.reminderAtMillis > System.currentTimeMillis()) {
                        NoteReminderScheduler.schedule(context, saved)
                    } else {
                        NoteReminderScheduler.cancel(context, saved.id)
                    }
                }
                editingNote = null
            },
        )
    }

    val target = simPickerTarget
    if (target != null) {
        SimPickerDialog(
            title = target.contactName.ifBlank { target.number },
            number = target.number,
            onSelectSim = { sim ->
                simPickerTarget = null
                onCall(target.number, sim)
            },
            onDismiss = { simPickerTarget = null },
        )
    }
}

@Composable
private fun SummaryStat(value: String, label: String) {
    val colors = LocalXColors.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(label, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NoteJournalCard(
    note: CallNote,
    onEdit: () -> Unit,
    onCallBack: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleChecklist: (String) -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val doneCount = remember(note.checklist) { note.checklist.count { it.done } }

    TactileListCard(
        cornerRadius = 26.dp,
        contentPadding = 18.dp,
        onClick = onEdit,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth()) {
            // Card Header: Big Avatar + Contact / Number + One-Tap Call Back
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ContactAvatar(
                    name = note.contactName.ifBlank { note.number.ifBlank { "N" } },
                    photoUri = note.photoUri,
                    size = 48.dp,
                    fontSize = 17.sp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = note.contactName.ifBlank { note.number.ifBlank { "General Note" } },
                        fontFamily = font,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (note.number.isNotBlank() && note.number != note.contactName) {
                        Text(note.number, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1)
                    } else if (note.formattedDateTime.isNotBlank()) {
                        Text(note.formattedDateTime, fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1)
                    }
                }
                if (note.number.isNotBlank()) {
                    TactileListIconButton(onClick = onCallBack, size = 40.dp, variant = TactileFabVariant.Accent, contentDescription = "Call Back") {
                        Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            // Metadata + Tags + Reminder Pill Strip
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                if (note.formattedDateTime.isNotBlank()) {
                    NoteMetaPill(icon = Icons.Filled.Schedule, text = note.formattedDateTime, accent = true)
                }
                if (note.callDirection.isNotBlank() && note.callDirection != "NOTE") {
                    NoteMetaPill(icon = Icons.Filled.Call, text = note.callDirection)
                }
                if (note.callDurationSec > 0L) {
                    NoteMetaPill(icon = Icons.Filled.Timer, text = note.formattedDuration)
                }
                if (note.simSlotLabel.isNotBlank()) {
                    NoteMetaPill(icon = Icons.Filled.SimCard, text = note.simSlotLabel)
                }
                if (note.audioRouteLabel.isNotBlank()) {
                    NoteMetaPill(icon = Icons.Filled.VolumeUp, text = note.audioRouteLabel)
                }
                if (note.wasRecording) {
                    NoteMetaPill(icon = Icons.Filled.FiberManualRecord, text = "NI-REC", danger = true)
                }
                if (note.formattedReminder.isNotBlank()) {
                    NoteMetaPill(icon = Icons.Filled.Alarm, text = note.formattedReminder, accent = true)
                }
                if (note.checklist.isNotEmpty()) {
                    NoteMetaPill(icon = Icons.Filled.CheckBox, text = "$doneCount/${note.checklist.size}", accent = doneCount == note.checklist.size)
                }
                note.tags.forEach { tag ->
                    NoteMetaPill(icon = Icons.Filled.Label, text = tag)
                }
            }

            // Generously Padded Note Body
            if (note.noteText.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surfaceRecessed)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = note.noteText,
                        fontFamily = font,
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Spacious Interactive Checklist
            if (note.checklist.isNotEmpty()) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.surfaceRecessed)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    note.checklist.take(5).forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onToggleChecklist(item.id) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (item.done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.done) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = item.text,
                                fontFamily = font,
                                color = if (item.done) colors.textTertiary else colors.textPrimary,
                                fontSize = 14.sp,
                                textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (note.checklist.size > 5) {
                        Text(
                            text = "+${note.checklist.size - 5} more tasks",
                            fontFamily = GeistMonoFamily,
                            color = colors.accent,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
                        )
                    }
                }
            }

            // Full-Width Spacious Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NoteActionChip(
                    icon = if (note.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    label = if (note.pinned) "PINNED" else "PIN",
                    tint = if (note.pinned) colors.accent else colors.textPrimary,
                    onClick = onTogglePin,
                    modifier = Modifier.weight(1f),
                )
                NoteActionChip(
                    icon = Icons.Filled.Share,
                    label = "SHARE",
                    tint = colors.textPrimary,
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                )
                NoteActionChip(
                    icon = Icons.Filled.DeleteOutline,
                    label = "DELETE",
                    tint = colors.dangerRed,
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NoteActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    Row(
        modifier = modifier
            .height(40.dp)
            .liquidGlass(
                shape = RoundedCornerShape(ClickTokens.Radius.pill),
                tier = GlassTier.SPECULAR,
                role = GlassSurfaceRole.BUTTON,
            )
            .tactileClickable(feedback = ClickTokens.Feedback.SNAP, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = GeistMonoFamily, color = tint, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
    }
}

@Composable
private fun NoteMetaPill(
    icon: ImageVector,
    text: String,
    accent: Boolean = false,
    danger: Boolean = false,
) {
    val colors = LocalXColors.current
    val bg = when {
        danger -> colors.dangerRedSoft
        accent -> colors.accentSoft
        else -> colors.surfaceButton
    }
    val fg = when {
        danger -> colors.dangerRed
        accent -> colors.accent
        else -> colors.textPrimary
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(ClickTokens.Radius.pill))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.5.dp))
        Text(text, fontFamily = GeistMonoFamily, color = fg, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CallNoteEditorDialog(
    initial: CallNote,
    onDismiss: () -> Unit,
    onSave: (CallNote) -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    var title by remember(initial) { mutableStateOf(initial.contactName) }
    var text by remember(initial) { mutableStateOf(initial.noteText) }
    var tags by remember(initial) { mutableStateOf(initial.tags) }
    var checklist by remember(initial) { mutableStateOf(initial.checklist) }
    var newTaskText by remember { mutableStateOf("") }
    var customTagText by remember { mutableStateOf("") }
    var reminderAt by remember(initial) { mutableLongStateOf(initial.reminderAtMillis) }
    val canSave = text.isNotBlank() || checklist.isNotEmpty()
    val hasCallMeta = initial.number.isNotBlank() || initial.callDurationSec > 0L || initial.wasRecording || initial.simSlotLabel.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        TactileCard(
            variant = TactileCardVariant.Hero,
            cornerRadius = 32.dp,
            contentPadding = 22.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .heightIn(max = 760.dp)
                .imePadding(),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Spacious Editor Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                hasCallMeta -> "Call Note"
                                initial.noteText.isBlank() && initial.checklist.isEmpty() -> "New Note"
                                else -> "Edit Note"
                            },
                            fontFamily = font,
                            color = colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 22.sp,
                        )
                        Text(
                            text = if (hasCallMeta) "Auto-attached call details" else "Journal entry & tasks",
                            fontFamily = font,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        TactileFab(onClick = onDismiss, size = 42.dp, variant = TactileFabVariant.Surface, contentDescription = "Close") {
                            Icon(Icons.Filled.Close, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        }
                        Row(
                            modifier = Modifier
                                .height(42.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(if (canSave) colors.accent else colors.surfaceRecessed)
                                .tactileClickable(enabled = canSave) {
                                    onSave(
                                        initial.copy(
                                            contactName = title.ifBlank { initial.number.ifBlank { "General Note" } },
                                            noteText = text.trim(),
                                            tags = tags,
                                            checklist = checklist,
                                            reminderAtMillis = reminderAt,
                                        )
                                    )
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = if (canSave) colors.onAccent else colors.textTertiary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "SAVE",
                                fontFamily = GeistMonoFamily,
                                color = if (canSave) colors.onAccent else colors.textTertiary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Auto-attached Call Metadata Preview
                if (hasCallMeta) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(
                                shape = RoundedCornerShape(20.dp),
                                tier = GlassTier.SPECULAR,
                                role = GlassSurfaceRole.RECESSED,
                            )
                            .padding(14.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            if (initial.number.isNotBlank()) {
                                NoteMetaPill(icon = Icons.Filled.Call, text = "${initial.callDirection} · ${initial.number}", accent = true)
                            }
                            if (initial.callDurationSec > 0L) {
                                val m = initial.callDurationSec / 60
                                val s = initial.callDurationSec % 60
                                NoteMetaPill(icon = Icons.Filled.Timer, text = if (m > 0) "%d:%02d".format(m, s) else "${s}s")
                            }
                            if (initial.simSlotLabel.isNotBlank()) {
                                NoteMetaPill(icon = Icons.Filled.SimCard, text = initial.simSlotLabel)
                            }
                            if (initial.audioRouteLabel.isNotBlank()) {
                                NoteMetaPill(icon = Icons.Filled.VolumeUp, text = initial.audioRouteLabel)
                            }
                            if (initial.wasRecording) {
                                NoteMetaPill(icon = Icons.Filled.FiberManualRecord, text = "NI-REC ON", danger = true)
                            }
                        }
                    }
                }

                // Quick Templates Strip
                if (initial.noteText.isBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionLabel("QUICK TEMPLATES")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(NOTE_TEMPLATES) { (label, body) ->
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                        .background(colors.surfaceButton)
                                        .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                        .tactileClickable(feedback = ClickTokens.Feedback.SNAP) { text = body }
                                        .padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(label, fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // BIG Padded Subject / Contact Input
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("SUBJECT / CONTACT")
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(colors.surfaceRecessed)
                            .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 16.dp, vertical = 15.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (title.isEmpty()) {
                            Text("Enter contact name or subject...", fontFamily = font, color = colors.textTertiary, fontSize = 15.5.sp)
                        }
                        BasicTextField(
                            value = title,
                            onValueChange = { title = it },
                            singleLine = true,
                            textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                // BIG Padded Note Body Canvas
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("NOTE")
                        Text("${text.length} chars", fontFamily = GeistMonoFamily, color = colors.textTertiary, fontSize = 10.sp)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 190.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(colors.surfaceRecessed)
                            .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(22.dp))
                            .padding(16.dp),
                    ) {
                        if (text.isEmpty()) {
                            Text("Write call summary, decisions, prices, or follow-ups here...", fontFamily = font, color = colors.textTertiary, fontSize = 15.5.sp, lineHeight = 23.sp)
                        }
                        BasicTextField(
                            value = text,
                            onValueChange = { text = it },
                            textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 15.5.sp, lineHeight = 23.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 156.dp),
                        )
                    }
                }

                // Spacious Tags Section
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("TAGS")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        (PRESET_TAGS + tags.filterNot { it in PRESET_TAGS }).forEach { tag ->
                            val active = tag in tags
                            Box(
                                modifier = Modifier
                                    .height(38.dp)
                                    .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                    .background(if (active) colors.accent else colors.surfaceButton)
                                    .border(1.dp, if (active) colors.accent else colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                    .tactileClickable(feedback = ClickTokens.Feedback.SNAP) {
                                        tags = if (active) tags - tag else tags + tag
                                    }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(tag, fontFamily = GeistMonoFamily, color = if (active) colors.onAccent else colors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.surfaceRecessed)
                                .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (customTagText.isEmpty()) Text("Add custom tag...", fontFamily = font, color = colors.textTertiary, fontSize = 14.sp)
                            BasicTextField(
                                value = customTagText,
                                onValueChange = { customTagText = it.uppercase() },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = GeistMonoFamily, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        TactileFab(
                            onClick = {
                                val clean = customTagText.trim()
                                if (clean.isNotEmpty() && clean !in tags) {
                                    tags = tags + clean
                                    customTagText = ""
                                }
                            },
                            size = 44.dp,
                            variant = TactileFabVariant.Surface,
                            contentDescription = "Add Tag",
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }

                // Spacious Follow-up Reminder Presets
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("FOLLOW-UP REMINDER")
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val in1h = System.currentTimeMillis() + 3_600_000L
                        val tomorrow9am = Calendar.getInstance().apply {
                            add(Calendar.DAY_OF_YEAR, 1)
                            set(Calendar.HOUR_OF_DAY, 9)
                            set(Calendar.MINUTE, 0)
                            set(Calendar.SECOND, 0)
                        }.timeInMillis
                        ReminderChip("+1 HOUR", reminderAt > 0L && reminderAt - System.currentTimeMillis() in 1..4_000_000L) {
                            reminderAt = in1h
                        }
                        ReminderChip("TOMORROW 9AM", reminderAt > 0L && reminderAt >= tomorrow9am - 60_000L) {
                            reminderAt = tomorrow9am
                        }
                        if (reminderAt > 0L) {
                            ReminderChip("CLEAR (${CallNotesStore.formatShortReminder(reminderAt)})", false) {
                                reminderAt = 0L
                            }
                        }
                    }
                }

                // Spacious Checklist Builder
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionLabel("CHECKLIST")
                    checklist.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.surfaceRecessed)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = if (item.done) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                                contentDescription = null,
                                tint = if (item.done) colors.accent else colors.textSecondary,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clickable {
                                        checklist = checklist.map { if (it.id == item.id) it.copy(done = !it.done) else it }
                                    },
                            )
                            Text(item.text, fontFamily = font, color = colors.textPrimary, fontSize = 14.5.sp, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove task",
                                tint = colors.textTertiary,
                                modifier = Modifier.size(18.dp).clickable { checklist = checklist.filterNot { it.id == item.id } },
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.surfaceRecessed)
                                .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (newTaskText.isEmpty()) Text("Add follow-up task...", fontFamily = font, color = colors.textTertiary, fontSize = 14.sp)
                            BasicTextField(
                                value = newTaskText,
                                onValueChange = { newTaskText = it },
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 14.5.sp),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        TactileFab(
                            onClick = {
                                val clean = newTaskText.trim()
                                if (clean.isNotEmpty()) {
                                    checklist = checklist + NoteChecklistItem(text = clean)
                                    newTaskText = ""
                                }
                            },
                            size = 44.dp,
                            variant = TactileFabVariant.Accent,
                            contentDescription = "Add Task",
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    val colors = LocalXColors.current
    Text(
        text = text,
        fontFamily = GeistMonoFamily,
        color = colors.textSecondary,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
    )
}

@Composable
private fun ReminderChip(label: String, active: Boolean, onClick: () -> Unit) {
    val colors = LocalXColors.current
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(ClickTokens.Radius.pill))
            .background(if (active) colors.accent else colors.surfaceButton)
            .border(1.dp, if (active) colors.accent else colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.pill))
            .tactileClickable(feedback = ClickTokens.Feedback.SNAP, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Filled.Alarm, contentDescription = null, tint = if (active) colors.onAccent else colors.accent, modifier = Modifier.size(14.dp))
        Text(label, fontFamily = GeistMonoFamily, color = if (active) colors.onAccent else colors.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}
