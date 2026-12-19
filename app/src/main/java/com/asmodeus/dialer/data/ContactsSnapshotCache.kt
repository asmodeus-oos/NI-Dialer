package com.asmodeus.dialer.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Lightweight local snapshot of the first 40 contacts for instant (<15ms) cold-start
 * first-row rendering before ContactsContract finishes syncing in the background.
 */
object ContactsSnapshotCache {
    private const val FILE_NAME = "ni_contacts_snapshot_v1.json"
    private const val MAX_CACHED = 40

    suspend fun read(context: Context): List<ContactEntry> = withContext(Dispatchers.IO) {
        val f = File(context.filesDir, FILE_NAME)
        if (!f.exists()) return@withContext emptyList()
        val out = ArrayList<ContactEntry>(MAX_CACHED)
        runCatching {
            val arr = JSONArray(f.readText())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val numsArr = o.optJSONArray("nums")
                val nums = buildList {
                    if (numsArr != null) {
                        for (j in 0 until numsArr.length()) {
                            val s = numsArr.optString(j)
                            if (s.isNotEmpty()) add(s)
                        }
                    }
                }
                val name = o.optString("name", "")
                out += ContactEntry(
                    id = o.optLong("id", 0L),
                    lookupKey = o.optString("key", ""),
                    name = name,
                    numbers = nums,
                    starred = o.optBoolean("star", false),
                    photoUri = o.optString("photo", "").ifEmpty { null },
                    t9NameDigits = o.optString("t9", ""),
                    sortKey = o.optString("sort", name.lowercase()),
                )
            }
        }
        out
    }

    suspend fun write(context: Context, contacts: List<ContactEntry>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            contacts.take(MAX_CACHED).forEach { c ->
                val nums = JSONArray()
                c.numbers.forEach { nums.put(it) }
                arr.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("key", c.lookupKey)
                        put("name", c.name)
                        put("nums", nums)
                        put("star", c.starred)
                        put("photo", c.photoUri.orEmpty())
                        put("t9", c.t9NameDigits)
                        put("sort", c.sortKey)
                    }
                )
            }
            File(context.filesDir, FILE_NAME).writeText(arr.toString())
        }
    }
}
