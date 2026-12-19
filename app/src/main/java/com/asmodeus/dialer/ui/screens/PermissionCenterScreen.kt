package com.asmodeus.dialer.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors

data class PermissionStatusSummary(
    val isDefaultDialer: Boolean,
    val phoneGranted: Boolean,
    val callLogGranted: Boolean,
    val contactsGranted: Boolean,
    val notificationsGranted: Boolean,
    val audioBluetoothGranted: Boolean,
    val overlayBubbleGranted: Boolean,
    val batteryUnrestricted: Boolean,
) {
    val grantedCount: Int
        get() = listOf(
            isDefaultDialer,
            phoneGranted,
            callLogGranted,
            contactsGranted,
            notificationsGranted,
            audioBluetoothGranted,
            overlayBubbleGranted,
            batteryUnrestricted,
        ).count { it }

    val totalCount: Int get() = 8
    val missingCoreCount: Int
        get() = listOf(isDefaultDialer, phoneGranted, callLogGranted, contactsGranted, notificationsGranted).count { !it }
}

fun inspectPermissionSummary(context: Context): PermissionStatusSummary {
    fun has(p: String) = ContextCompat.checkSelfPermission(context, p) == PackageManager.PERMISSION_GRANTED
    val rm = context.getSystemService(RoleManager::class.java)
    val isDefault = rm?.isRoleHeld(RoleManager.ROLE_DIALER) == true
    val phoneOk = has(Manifest.permission.CALL_PHONE) && has(Manifest.permission.READ_PHONE_STATE) && has(Manifest.permission.ANSWER_PHONE_CALLS)
    val logOk = has(Manifest.permission.READ_CALL_LOG) && has(Manifest.permission.WRITE_CALL_LOG)
    val contactsOk = has(Manifest.permission.READ_CONTACTS) && has(Manifest.permission.WRITE_CONTACTS)
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) has(Manifest.permission.POST_NOTIFICATIONS) else true
    val audioBtOk = has(Manifest.permission.RECORD_AUDIO) &&
        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) has(Manifest.permission.BLUETOOTH_CONNECT) else true)
    val overlayOk = Settings.canDrawOverlays(context)
    val pm = context.getSystemService(PowerManager::class.java)
    val batteryOk = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
    return PermissionStatusSummary(
        isDefaultDialer = isDefault,
        phoneGranted = phoneOk,
        callLogGranted = logOk,
        contactsGranted = contactsOk,
        notificationsGranted = notifOk,
        audioBluetoothGranted = audioBtOk,
        overlayBubbleGranted = overlayOk,
        batteryUnrestricted = batteryOk,
    )
}

@Composable
fun PermissionCenterScreen(
    summary: PermissionStatusSummary,
    onRequestAllAndDefault: () -> Unit,
    onRequestDefaultDialer: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TactileFab(onClick = onBack, size = 38.dp, variant = TactileFabVariant.Surface, contentDescription = "Back") {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Permission Center", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 19.sp)
                Text("${summary.grantedCount} of ${summary.totalCount} ready", fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            TactileCard(variant = TactileCardVariant.Hero, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Full In-Call UI, Contact Editing & Sync",
                        fontFamily = font,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                    )
                    Text(
                        "Android requires Asmodeus Dialer to be your Default Phone App to display the full In-Call screen, answer calls, and manage call audio.",
                        fontFamily = font,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                    )
                    ButtonInButton(
                        text = if (summary.missingCoreCount == 0) "All Core Permissions Active" else "Grant All & Set Default Dialer",
                        onClick = onRequestAllAndDefault,
                        outerColor = colors.surfaceRecessed,
                        discColor = colors.accent,
                        textColor = colors.textPrimary,
                        innerGlyph = { Icon(Icons.Filled.Shield, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp)) },
                    )
                }
            }

            PermissionItemCard(
                icon = Icons.Filled.PhoneInTalk,
                title = "Default Phone App",
                subtitle = "Required by Android for full In-Call UI, incoming call screen & DTMF",
                granted = summary.isDefaultDialer,
                actionLabel = "SET DEFAULT",
                onAction = onRequestDefaultDialer,
            )

            PermissionItemCard(
                icon = Icons.Filled.Call,
                title = "Phone & Call Control",
                subtitle = "Place, answer, hold, and manage dual-SIM calls",
                granted = summary.phoneGranted,
                onAction = {
                    onRequestPermissions(
                        arrayOf(
                            Manifest.permission.CALL_PHONE,
                            Manifest.permission.READ_PHONE_STATE,
                            Manifest.permission.READ_PHONE_NUMBERS,
                            Manifest.permission.ANSWER_PHONE_CALLS,
                        )
                    )
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.History,
                title = "Call History",
                subtitle = "Read and manage recent incoming, outgoing & missed calls",
                granted = summary.callLogGranted,
                onAction = {
                    onRequestPermissions(arrayOf(Manifest.permission.READ_CALL_LOG, Manifest.permission.WRITE_CALL_LOG))
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.Contacts,
                title = "Contacts & Google Accounts",
                subtitle = "Read, create, edit contacts & sync with Google accounts",
                granted = summary.contactsGranted,
                onAction = {
                    onRequestPermissions(
                        arrayOf(
                            Manifest.permission.READ_CONTACTS,
                            Manifest.permission.WRITE_CONTACTS,
                            Manifest.permission.GET_ACCOUNTS,
                        )
                    )
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.Notifications,
                title = "Notifications & Incoming Call Alerts",
                subtitle = "Full-screen incoming calls, ongoing call banner & missed call alerts",
                granted = summary.notificationsGranted,
                onAction = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        onRequestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                    } else {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.Mic,
                title = "Microphone & Bluetooth Audio",
                subtitle = "Switch call audio to Bluetooth headsets & enable call audio capture",
                granted = summary.audioBluetoothGranted,
                onAction = {
                    val list = mutableListOf(Manifest.permission.RECORD_AUDIO)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        list.add(Manifest.permission.BLUETOOTH_CONNECT)
                    }
                    onRequestPermissions(list.toTypedArray())
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.PictureInPictureAlt,
                title = "Floating Call Bubble Overlay",
                subtitle = "Return to an active call from any app via a draggable floating bubble",
                granted = summary.overlayBubbleGranted,
                actionLabel = "ALLOW",
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            )

            PermissionItemCard(
                icon = Icons.Filled.BatteryChargingFull,
                title = "Unrestricted Battery (ColorOS)",
                subtitle = "Prevents OPPO ColorOS from killing incoming calls or NI-Rec daemon",
                granted = summary.batteryUnrestricted,
                actionLabel = "ALLOW",
                onAction = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
                                .setData(Uri.parse("package:${context.packageName}"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
            )

            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun PermissionItemCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String = "GRANT",
    onAction: () -> Unit,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    TactileCard(
        variant = TactileCardVariant.Standard,
        cornerRadius = ClickTokens.Radius.card,
        contentPadding = 13.dp,
        onClick = if (granted) null else onAction,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(if (granted) colors.accentSoft else colors.surfaceRecessed),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = if (granted) colors.accent else colors.textSecondary, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                Text(subtitle, fontFamily = font, color = colors.textSecondary, fontSize = 11.sp)
            }
            if (granted) {
                Icon(Icons.Filled.CheckCircle, contentDescription = "Granted", tint = colors.accent, modifier = Modifier.size(20.dp))
            } else {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                        .background(colors.accent)
                        .tactileClickable(feedback = ClickTokens.Feedback.SNAP, onClick = onAction)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(actionLabel, fontFamily = GeistMonoFamily, color = colors.onAccent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
