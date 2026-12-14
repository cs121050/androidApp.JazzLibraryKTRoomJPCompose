package com.example.jazzlibraryktroomjpcompose.ui.playlist

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * The two icons used in the design, as vectors built from Material path data.
 * Defined here so they never depend on your material-icons version.
 * Use them with tint, e.g. Icon(PlaylistIcon, null, tint = MaterialTheme.colorScheme.primary).
 */
private fun materialIcon(name: String, pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).addPath(
        pathData = PathParser().parsePathString(pathData).toNodes(),
        fill = SolidColor(Color.Black)
    ).build()

/** "playlist_play": three lines and a play triangle. Used for the tab toggle, chips and list items. */
val PlaylistIcon: ImageVector by lazy {
    materialIcon("PlaylistIcon", "M4 10h12v2H4zm0-4h12v2H4zm0 8h8v2H4zm10 0v6l5-3z")
}

/** "sort": three bars of decreasing length. Used for the dropdown's sort button. */
val SortIcon: ImageVector by lazy {
    materialIcon("SortIcon", "M3 18h6v-2H3v2zM3 6v2h18V6H3zm0 7h12v-2H3v2z")
}
