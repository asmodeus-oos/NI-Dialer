package com.asmodeus.dialer.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.asmodeus.dialer.data.ContactEntry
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
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.asmodeus.dialer.ui.theme.ClickTokens
import com.asmodeus.dialer.ui.theme.GeistMonoFamily
import com.asmodeus.dialer.ui.theme.LocalAppFont
import com.asmodeus.dialer.ui.theme.LocalXColors
import kotlinx.coroutines.launch

@Composable
fun ContactsScreen(
    contacts: List<ContactEntry>,
    favorites: List<ContactEntry>,
    query: String,
    simCount: Int,
    syncStatusMessage: String?,
    fastAlphaScrollerEnabled: Boolean,
    onQueryChange: (String) -> Unit,
    onSelectContact: (ContactEntry) -> Unit,
    onCall: (String, Int?) -> Unit,
    onSyncGoogle: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalXColors.current
    val font = LocalAppFont.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val hasFavStrip = favorites.isNotEmpty() && query.isBlank()
    var simPickerTarget by remember { mutableStateOf<ContactEntry?>(null) }

    // Precompute A-Z jump index map off the scroll path
    val alphaIndices = remember(contacts, hasFavStrip) {
        val map = LinkedHashMap<Char, Int>()
        val offset = if (hasFavStrip) 1 else 0
        contacts.forEachIndexed { idx, c ->
            val first = c.name.trim().firstOrNull()?.uppercaseChar() ?: '#'
            val key = if (first in 'A'..'Z') first else '#'
            if (key !in map) map[key] = idx + offset
        }
        map
    }

    val headerHazeState = rememberHazeState()
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(headerHazeState),
            contentPadding = PaddingValues(top = 164.dp, bottom = 156.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Merged Favorites Horizontal Scrollable Carousel
            if (favorites.isNotEmpty() && query.isBlank()) {
                item(key = "favorites_carousel", contentType = "favorites_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 6.dp)) {
                        Row(
                            modifier = Modifier.padding(horizontal = ClickTokens.Space.screenPad),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = colors.accent, modifier = Modifier.size(13.dp))
                            Text(
                                text = "FAVORITES",
                                fontFamily = GeistMonoFamily,
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = ClickTokens.Space.screenPad),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(favorites, key = { "fav_${it.id}" }, contentType = { "fav_card" }) { fav ->
                                TactileListCard(
                                    cornerRadius = ClickTokens.Radius.compact,
                                    contentPadding = 12.dp,
                                    onClick = { onSelectContact(fav) },
                                    modifier = Modifier.width(106.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(7.dp),
                                    ) {
                                        ContactAvatar(
                                            name = fav.name,
                                            photoUri = fav.photoUri,
                                            size = 54.dp,
                                            fontSize = 18.sp,
                                        )
                                        Text(
                                            text = fav.name,
                                            fontFamily = font,
                                            color = colors.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (contacts.isEmpty()) {
                item(key = "empty_contacts") {
                    Box(modifier = Modifier.fillParentMaxHeight(0.6f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("No contacts found", fontFamily = font, color = colors.textSecondary, fontSize = 14.sp)
                    }
                }
            } else {
                items(contacts, key = { it.id }, contentType = { "contact_row" }) { contact ->
                    TactileListCard(
                        cornerRadius = ClickTokens.Radius.card,
                        contentPadding = 12.dp,
                        onClick = { onSelectContact(contact) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = ClickTokens.Space.screenPad),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            ContactAvatar(
                                name = contact.name,
                                photoUri = contact.photoUri,
                                size = 42.dp,
                                fontSize = 15.sp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.name,
                                    fontFamily = font,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = contact.numbers.firstOrNull().orEmpty(),
                                    fontFamily = GeistMonoFamily,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            TactileListIconButton(
                                onClick = {
                                    val num = contact.numbers.firstOrNull() ?: return@TactileListIconButton
                                    if (simCount > 1) {
                                        simPickerTarget = contact
                                    } else {
                                        onCall(num, 0)
                                    }
                                },
                                size = 40.dp,
                                variant = TactileFabVariant.Accent,
                                contentDescription = "Call",
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            }
        }

            // A-Z Fast Alphabetical Scroller Rail (behind featureFlags.fastAlphaScroller)
            if (fastAlphaScrollerEnabled && alphaIndices.size >= 4 && query.isBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 3.dp, bottom = 96.dp)
                        .liquidGlass(
                            shape = RoundedCornerShape(ClickTokens.Radius.pill),
                            tier = GlassTier.SPECULAR,
                            role = GlassSurfaceRole.BUTTON,
                        )
                        .padding(horizontal = 3.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    alphaIndices.entries.forEach { (letter, targetIdx) ->
                        Text(
                            text = letter.toString(),
                            fontFamily = GeistMonoFamily,
                            color = colors.accent,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .tactileClickable(feedback = ClickTokens.Feedback.TICK) {
                                    scope.launch { listState.scrollToItem(targetIdx) }
                                }
                                .padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
            }

        DialerHeader(
            title = "Contacts",
            onToggleTheme = onToggleTheme,
            onOpenSettings = onOpenSettings,
            blurSourceState = headerHazeState,
            extraAction = {
                TactileFab(
                    onClick = onSyncGoogle,
                    size = 40.dp,
                    variant = TactileFabVariant.Surface,
                    contentDescription = "Sync Google Contacts",
                ) {
                    Icon(Icons.Filled.CloudSync, contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                }
            },
            bottomContent = {
                if (!syncStatusMessage.isNullOrBlank()) {
                    Text(
                        text = syncStatusMessage,
                        fontFamily = GeistMonoFamily,
                        color = colors.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = ClickTokens.Space.screenPad, vertical = 2.dp),
                    )
                }
                TactileCard(
                    variant = TactileCardVariant.Recessed,
                    cornerRadius = ClickTokens.Radius.pill,
                    contentPadding = 11.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = ClickTokens.Space.screenPad, vertical = 6.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                Text("Search ${contacts.size} contacts...", fontFamily = font, color = colors.textSecondary, fontSize = 13.5.sp)
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = font, color = colors.textPrimary, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(colors.accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .tactileClickable { onQueryChange("") },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                }
            },
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }

    val target = simPickerTarget
    if (target != null) {
        val number = target.numbers.firstOrNull().orEmpty()
        SimPickerDialog(
            title = target.name.ifBlank { number },
            number = number,
            onSelectSim = { sim ->
                simPickerTarget = null
                if (number.isNotBlank()) onCall(number, sim)
            },
            onDismiss = { simPickerTarget = null },
        )
    }
}
