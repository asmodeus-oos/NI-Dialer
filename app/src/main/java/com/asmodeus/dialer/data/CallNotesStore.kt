package com.asmodeus.dialer.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

@Immutable
data class NoteChecklistItem(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val done: Boolean = false,
)

@Immutable
data class CallNote(
    val id: String = UUID.randomUUID().toString(),
    val contactName: String,
    val number: String,
    val callDurationSec: Long,
    val callStartedAtMillis: Long = 0L,
    val takenAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = takenAtMillis,
    val noteText: String,
    val callDirection: String = "CALL",
    val simSlotLabel: String = "",
    val wasRecording: Boolean = false,
    val audioRouteLabel: String = "",
    val pinned: Boolean = false,
    val photoUri: String? = null,
    val tags: List<String> = emptyList(),
    val checklist: List<NoteChecklistItem> = emptyList(),
    val reminderAtMillis: Long = 0L,
    val formattedDateTime: String = "",
    val formattedCallStart: String = "",
    val formattedDuration: String = "",
    val formattedReminder: String = "",
)

object CallNotesStore {
    private const val FILE_NAME = "ni_call_notes.json"
    private val _notes = MutableStateFlow<List<CallNote>>(emptyList())
    val notes: StateFlow<List<CallNote>> = _notes.asStateFlow()

    private fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    internal fun formatDuration(sec: Long): String {
        if (sec <= 0L) return "0s"
        val m = sec / 60
        val s = sec % 60
        return if (m > 0) "%d:%02d".format(m, s) else "${s}s"
    }

    internal fun formatDateTime(ms: Long): String {
        if (ms <= 0L) return ""
        return SimpleDateFormat("yyyy-MM-dd · HH:mm", Locale.getDefault()).format(Date(ms))
    }

    internal fun formatShortReminder(ms: Long): String {
        if (ms <= 0L) return ""
        return SimpleDateFormat("MMM d · HH:mm", Locale.getDefault()).format(Date(ms))
    }

    internal fun computeGroupLabel(note: CallNote, nowMillis: Long = System.currentTimeMillis()): String {
        if (note.pinned) return "PINNED"
        val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val noteCal = Calendar.getInstance().apply { timeInMillis = note.takenAtMillis }
        val sameYear = nowCal.get(Calendar.YEAR) == noteCal.get(Calendar.YEAR)
        val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - noteCal.get(Calendar.DAY_OF_YEAR)
        return when {
            sameYear && dayDiff == 0 -> "TODAY"
            sameYear && dayDiff == 1 -> "YESTERDAY"
            sameYear && dayDiff in 2..6 -> "THIS WEEK"
            else -> "EARLIER"
        }
    }

    private fun sortNotes(list: List<CallNote>): List<CallNote> =
        list.sortedWith(compareByDescending<CallNote> { it.pinned }.thenByDescending { it.takenAtMillis })

    internal fun serialize(list: List<CallNote>): String {
        val arr = JSONArray()
        list.forEach { n ->
            val tagsArr = JSONArray().apply { n.tags.forEach { put(it) } }
            val checkArr = JSONArray().apply {
                n.checklist.forEach { item ->
                    put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("done", item.done)
                        }
                    )
                }
            }
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("contactName", n.contactName)
                    put("number", n.number)
                    put("callDurationSec", n.callDurationSec)
                    put("callStartedAtMillis", n.callStartedAtMillis)
                    put("takenAtMillis", n.takenAtMillis)
                    put("updatedAtMillis", n.updatedAtMillis)
                    put("noteText", n.noteText)
                    put("callDirection", n.callDirection)
                    put("simSlotLabel", n.simSlotLabel)
                    put("wasRecording", n.wasRecording)
                    put("audioRouteLabel", n.audioRouteLabel)
                    put("pinned", n.pinned)
                    put("photoUri", n.photoUri.orEmpty())
                    put("tags", tagsArr)
                    put("checklist", checkArr)
                    put("reminderAtMillis", n.reminderAtMillis)
                }
            )
        }
        return arr.toString()
    }

    internal fun deserialize(json: String): List<CallNote> {
        val list = mutableListOf<CallNote>()
        runCatching {
            val arr = JSONArray(json)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val dur = obj.optLong("callDurationSec", 0L)
                val ts = obj.optLong("takenAtMillis", 0L)
                val updatedTs = obj.optLong("updatedAtMillis", ts)
                val callStart = obj.optLong("callStartedAtMillis", 0L)
                val remTs = obj.optLong("reminderAtMillis", 0L)
                val tags = buildList {
                    val tagsArr = obj.optJSONArray("tags")
                    if (tagsArr != null) {
                        for (t in 0 until tagsArr.length()) {
                            val tag = tagsArr.optString(t).trim()
                            if (tag.isNotEmpty()) add(tag)
                        }
                    }
                }
                val checklist = buildList {
                    val checkArr = obj.optJSONArray("checklist")
                    if (checkArr != null) {
                        for (c in 0 until checkArr.length()) {
                            val co = checkArr.optJSONObject(c) ?: continue
                            val txt = co.optString("text").trim()
                            if (txt.isNotEmpty()) {
                                add(
                                    NoteChecklistItem(
                                        id = co.optString("id", UUID.randomUUID().toString()),
                                        text = txt,
                                        done = co.optBoolean("done", false),
                                    )
                                )
                            }
                        }
                    }
                }
                list += CallNote(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    contactName = obj.optString("contactName", "Unknown"),
                    number = obj.optString("number", ""),
                    callDurationSec = dur,
                    callStartedAtMillis = callStart,
                    takenAtMillis = ts,
                    updatedAtMillis = updatedTs,
                    noteText = obj.optString("noteText", ""),
                    callDirection = obj.optString("callDirection", "CALL"),
                    simSlotLabel = obj.optString("simSlotLabel", ""),
                    wasRecording = obj.optBoolean("wasRecording", false),
                    audioRouteLabel = obj.optString("audioRouteLabel", ""),
                    pinned = obj.optBoolean("pinned", false),
                    photoUri = obj.optString("photoUri", "").ifEmpty { null },
                    tags = tags,
                    checklist = checklist,
                    reminderAtMillis = remTs,
                    formattedDateTime = formatDateTime(ts),
                    formattedCallStart = formatDateTime(callStart),
                    formattedDuration = formatDuration(dur),
                    formattedReminder = formatShortReminder(remTs),
                )
            }
        }
        return sortNotes(list)
    }

    suspend fun load(context: Context): List<CallNote> = withContext(Dispatchers.IO) {
        val f = file(context)
        if (!f.exists()) {
            _notes.value = emptyList()
            return@withContext emptyList()
        }
        val sorted = deserialize(f.readText())
        _notes.value = sorted
        sorted
    }

    private fun persist(context: Context, list: List<CallNote>) {
        runCatching { file(context).writeText(serialize(list)) }
    }

    suspend fun upsert(context: Context, note: CallNote) = withContext(Dispatchers.IO) {
        val current = if (_notes.value.isEmpty() && file(context).exists()) load(context) else _notes.value
        val enriched = note.copy(
            updatedAtMillis = System.currentTimeMillis(),
            formattedDateTime = formatDateTime(note.takenAtMillis),
            formattedCallStart = formatDateTime(note.callStartedAtMillis),
            formattedDuration = formatDuration(note.callDurationSec),
            formattedReminder = formatShortReminder(note.reminderAtMillis),
        )
        val updated = sortNotes(listOf(enriched) + current.filterNot { it.id == enriched.id })
        persist(context, updated)
        _notes.value = updated
    }

    suspend fun togglePin(context: Context, id: String) = withContext(Dispatchers.IO) {
        val current = if (_notes.value.isEmpty() && file(context).exists()) load(context) else _notes.value
        val updated = sortNotes(current.map { if (it.id == id) it.copy(pinned = !it.pinned) else it })
        persist(context, updated)
        _notes.value = updated
    }

    suspend fun toggleChecklistItem(context: Context, noteId: String, itemId: String) = withContext(Dispatchers.IO) {
        val current = if (_notes.value.isEmpty() && file(context).exists()) load(context) else _notes.value
        val updated = current.map { n ->
            if (n.id != noteId) n else n.copy(
                updatedAtMillis = System.currentTimeMillis(),
                checklist = n.checklist.map { if (it.id == itemId) it.copy(done = !it.done) else it },
            )
        }
        persist(context, updated)
        _notes.value = updated
    }

    suspend fun restore(context: Context, note: CallNote) = upsert(context, note)

    suspend fun delete(context: Context, id: String) = withContext(Dispatchers.IO) {
        val current = if (_notes.value.isEmpty() && file(context).exists()) load(context) else _notes.value
        val updated = current.filterNot { it.id == id }
        persist(context, updated)
        _notes.value = updated
    }
}
