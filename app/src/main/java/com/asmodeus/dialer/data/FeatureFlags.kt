package com.asmodeus.dialer.data

import android.content.Context
import androidx.compose.runtime.Immutable

/**
 * Persisted feature flags for all Phase 2 enhancements so every new capability
 * can be toggled on/off cleanly from Settings without code changes.
 */
@Immutable
data class DialerFeatureFlags(
    val groupConsecutiveRecents: Boolean = true,
    val fastAlphaScroller: Boolean = true,
    val dialpadLongPressShortcuts: Boolean = true,
    val swipeActionsEnabled: Boolean = true,
    val t9MatchHighlighting: Boolean = true,
    val sortByLastName: Boolean = false,
)

class FeatureFlagStore(context: Context) {
    private val prefs = context.getSharedPreferences("asmodeus_prefs", Context.MODE_PRIVATE)

    fun load(): DialerFeatureFlags = DialerFeatureFlags(
        groupConsecutiveRecents = prefs.getBoolean("ff_group_recents", true),
        fastAlphaScroller = prefs.getBoolean("ff_alpha_scroller", true),
        dialpadLongPressShortcuts = prefs.getBoolean("ff_dialpad_shortcuts", true),
        swipeActionsEnabled = prefs.getBoolean("ff_swipe_actions", true),
        t9MatchHighlighting = prefs.getBoolean("ff_t9_highlight", true),
        sortByLastName = prefs.getBoolean("ff_sort_last_name", false),
    )

    fun save(flags: DialerFeatureFlags) {
        prefs.edit()
            .putBoolean("ff_group_recents", flags.groupConsecutiveRecents)
            .putBoolean("ff_alpha_scroller", flags.fastAlphaScroller)
            .putBoolean("ff_dialpad_shortcuts", flags.dialpadLongPressShortcuts)
            .putBoolean("ff_swipe_actions", flags.swipeActionsEnabled)
            .putBoolean("ff_t9_highlight", flags.t9MatchHighlighting)
            .putBoolean("ff_sort_last_name", flags.sortByLastName)
            .apply()
    }
}
