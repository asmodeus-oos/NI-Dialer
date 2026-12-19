package com.asmodeus.dialer.ui.screens

import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.data.ContactAccount
import com.asmodeus.dialer.data.ContactEditableDetails
import com.asmodeus.dialer.data.LabeledPhone
import com.asmodeus.dialer.ui.components.ButtonInButton
import com.asmodeus.dialer.ui.components.ContactAvatar
import com.asmodeus.dialer.ui.components.TactileCard
import com.asmodeus.dialer.ui.components.TactileCardVariant
import com.asmodeus.dialer.ui.components.TactileFab
import com.asmodeus.dialer.ui.components.TactileFabVariant
import com.asmodeus.dialer.ui.components.tactileClickable
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors

private val PHONE_TYPES = listOf(
    ContactsContract.CommonDataKinds.Phone.TYPE_MOBILE to "Mobile",
    ContactsContract.CommonDataKinds.Phone.TYPE_WORK to "Work",
    ContactsContract.CommonDataKinds.Phone.TYPE_HOME to "Home",
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactEditorScreen(
    initial: ContactEditableDetails,
    accounts: List<ContactAccount>,
    onSave: (ContactEditableDetails) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val isEditing = initial.contactId > 0L

    var firstName by remember(initial) { mutableStateOf(initial.firstName) }
    var lastName by remember(initial) { mutableStateOf(initial.lastName) }
    var phones by remember(initial) { mutableStateOf(initial.phones.ifEmpty { listOf(LabeledPhone("")) }) }
    var email by remember(initial) { mutableStateOf(initial.email) }
    var company by remember(initial) { mutableStateOf(initial.company) }
    var jobTitle by remember(initial) { mutableStateOf(initial.jobTitle) }
    var notes by remember(initial) { mutableStateOf(initial.notes) }
    var newPhotoUri by remember(initial) { mutableStateOf<Uri?>(initial.newPhotoUri) }
    var confirmDelete by remember { mutableStateOf(false) }

    // Multi-select Google / Local accounts (works in BOTH Create AND Edit!)
    val initialAccountKeys = remember(initial, accounts) {
        val fromInitial = initial.selectedAccounts.map { it.key }.toSet()
        when {
            fromInitial.isNotEmpty() -> fromInitial
            initial.accountName != null || initial.accountType != null -> setOf("${initial.accountType.orEmpty()}::${initial.accountName.orEmpty()}")
            else -> listOfNotNull(accounts.firstOrNull { it.isGoogle } ?: accounts.firstOrNull()).map { it.key }.toSet()
        }
    }
    var selectedAccountKeys by remember(initialAccountKeys) { mutableStateOf(initialAccountKeys) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) newPhotoUri = uri
    }

    val canSave = (firstName.isNotBlank() || lastName.isNotBlank() || phones.any { it.number.isNotBlank() }) && selectedAccountKeys.isNotEmpty()
    val previewName = listOf(firstName.trim(), lastName.trim()).filter { it.isNotEmpty() }.joinToString(" ").ifEmpty { "New" }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Top Bar: Back TactileFab + Title + Matching Accented Icon Save TactileFab!
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileFab(onClick = onBack, size = 40.dp, variant = TactileFabVariant.Surface, contentDescription = "Back") {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = if (isEditing) "Edit Contact" else "New Contact",
                    fontFamily = font,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                )
            }

            TactileFab(
                onClick = {
                    val chosenAccounts = accounts.filter { it.key in selectedAccountKeys }
                    onSave(
                        initial.copy(
                            accountName = chosenAccounts.firstOrNull()?.name,
                            accountType = chosenAccounts.firstOrNull()?.type,
                            selectedAccounts = chosenAccounts,
                            firstName = firstName,
                            lastName = lastName,
                            phones = phones,
                            email = email,
                            company = company,
                            jobTitle = jobTitle,
                            notes = notes,
                            newPhotoUri = newPhotoUri,
                        )
                    )
                },
                size = 40.dp,
                variant = TactileFabVariant.Accent,
                enabled = canSave,
                contentDescription = "Save Contact",
            ) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = if (canSave) colors.onAccent else colors.textTertiary,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = ClickTokens.Space.screenPad, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Large 128dp Contact Picture + Multi-Select Google Account Sync Picker
            TactileCard(variant = TactileCardVariant.Hero, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(128.dp)
                            .tactileClickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        ContactAvatar(
                            name = previewName,
                            photoUri = newPhotoUri?.toString() ?: initial.photoUri,
                            size = 128.dp,
                            fontSize = 42.sp,
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .border(2.dp, colors.surfaceElevated, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Change photo", tint = colors.onAccent, modifier = Modifier.size(17.dp))
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "SYNC TO ACCOUNTS (TAP TO SELECT ONE OR MULTIPLE)",
                            fontFamily = GeistMonoFamily,
                            color = colors.textSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.7.sp,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            accounts.forEach { acc ->
                                val active = acc.key in selectedAccountKeys
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                        .background(if (active) colors.accentSoft else colors.surfaceButton)
                                        .border(
                                            1.dp,
                                            if (active) colors.accent else colors.surfaceButtonBorder,
                                            RoundedCornerShape(ClickTokens.Radius.pill),
                                        )
                                        .tactileClickable(feedback = ClickTokens.Feedback.SNAP) {
                                            val next = selectedAccountKeys.toMutableSet()
                                            if (active && next.size > 1) {
                                                next.remove(acc.key)
                                            } else {
                                                next.add(acc.key)
                                            }
                                            selectedAccountKeys = next
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = if (active) Icons.Filled.Check else if (acc.isGoogle) Icons.Filled.CloudDone else Icons.Filled.PhoneAndroid,
                                        contentDescription = null,
                                        tint = if (active) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = acc.label,
                                        fontFamily = font,
                                        color = if (active) colors.accent else colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Name Fields
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("NAME", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    EditorInputField(value = firstName, onValueChange = { firstName = it }, placeholder = "First name")
                    EditorInputField(value = lastName, onValueChange = { lastName = it }, placeholder = "Last name")
                }
            }

            // Phone Numbers
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("PHONE NUMBERS", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                .background(colors.accentSoft)
                                .tactileClickable(feedback = ClickTokens.Feedback.SNAP) {
                                    phones = phones + LabeledPhone("")
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                            Text("ADD", fontFamily = GeistMonoFamily, color = colors.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    phones.forEachIndexed { idx, lp ->
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.weight(1f)) {
                                    EditorInputField(
                                        value = lp.number,
                                        onValueChange = { updated ->
                                            phones = phones.toMutableList().also { it[idx] = lp.copy(number = updated) }
                                        },
                                        placeholder = "Phone number",
                                        keyboardType = KeyboardType.Phone,
                                        mono = true,
                                    )
                                }
                                if (phones.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .tactileClickable {
                                                phones = phones.toMutableList().also { it.removeAt(idx) }
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Remove", tint = colors.dangerRed, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PHONE_TYPES.forEach { (typeVal, label) ->
                                    val active = lp.type == typeVal
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                            .background(if (active) colors.accent else colors.surfaceButton)
                                            .tactileClickable(feedback = ClickTokens.Feedback.TICK) {
                                                phones = phones.toMutableList().also { it[idx] = lp.copy(type = typeVal) }
                                            }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = font,
                                            color = if (active) colors.onAccent else colors.textPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Email, Organization & Notes
            TactileCard(variant = TactileCardVariant.Standard, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("DETAILS", fontFamily = GeistMonoFamily, color = colors.textSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp)
                    EditorInputField(value = email, onValueChange = { email = it }, placeholder = "Email address", keyboardType = KeyboardType.Email)
                    EditorInputField(value = company, onValueChange = { company = it }, placeholder = "Company / Organization")
                    EditorInputField(value = jobTitle, onValueChange = { jobTitle = it }, placeholder = "Job title")
                    EditorInputField(value = notes, onValueChange = { notes = it }, placeholder = "Notes", singleLine = false)
                }
            }

            if (isEditing) {
                if (!confirmDelete) {
                    ButtonInButton(
                        text = "Delete Contact",
                        onClick = { confirmDelete = true },
                        outerColor = colors.dangerRedSoft,
                        discColor = colors.dangerRed,
                        textColor = colors.dangerRed,
                        innerGlyph = { Icon(Icons.Filled.Delete, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(18.dp)) },
                    )
                } else {
                    TactileCard(variant = TactileCardVariant.Recessed, modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Text("Delete this contact permanently?", fontFamily = font, color = colors.dangerRed, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                        .background(colors.surface)
                                        .tactileClickable { confirmDelete = false }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Cancel", fontFamily = font, color = colors.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(ClickTokens.Radius.pill))
                                        .background(colors.dangerRed)
                                        .tactileClickable { onDelete(initial.contactId) }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("Confirm Delete", fontFamily = font, color = colors.onAccent, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(36.dp))
        }
    }
}

@Composable
private fun EditorInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    mono: Boolean = false,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ClickTokens.Radius.sub))
            .background(colors.surfaceRecessed)
            .border(1.dp, colors.surfaceButtonBorder, RoundedCornerShape(ClickTokens.Radius.sub))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                fontFamily = if (mono) GeistMonoFamily else font,
                color = colors.textTertiary,
                fontSize = 13.5.sp,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = TextStyle(
                fontFamily = if (mono) GeistMonoFamily else font,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
            ),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
