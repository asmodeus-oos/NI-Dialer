package com.asmodeus.dialer.data

import android.accounts.Account
import android.accounts.AccountManager
import android.annotation.SuppressLint
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CallLog
import android.provider.ContactsContract
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class CallLogEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: Int,
    val dateMillis: Long,
    val durationSec: Long,
    val simSlotLabel: String?,
    val formattedTime: String = "",
    val formattedDateTime: String = "",
    val formattedDuration: String = "",
    val groupCount: Int = 1,
)

@Immutable
data class ContactEntry(
    val id: Long,
    val lookupKey: String,
    val name: String,
    val numbers: List<String>,
    val starred: Boolean,
    val photoUri: String?,
    val accountName: String? = null,
    val accountType: String? = null,
    val t9NameDigits: String = "",
    val sortKey: String = "",
    val normalizedNumbers: List<String> = emptyList(),
)

@Immutable
data class ContactChannels(
    val waChatDataId: Long? = null,
    val waVoiceDataId: Long? = null,
    val waVideoDataId: Long? = null,
    val waBizChatDataId: Long? = null,
    val waBizVoiceDataId: Long? = null,
    val waBizVideoDataId: Long? = null,
) {
    val hasWhatsApp: Boolean get() = waChatDataId != null || waVoiceDataId != null || waVideoDataId != null
    val hasWhatsAppBusiness: Boolean get() = waBizChatDataId != null || waBizVoiceDataId != null || waBizVideoDataId != null
}

@Immutable
data class ContactAccount(
    val name: String?,
    val type: String?,
    val label: String,
    val isGoogle: Boolean,
) {
    val key: String get() = "${type.orEmpty()}::${name.orEmpty()}"
}

@Immutable
data class LabeledPhone(
    val number: String,
    val type: Int = ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE,
)

@Immutable
data class ContactEditableDetails(
    val contactId: Long = -1L,
    val rawContactId: Long = -1L,
    val accountName: String? = null,
    val accountType: String? = null,
    val selectedAccounts: List<ContactAccount> = emptyList(),
    val existingRawContacts: Map<String, Long> = emptyMap(),
    val firstName: String = "",
    val lastName: String = "",
    val phones: List<LabeledPhone> = listOf(LabeledPhone("")),
    val email: String = "",
    val company: String = "",
    val jobTitle: String = "",
    val notes: String = "",
    val photoUri: String? = null,
    val newPhotoUri: Uri? = null,
)

class DialerRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)

    @SuppressLint("MissingPermission")
    suspend fun loadCallLogs(limit: Int = 250): List<CallLogEntry> = withContext(Dispatchers.IO) {
        val result = mutableListOf<CallLogEntry>()
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateTimeFmt = SimpleDateFormat("MMM d · HH:mm", Locale.getDefault())
        val projection = arrayOf(
            CallLog.Calls._ID,
            CallLog.Calls.NUMBER,
            CallLog.Calls.CACHED_NAME,
            CallLog.Calls.TYPE,
            CallLog.Calls.DATE,
            CallLog.Calls.DURATION,
            CallLog.Calls.PHONE_ACCOUNT_ID,
        )
        runCatching {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                projection,
                null,
                null,
                "${CallLog.Calls.DATE} DESC"
            )?.use { c ->
                val idIdx = c.getColumnIndex(CallLog.Calls._ID)
                val numIdx = c.getColumnIndex(CallLog.Calls.NUMBER)
                val nameIdx = c.getColumnIndex(CallLog.Calls.CACHED_NAME)
                val typeIdx = c.getColumnIndex(CallLog.Calls.TYPE)
                val dateIdx = c.getColumnIndex(CallLog.Calls.DATE)
                val durIdx = c.getColumnIndex(CallLog.Calls.DURATION)
                val acctIdx = c.getColumnIndex(CallLog.Calls.PHONE_ACCOUNT_ID)
                while (c.moveToNext() && result.size < limit) {
                    val acct = if (acctIdx >= 0) c.getString(acctIdx) else null
                    val simLabel = when {
                        acct.isNullOrBlank() -> null
                        acct.endsWith("1") -> "SIM 1"
                        acct.endsWith("2") -> "SIM 2"
                        else -> "SIM"
                    }
                    val dateMs = if (dateIdx >= 0) c.getLong(dateIdx) else 0L
                    val durSec = if (durIdx >= 0) c.getLong(durIdx) else 0L
                    val fmtDur = if (durSec > 0) {
                        val m = durSec / 60
                        val s = durSec % 60
                        if (m > 0) "%d:%02d".format(m, s) else "${s}s"
                    } else ""
                    result += CallLogEntry(
                        id = if (idIdx >= 0) c.getLong(idIdx) else 0L,
                        number = if (numIdx >= 0) c.getString(numIdx).orEmpty() else "",
                        name = if (nameIdx >= 0) c.getString(nameIdx) else null,
                        type = if (typeIdx >= 0) c.getInt(typeIdx) else CallLog.Calls.INCOMING_TYPE,
                        dateMillis = dateMs,
                        durationSec = durSec,
                        simSlotLabel = simLabel,
                        formattedTime = if (dateMs > 0L) timeFmt.format(Date(dateMs)) else "",
                        formattedDateTime = if (dateMs > 0L) dateTimeFmt.format(Date(dateMs)) else "",
                        formattedDuration = fmtDur,
                    )
                }
            }
        }
        result
    }

    suspend fun loadContacts(
        firstBatchSize: Int = 30,
        onFirstBatch: (suspend (List<ContactEntry>) -> Unit)? = null,
    ): List<ContactEntry> = withContext(Dispatchers.IO) {
        val byId = LinkedHashMap<Long, ContactEntry>()
        var emittedFirstBatch = false
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val keyIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val starIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)
                val photoIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                while (c.moveToNext()) {
                    val cid = if (idIdx >= 0) c.getLong(idIdx) else continue
                    val num = (if (numIdx >= 0) c.getString(numIdx) else null)?.trim().orEmpty()
                    if (num.isEmpty()) continue
                    val normNum = normalizeNumber(num)
                    val existing = byId[cid]
                    if (existing == null) {
                        val displayName = (if (nameIdx >= 0) c.getString(nameIdx) else null)?.takeIf { it.isNotBlank() } ?: num
                        byId[cid] = ContactEntry(
                            id = cid,
                            lookupKey = if (keyIdx >= 0) c.getString(keyIdx).orEmpty() else "",
                            name = displayName,
                            numbers = listOf(num),
                            starred = if (starIdx >= 0) c.getInt(starIdx) == 1 else false,
                            photoUri = if (photoIdx >= 0) c.getString(photoIdx) else null,
                            t9NameDigits = buildT9Key(displayName),
                            sortKey = buildSortKey(displayName),
                            normalizedNumbers = listOf(normNum),
                        )
                        if (!emittedFirstBatch && onFirstBatch != null && byId.size >= firstBatchSize) {
                            emittedFirstBatch = true
                            onFirstBatch(byId.values.toList())
                        }
                    } else if (num !in existing.numbers) {
                        byId[cid] = existing.copy(
                            numbers = existing.numbers + num,
                            normalizedNumbers = existing.normalizedNumbers + normNum,
                        )
                    }
                }
            }
        }
        val all = byId.values.toList()
        if (all.isNotEmpty()) {
            ContactsSnapshotCache.write(context, all)
        }
        all
    }

    /**
     * Lifecycle-safe ContentObserver via callbackFlow — automatically unregisters on close!
     */
    fun observeContactsAndLogs(): Flow<Unit> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                trySend(Unit)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true, observer)
            context.contentResolver.registerContentObserver(CallLog.Calls.CONTENT_URI, true, observer)
        }
        awaitClose {
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    /**
     * Lists Google accounts (for Google Contacts sync) + Local Device storage.
     */
    @SuppressLint("MissingPermission")
    fun getAvailableAccounts(): List<ContactAccount> {
        val list = mutableListOf<ContactAccount>()
        runCatching {
            val am = AccountManager.get(context)
            am.getAccountsByType("com.google").forEach { acct ->
                list += ContactAccount(
                    name = acct.name,
                    type = acct.type,
                    label = acct.name,
                    isGoogle = true,
                )
            }
        }
        // Fallback: also inspect existing RawContacts Google accounts if GET_ACCOUNTS was restricted
        if (list.isEmpty()) {
            runCatching {
                context.contentResolver.query(
                    ContactsContract.RawContacts.CONTENT_URI,
                    arrayOf(ContactsContract.RawContacts.ACCOUNT_NAME, ContactsContract.RawContacts.ACCOUNT_TYPE),
                    "${ContactsContract.RawContacts.ACCOUNT_TYPE} = ?",
                    arrayOf("com.google"),
                    null,
                )?.use { c ->
                    val seen = mutableSetOf<String>()
                    while (c.moveToNext()) {
                        val name = c.getString(0) ?: continue
                        val type = c.getString(1) ?: continue
                        if (seen.add(name)) {
                            list += ContactAccount(name = name, type = type, label = name, isGoogle = true)
                        }
                    }
                }
            }
        }
        list += ContactAccount(name = null, type = null, label = "Device (Local)", isGoogle = false)
        return list
    }

    /**
     * Requests an immediate expedited Google Contacts sync for all (or specific) Google accounts.
     */
    @SuppressLint("MissingPermission")
    fun requestGoogleContactsSync(accountName: String? = null): Int {
        var synced = 0
        val extras = Bundle().apply {
            putBoolean(ContentResolver.SYNC_EXTRAS_MANUAL, true)
            putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true)
        }
        val accounts = getAvailableAccounts().filter { it.isGoogle && it.name != null && it.type != null }
        val targets = if (accountName != null) accounts.filter { it.name == accountName } else accounts
        targets.forEach { acc ->
            runCatching {
                val androidAcct = Account(acc.name!!, acc.type!!)
                ContentResolver.setSyncAutomatically(androidAcct, ContactsContract.AUTHORITY, true)
                ContentResolver.requestSync(androidAcct, ContactsContract.AUTHORITY, extras)
                synced++
            }
        }
        return synced
    }

    /**
     * Loads full editable details for an existing contact from ContactsContract.RawContacts & Data.
     */
    suspend fun loadContactForEditing(contactId: Long): ContactEditableDetails = withContext(Dispatchers.IO) {
        var rawId = -1L
        var acctName: String? = null
        var acctType: String? = null
        val existingRaws = LinkedHashMap<String, Long>()
        val existingAccounts = mutableListOf<ContactAccount>()
        var firstName = ""
        var lastName = ""
        val phones = mutableListOf<LabeledPhone>()
        var email = ""
        var company = ""
        var jobTitle = ""
        var notes = ""
        var photoUri: String? = null

        runCatching {
            context.contentResolver.query(
                ContactsContract.RawContacts.CONTENT_URI,
                arrayOf(
                    ContactsContract.RawContacts._ID,
                    ContactsContract.RawContacts.ACCOUNT_NAME,
                    ContactsContract.RawContacts.ACCOUNT_TYPE,
                ),
                "${ContactsContract.RawContacts.CONTACT_ID} = ? AND ${ContactsContract.RawContacts.DELETED} = 0",
                arrayOf(contactId.toString()),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val an = c.getString(1)
                    val at = c.getString(2)
                    val acc = ContactAccount(
                        name = an,
                        type = at,
                        label = an ?: "Device (Local)",
                        isGoogle = at == "com.google",
                    )
                    existingRaws[acc.key] = id
                    if (existingAccounts.none { it.key == acc.key }) {
                        existingAccounts += acc
                    }
                    if (rawId < 0L || at == "com.google") {
                        rawId = id
                        acctName = an
                        acctType = at
                    }
                }
            }

            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                arrayOf(
                    ContactsContract.Data.MIMETYPE,
                    ContactsContract.Data.DATA1,
                    ContactsContract.Data.DATA2,
                    ContactsContract.Data.DATA3,
                    ContactsContract.Data.DATA4,
                    ContactsContract.Data.PHOTO_URI,
                ),
                "${ContactsContract.Data.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null,
            )?.use { c ->
                while (c.moveToNext()) {
                    val mime = c.getString(0) ?: continue
                    val d1 = c.getString(1).orEmpty()
                    val d2 = c.getString(2).orEmpty()
                    val d3 = c.getString(3).orEmpty()
                    val d4 = c.getString(4).orEmpty()
                    if (photoUri == null) photoUri = c.getString(5)
                    when (mime) {
                        ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE -> {
                            if (firstName.isEmpty()) firstName = d2.ifBlank { d1 }
                            if (lastName.isEmpty()) lastName = d3
                        }
                        ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE -> {
                            val num = d1.trim()
                            val pType = d2.toIntOrNull() ?: ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE
                            if (num.isNotEmpty() && phones.none { it.number == num }) {
                                phones += LabeledPhone(num, pType)
                            }
                        }
                        ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE -> {
                            if (email.isEmpty()) email = d1.trim()
                        }
                        ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE -> {
                            if (company.isEmpty()) company = d1.trim()
                            if (jobTitle.isEmpty()) jobTitle = d4.trim()
                        }
                        ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE -> {
                            if (notes.isEmpty()) notes = d1.trim()
                        }
                    }
                }
            }
        }

        ContactEditableDetails(
            contactId = contactId,
            rawContactId = rawId,
            accountName = acctName,
            accountType = acctType,
            selectedAccounts = existingAccounts,
            existingRawContacts = existingRaws,
            firstName = firstName,
            lastName = lastName,
            phones = if (phones.isEmpty()) listOf(LabeledPhone("")) else phones,
            email = email,
            company = company,
            jobTitle = jobTitle,
            notes = notes,
            photoUri = photoUri,
        )
    }

    /**
     * Supports saving/syncing a contact to ANY single Google account, switching accounts,
     * OR syncing simultaneously to MULTIPLE/BOTH Google accounts + Local Device!
     */
    suspend fun saveContact(details: ContactEditableDetails): Boolean = withContext(Dispatchers.IO) {
        val validPhones = details.phones.filter { it.number.isNotBlank() }
        val fullName = listOf(details.firstName.trim(), details.lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ")

        val photoBytes: ByteArray? = details.newPhotoUri?.let { uri ->
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val bmp = BitmapFactory.decodeStream(stream) ?: return@use null
                    val scaled = Bitmap.createScaledBitmap(bmp, 512, 512, true)
                    ByteArrayOutputStream().use { out ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
                        out.toByteArray()
                    }
                }
            }.getOrNull()
        }

        val targets = details.selectedAccounts.ifEmpty {
            listOf(ContactAccount(details.accountName, details.accountType, details.accountName ?: "Device (Local)", details.accountType == "com.google"))
        }

        var anySaved = false
        for (target in targets) {
            val ops = ArrayList<ContentProviderOperation>()
            val existingRawId = details.existingRawContacts[target.key] ?: if (targets.size == 1 && details.rawContactId > 0L && details.accountName == target.name && details.accountType == target.type) details.rawContactId else -1L

            if (existingRawId <= 0L) {
                ops.add(
                    ContentProviderOperation.newInsert(ContactsContract.RawContacts.CONTENT_URI)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_TYPE, target.type)
                        .withValue(ContactsContract.RawContacts.ACCOUNT_NAME, target.name)
                        .build()
                )
                fun addDataOp(): ContentProviderOperation.Builder =
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValueBackReference(ContactsContract.Data.RAW_CONTACT_ID, 0)

                ops.add(
                    addDataOp()
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, details.firstName.trim())
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, details.lastName.trim())
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, fullName)
                        .build()
                )
                validPhones.forEach { lp ->
                    ops.add(
                        addDataOp()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, lp.number.trim())
                            .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, lp.type)
                            .build()
                    )
                }
                if (details.email.isNotBlank()) {
                    ops.add(
                        addDataOp()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, details.email.trim())
                            .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                            .build()
                    )
                }
                if (details.company.isNotBlank() || details.jobTitle.isNotBlank()) {
                    ops.add(
                        addDataOp()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, details.company.trim())
                            .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, details.jobTitle.trim())
                            .build()
                    )
                }
                if (details.notes.isNotBlank()) {
                    ops.add(
                        addDataOp()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Note.NOTE, details.notes.trim())
                            .build()
                    )
                }
                if (photoBytes != null) {
                    ops.add(
                        addDataOp()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
                            .build()
                    )
                }
            } else {
                val editableMimes = listOf(
                    ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                    ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE,
                ) + if (photoBytes != null) listOf(ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE) else emptyList()

                editableMimes.forEach { mime ->
                    ops.add(
                        ContentProviderOperation.newDelete(ContactsContract.Data.CONTENT_URI)
                            .withSelection(
                                "${ContactsContract.Data.RAW_CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} = ?",
                                arrayOf(existingRawId.toString(), mime),
                            )
                            .build()
                    )
                }

                fun insertForExisting(): ContentProviderOperation.Builder =
                    ContentProviderOperation.newInsert(ContactsContract.Data.CONTENT_URI)
                        .withValue(ContactsContract.Data.RAW_CONTACT_ID, existingRawId)

                ops.add(
                    insertForExisting()
                        .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.StructuredName.CONTENT_ITEM_TYPE)
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.GIVEN_NAME, details.firstName.trim())
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.FAMILY_NAME, details.lastName.trim())
                        .withValue(ContactsContract.CommonDataKinds.StructuredName.DISPLAY_NAME, fullName)
                        .build()
                )
                validPhones.forEach { lp ->
                    ops.add(
                        insertForExisting()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Phone.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Phone.NUMBER, lp.number.trim())
                            .withValue(ContactsContract.CommonDataKinds.Phone.TYPE, lp.type)
                            .build()
                    )
                }
                if (details.email.isNotBlank()) {
                    ops.add(
                        insertForExisting()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Email.ADDRESS, details.email.trim())
                            .withValue(ContactsContract.CommonDataKinds.Email.TYPE, ContactsContract.CommonDataKinds.Email.TYPE_HOME)
                            .build()
                    )
                }
                if (details.company.isNotBlank() || details.jobTitle.isNotBlank()) {
                    ops.add(
                        insertForExisting()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Organization.COMPANY, details.company.trim())
                            .withValue(ContactsContract.CommonDataKinds.Organization.TITLE, details.jobTitle.trim())
                            .build()
                    )
                }
                if (details.notes.isNotBlank()) {
                    ops.add(
                        insertForExisting()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Note.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Note.NOTE, details.notes.trim())
                            .build()
                    )
                }
                if (photoBytes != null) {
                    ops.add(
                        insertForExisting()
                            .withValue(ContactsContract.Data.MIMETYPE, ContactsContract.CommonDataKinds.Photo.CONTENT_ITEM_TYPE)
                            .withValue(ContactsContract.CommonDataKinds.Photo.PHOTO, photoBytes)
                            .build()
                    )
                }
            }

            val ok = runCatching {
                context.contentResolver.applyBatch(ContactsContract.AUTHORITY, ops)
                if (target.isGoogle) {
                    requestGoogleContactsSync(target.name)
                }
                true
            }.getOrDefault(false)
            if (ok) anySaved = true
        }
        anySaved
    }

    suspend fun deleteContact(contactId: Long): Boolean = withContext(Dispatchers.IO) {
        if (contactId <= 0L) return@withContext false
        runCatching {
            context.contentResolver.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                "${ContactsContract.RawContacts.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
            ) > 0
        }.getOrDefault(false)
    }

    /**
     * Detects WhatsApp (com.whatsapp) and WhatsApp Business (com.whatsapp.w4b)
     * chat, voice call, and video call MIME rows for a specific contact.
     */
    suspend fun loadContactChannels(contactId: Long): ContactChannels = withContext(Dispatchers.IO) {
        var waChat: Long? = null
        var waVoice: Long? = null
        var waVideo: Long? = null
        var waBizChat: Long? = null
        var waBizVoice: Long? = null
        var waBizVideo: Long? = null

        val projection = arrayOf(ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE)
        runCatching {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                "${ContactsContract.Data.CONTACT_ID} = ?",
                arrayOf(contactId.toString()),
                null,
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.Data._ID)
                val mimeIdx = c.getColumnIndex(ContactsContract.Data.MIMETYPE)
                while (c.moveToNext()) {
                    val dataId = if (idIdx >= 0) c.getLong(idIdx) else continue
                    when (if (mimeIdx >= 0) c.getString(mimeIdx) else null) {
                        MIME_WA_CHAT -> if (waChat == null) waChat = dataId
                        MIME_WA_VOICE -> if (waVoice == null) waVoice = dataId
                        MIME_WA_VIDEO -> if (waVideo == null) waVideo = dataId
                        MIME_WABIZ_CHAT -> if (waBizChat == null) waBizChat = dataId
                        MIME_WABIZ_VOICE -> if (waBizVoice == null) waBizVoice = dataId
                        MIME_WABIZ_VIDEO -> if (waBizVideo == null) waBizVideo = dataId
                    }
                }
            }
        }
        ContactChannels(
            waChatDataId = waChat,
            waVoiceDataId = waVoice,
            waVideoDataId = waVideo,
            waBizChatDataId = waBizChat,
            waBizVoiceDataId = waBizVoice,
            waBizVideoDataId = waBizVideo,
        )
    }

    fun openWhatsAppDataAction(dataId: Long, mimeType: String, pkg: String) {
        val uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWhatsAppDirectChat(number: String, pkg: String) {
        val digits = number.filter { it.isDigit() }
        if (digits.isEmpty()) return
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://api.whatsapp.com/send?phone=$digits")).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun sendSms(number: String) {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(cleaned)}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun shareContact(contact: ContactEntry) {
        val text = buildString {
            append(contact.name)
            contact.numbers.forEach { append("\n").append(it) }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "Share contact").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    suspend fun setContactStarred(contactId: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        runCatching {
            val values = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
            context.contentResolver.update(
                ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, contactId),
                values,
                null,
                null,
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun getCallCapablePhoneAccounts(): List<PhoneAccountHandle> = runCatching {
        context.getSystemService(TelecomManager::class.java)?.callCapablePhoneAccounts ?: emptyList()
    }.getOrDefault(emptyList())

    @SuppressLint("MissingPermission")
    fun placeCall(number: String, simIndex: Int? = null) {
        val cleaned = number.trim()
        if (cleaned.isEmpty()) return
        val uri = Uri.fromParts("tel", cleaned, null)
        val tm = context.getSystemService(TelecomManager::class.java)
        val extras = Bundle()
        if (simIndex != null) {
            getCallCapablePhoneAccounts().getOrNull(simIndex)?.let {
                extras.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it)
            }
        }
        val placed = runCatching { tm?.placeCall(uri, extras); true }.getOrDefault(false)
        if (!placed) {
            runCatching { context.startActivity(Intent(Intent.ACTION_CALL, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    suspend fun importCustomFont(uri: Uri, displayName: String): Pair<String, String>? = withContext(Dispatchers.IO) {
        runCatching {
            val dest = File(context.filesDir, "custom_font.ttf")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            }
            prefs.edit()
                .putString("font_mode", "custom")
                .putString("custom_font_path", dest.absolutePath)
                .putString("custom_font_name", displayName)
                .apply()
            dest.absolutePath to displayName
        }.getOrNull()
    }

    fun getBlockedNumbers(): Set<String> = prefs.getStringSet("blocked_numbers", emptySet())?.toSet() ?: emptySet()
    fun toggleBlockNumber(number: String): Set<String> {
        val norm = number.filter { it.isDigit() || it == '+' }
        val cur = getBlockedNumbers().toMutableSet()
        if (norm in cur) cur.remove(norm) else if (norm.isNotEmpty()) cur.add(norm)
        prefs.edit().putStringSet("blocked_numbers", cur).apply()
        return cur
    }

    fun getThemeMode(): String = prefs.getString("theme_mode", "dark") ?: "dark"
    fun setThemeMode(mode: String) { prefs.edit().putString("theme_mode", mode).apply() }

    fun getAccentHex(): String = prefs.getString("accent_hex", "#FF5500") ?: "#FF5500"
    fun setAccentHex(hex: String) { prefs.edit().putString("accent_hex", hex).apply() }

    fun isMonetEnabled(): Boolean = prefs.getBoolean("monet_enabled", false)
    fun setMonetEnabled(enabled: Boolean) { prefs.edit().putBoolean("monet_enabled", enabled).apply() }

    fun getFontMode(): String = prefs.getString("font_mode", "geist") ?: "geist"
    fun setFontMode(mode: String) { prefs.edit().putString("font_mode", mode).apply() }

    fun getCustomFontPath(): String? = prefs.getString("custom_font_path", null)
    fun getCustomFontName(): String = prefs.getString("custom_font_name", "None") ?: "None"

    fun getFontScale(): Float = prefs.getFloat("font_scale", 1.0f).coerceIn(0.80f, 1.20f)
    fun setFontScale(scale: Float) { prefs.edit().putFloat("font_scale", scale.coerceIn(0.80f, 1.20f)).apply() }

    fun getVibrationStrength(): Int = prefs.getInt("vibration_strength", 2)
    fun setVibrationStrength(strength: Int) { prefs.edit().putInt("vibration_strength", strength.coerceIn(0, 3)).apply() }

    fun isSoundsEnabled(): Boolean = prefs.getBoolean("sounds_enabled", true)
    fun setSoundsEnabled(enabled: Boolean) { prefs.edit().putBoolean("sounds_enabled", enabled).apply() }

    fun isDialpadTonesEnabled(): Boolean = prefs.getBoolean("dialpad_tones_enabled", true)
    fun setDialpadTonesEnabled(enabled: Boolean) { prefs.edit().putBoolean("dialpad_tones_enabled", enabled).apply() }

    fun isMissedCallNotifEnabled(): Boolean = prefs.getBoolean("missed_call_notif", true)
    fun setMissedCallNotifEnabled(enabled: Boolean) { prefs.edit().putBoolean("missed_call_notif", enabled).apply() }

    fun isOngoingCallNotifEnabled(): Boolean = prefs.getBoolean("ongoing_call_notif", true)
    fun setOngoingCallNotifEnabled(enabled: Boolean) { prefs.edit().putBoolean("ongoing_call_notif", enabled).apply() }

    fun getActiveSimIndex(): Int = prefs.getInt("active_sim_index", 0).coerceAtLeast(0)
    fun setActiveSimIndex(index: Int) { prefs.edit().putInt("active_sim_index", index.coerceAtLeast(0)).apply() }

    fun isShowNavLabels(): Boolean = prefs.getBoolean("show_nav_labels", true)
    fun setShowNavLabels(show: Boolean) { prefs.edit().putBoolean("show_nav_labels", show).apply() }

    fun getLiquidGlassMode(): String = prefs.getString("liquid_glass_mode", "full") ?: "full"
    fun setLiquidGlassMode(mode: String) { prefs.edit().putString("liquid_glass_mode", mode).apply() }

    // NI-Rec recording filter rules: "all" (default) | "only_selected" | "except_selected"
    fun getRecFilterMode(): String = prefs.getString("rec_filter_mode", "all") ?: "all"
    fun setRecFilterMode(mode: String) { prefs.edit().putString("rec_filter_mode", mode).apply() }

    fun isRecUnknownCallers(): Boolean = prefs.getBoolean("rec_unknown_callers", true)
    fun setRecUnknownCallers(enabled: Boolean) { prefs.edit().putBoolean("rec_unknown_callers", enabled).apply() }

    fun getRecSelectedNumbers(): Set<String> = prefs.getStringSet("rec_selected_numbers", emptySet())?.toSet() ?: emptySet()
    fun toggleRecSelectedNumber(number: String): Set<String> {
        val norm = normalizeNumber(number)
        if (norm.isEmpty()) return getRecSelectedNumbers()
        val cur = getRecSelectedNumbers().toMutableSet()
        if (norm in cur) cur.remove(norm) else cur.add(norm)
        prefs.edit().putStringSet("rec_selected_numbers", cur).apply()
        return cur
    }

    fun getSpeedDial(digit: String): String? = prefs.getString("speed_dial_$digit", null)?.takeIf { it.isNotBlank() }
    fun setSpeedDial(digit: String, number: String) {
        prefs.edit().putString("speed_dial_$digit", number.trim()).apply()
    }

    companion object {
        const val PKG_WA = "com.whatsapp"
        const val PKG_WABIZ = "com.whatsapp.w4b"
        const val MIME_WA_CHAT = "vnd.android.cursor.item/vnd.com.whatsapp.profile"
        const val MIME_WA_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
        const val MIME_WA_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
        const val MIME_WABIZ_CHAT = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile"
        const val MIME_WABIZ_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call"
        const val MIME_WABIZ_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"

        private val t9Map = mapOf(
            'a' to '2', 'b' to '2', 'c' to '2',
            'd' to '3', 'e' to '3', 'f' to '3',
            'g' to '4', 'h' to '4', 'i' to '4',
            'j' to '5', 'k' to '5', 'l' to '5',
            'm' to '6', 'n' to '6', 'o' to '6',
            'p' to '7', 'q' to '7', 'r' to '7', 's' to '7',
            't' to '8', 'u' to '8', 'v' to '8',
            'w' to '9', 'x' to '9', 'y' to '9', 'z' to '9',
        )

        fun buildT9Key(name: String): String {
            if (name.isEmpty()) return ""
            val sb = StringBuilder(name.length)
            for (ch in name) {
                t9Map[ch.lowercaseChar()]?.let { sb.append(it) }
            }
            return sb.toString()
        }

        fun buildSortKey(name: String): String = name.trim().lowercase()

        /**
         * Preserves shortcodes (e.g. 010, 911, *123#) while normalizing standard E.164 / local numbers.
         */
        fun normalizeNumber(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return ""
            if (trimmed.startsWith("*") || trimmed.startsWith("#")) return trimmed
            val digits = trimmed.filter(Char::isDigit)
            if (digits.length <= 6) return digits
            return digits.takeLast(9)
        }

        fun sameNumber(a: String, b: String): Boolean {
            val na = normalizeNumber(a)
            val nb = normalizeNumber(b)
            return na.isNotEmpty() && na == nb
        }

        /**
         * O(1) per-contact T9 check using precomputed t9NameDigits & normalizedNumbers.
         */
        fun matchesT9(contact: ContactEntry, digits: String): Boolean {
            if (digits.isBlank()) return false
            val q = digits.filter { it.isDigit() }
            if (q.isEmpty()) return false
            if (contact.normalizedNumbers.isNotEmpty()) {
                if (contact.normalizedNumbers.any { it.contains(q) }) return true
            } else if (contact.numbers.any { it.filter(Char::isDigit).contains(q) }) {
                return true
            }
            val t9 = contact.t9NameDigits.ifEmpty { buildT9Key(contact.name) }
            return t9.contains(q)
        }

        /**
         * Groups consecutive call logs for the same number (e.g. MOM (5)) while preserving order.
         */
        fun groupConsecutiveLogs(logs: List<CallLogEntry>): List<CallLogEntry> {
            if (logs.isEmpty()) return emptyList()
            val out = ArrayList<CallLogEntry>(logs.size)
            var current = logs[0]
            var count = 1
            for (i in 1 until logs.size) {
                val next = logs[i]
                if (sameNumber(current.number, next.number)) {
                    count++
                } else {
                    out.add(if (count > 1) current.copy(groupCount = count) else current)
                    current = next
                    count = 1
                }
            }
            out.add(if (count > 1) current.copy(groupCount = count) else current)
            return out
        }
    }
}
