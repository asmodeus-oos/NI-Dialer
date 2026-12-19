package com.asmodeus.dialer.telephony

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.asmodeus.dialer.MainActivity
import com.asmodeus.dialer.data.CallNote

object NoteReminderScheduler {
    private const val CHANNEL_ID = "ni_note_reminders"
    const val EXTRA_NOTE_ID = "note_id"
    const val EXTRA_TITLE = "note_title"
    const val EXTRA_BODY = "note_body"
    const val EXTRA_NUMBER = "note_number"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        "Call Note Reminders",
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = "Scheduled follow-up reminders from NI-Dialer call notes"
                    }
                )
            }
        }
    }

    fun schedule(context: Context, note: CallNote) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val reqCode = note.id.hashCode()
        val intent = Intent(context, NoteReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, note.id)
            putExtra(EXTRA_TITLE, note.contactName.ifBlank { note.number.ifBlank { "Call Follow-Up" } })
            putExtra(EXTRA_BODY, note.noteText.take(140))
            putExtra(EXTRA_NUMBER, note.number)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (note.reminderAtMillis <= System.currentTimeMillis()) {
            am.cancel(pi)
            return
        }
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, note.reminderAtMillis, pi)
        }
    }

    fun cancel(context: Context, noteId: String) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, NoteReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        am.cancel(pi)
    }

    internal fun showNotification(
        context: Context,
        noteId: String,
        title: String,
        body: String,
        number: String,
    ) {
        ensureChannel(context)
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            noteId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_edit)
            .setContentTitle("Follow-Up: $title")
            .setContentText(body.ifBlank { "Tap to open call note" })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.ifBlank { "Tap to open call note" }))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPi)

        if (number.isNotBlank()) {
            val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val dialPi = PendingIntent.getActivity(
                context,
                noteId.hashCode() + 1,
                dialIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(android.R.drawable.ic_menu_call, "Call Back", dialPi)
        }

        runCatching { nm.notify(noteId.hashCode(), builder.build()) }
    }
}

class NoteReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getStringExtra(NoteReminderScheduler.EXTRA_NOTE_ID) ?: return
        val title = intent.getStringExtra(NoteReminderScheduler.EXTRA_TITLE) ?: "Call Note"
        val body = intent.getStringExtra(NoteReminderScheduler.EXTRA_BODY).orEmpty()
        val number = intent.getStringExtra(NoteReminderScheduler.EXTRA_NUMBER).orEmpty()
        NoteReminderScheduler.showNotification(context, noteId, title, body, number)
    }
}
