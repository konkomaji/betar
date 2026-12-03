package app.betar.comm.ui.nav

import androidx.annotation.DrawableRes
import app.betar.comm.R

/**
 * The three bottom-bar tabs (redesign 2026-12-04, DESIGN-PHILOSOPHY.md §4.1): Feed, Chats, You.
 * Nearby is no longer a tab. Its screen opens from the signal ribbon at the top instead, since a
 * tab that is usually empty is the "0 people nearby" problem Bitchat users complained about.
 */
enum class BetarDestination(
    val route: String,
    val label: String,
    @DrawableRes val icon: Int,
    @DrawableRes val iconSelected: Int,
) {
    Feed(route = "feed", label = "Feed", icon = R.drawable.ic_tab_feed, iconSelected = R.drawable.ic_tab_feed_filled),
    Chats(route = "chats", label = "Chats", icon = R.drawable.ic_tab_chats, iconSelected = R.drawable.ic_tab_chats_filled),
    You(route = "you", label = "You", icon = R.drawable.ic_tab_you, iconSelected = R.drawable.ic_tab_you_filled),
}
