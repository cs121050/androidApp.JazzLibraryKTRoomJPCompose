@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.example.jazzlibraryktroomjpcompose.ui.playlist

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/**
 * Page of the morphing modal opened by the chip on the playlist screen (design A1).
 *
 *  - First row: "Choose playlist" + sort icon, then a divider, then the playlists "exactly as is".
 *  - Sort icon: tap 1 = A-Z (lit), tap 2 = by video count (lit), tap 3 = off = custom order.
 *  - The playlist icon of each row is the DRAG HANDLE. Dragging works only while sorting is off.
 *  - Tap = select, long press = Rename/Delete page.
 */
@Composable
fun PlaylistDropdownPage(
    state: PlaylistTabState,
    width: Dp,
    onSortClick: () -> Unit,
    onSelect: (Long) -> Unit,
    onLongPress: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sortMode = state.sortMode
    val canReorder = sortMode == PlaylistSortMode.CUSTOM

    Column(Modifier.width(width)) {
        MenuHeader(title = "Choose playlist", onBack = null) {
            if (sortMode.isActive) {
                Text(
                    text = if (sortMode == PlaylistSortMode.ALPHABETICAL) "A-Z" else "1-9",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primary,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            SortButton(active = sortMode.isActive, onClick = onSortClick)
        }
        HorizontalDivider(color = colors.outlineVariant)

        val playlists = state.playlistsForDropdown
        if (playlists.isEmpty()) {
            EmptyText("There are no playlists yet")
        } else {
            val listState = rememberLazyListState()
            val keys = remember(playlists) { playlists.map { it.id } }
            val byId = remember(playlists) { playlists.associateBy { it.id } }
            val reorder = rememberListReorderState(
                keys = keys,
                listState = listState,
                firstItemIndex = 0,
                enabled = canReorder,
                onDrop = onReorder
            )

            LazyColumn(state = listState, modifier = Modifier.heightIn(max = ListMaxHeight)) {
                items(reorder.order, key = { it }) { id ->
                    val playlist = byId[id] ?: return@items
                    val dragging = reorder.draggingKey == id
                    PlaylistRow(
                        name = playlist.name,
                        trailing = playlist.videoCount.toString(),
                        selected = playlist.id == state.selected?.id,
                        onClick = { onSelect(id) },
                        onLongClick = { onLongPress(id) },
                        modifier = if (dragging) {
                            Modifier
                                .zIndex(1f)
                                .graphicsLayer { translationY = reorder.dragOffset }
                                .background(colors.surfaceColorAtElevation(10.dp))
                        } else {
                            Modifier.animateItem()
                        },
                        leading = {
                            DragHandleIcon(enabled = canReorder, modifier = reorder.dragHandle(id))
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DragHandleIcon(enabled: Boolean, modifier: Modifier) {
    // A generous touch target around the 18dp icon makes the handle easy to grab.
    Box(Modifier.size(width = 36.dp, height = RowMinHeight).then(modifier), contentAlignment = Alignment.CenterStart) {
        Icon(
            imageVector = PlaylistIcon,
            contentDescription = if (enabled) "Drag to reorder" else null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.4f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SortButton(active: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(
        targetValue = if (active) colors.primary.copy(alpha = 0.18f) else colors.primary.copy(alpha = 0f),
        animationSpec = tween(150),
        label = "sortBackground"
    )
    val tint by animateColorAsState(
        targetValue = if (active) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(150),
        label = "sortTint"
    )
    Box(
        Modifier.size(36.dp).clip(CircleShape).background(background).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(SortIcon, contentDescription = "Sort playlists", tint = tint, modifier = Modifier.size(20.dp))
    }
}
