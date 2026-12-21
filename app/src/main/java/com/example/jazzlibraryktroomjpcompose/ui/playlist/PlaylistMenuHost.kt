@file:OptIn(ExperimentalFoundationApi::class)

package com.example.jazzlibraryktroomjpcompose.ui.playlist

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.jazzlibraryktroomjpcompose.domain.models.PlaylistSummary
import com.example.jazzlibraryktroomjpcompose.domain.repository.PlaylistRepository
import com.example.jazzlibraryktroomjpcompose.ui.main.openSystemCastSettings
import kotlinx.coroutines.delay
import kotlin.math.roundToInt



// ───────────────────────────── sizes ─────────────────────────────

private val WidthNarrow = 176.dp   // first-state menus
private val WidthMedium = 208.dp   // "Add to other playlist / Remove from playlist"
private val WidthWide = 250.dp     // choose playlist, name, confirmations, dropdown
private val ScreenMargin = 8.dp
private val ModalMaxHeight = 260.dp
internal val ListMaxHeight = 168.dp
internal val RowMinHeight = 44.dp

/**
 * Where the modal's top-right corner goes, in ROOT coordinates (px).
 * Set `anchor.offset` right before calling the ViewModel's open function.
 */
@Stable
class MenuAnchor {
    var offset: Offset by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberMenuAnchor(): MenuAnchor = remember { MenuAnchor() }

/**
 * The morphing context menu. Put ONE instance at the end of MainScreen's root Box with the highest zIndex.
 *
 *  - no scrim; fades in and out; sharp (rectangular) corners
 *  - every page change animates size, and the TOP-RIGHT corner stays where it is (others grow/shrink)
 *  - it always opens fully on screen (the widest page is reserved when choosing the anchor)
 *  - any press outside closes it; system Back goes one page back, and closes on the first page
 *
 * It is the ONLY collector of viewModel.events (a Channel: a second collector would steal events).
 */
@Composable
fun PlaylistMenuHost(
    viewModel: PlaylistViewModel,
    anchor: MenuAnchor,
    onShareVideo: (videoKey: String) -> Unit,
    onBrowseVideo: (videoKey: String) -> Unit,
    onReportVideo: (videoKey: String) -> Unit = {},
    onMessage: (String) -> Unit,
    onOpenPlaylistTab: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val stack by viewModel.menuStack.collectAsState()
    val tabState by viewModel.uiState.collectAsState()

    val videoPlaylistsMap by viewModel.videoPlaylistsMap.collectAsState()

    var flashKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is PlaylistEvent.NameRejected -> flashKey++
                PlaylistEvent.NavigateToPlaylistTab -> onOpenPlaylistTab()
                else -> playlistEventMessage(event)?.let(onMessage)
            }
        }
    }

    // Keep the last stack so the fade-out still has content to draw after the stack became empty.
    var lastStack by remember { mutableStateOf(stack) }
    SideEffect { if (stack.isNotEmpty()) lastStack = stack }
    val displayStack = if (stack.isNotEmpty()) stack else lastStack
    val visible = stack.isNotEmpty()

    BackHandler(enabled = visible) { viewModel.menuBack() }

    val density = LocalDensity.current
    var containerOffset by remember { mutableStateOf(Offset.Zero) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .imePadding() // keyboard for the name page: the container shrinks and the modal moves up
            .onGloballyPositioned { containerOffset = it.positionInRoot() }
    ) {
        val wide = minOf(WidthWide, maxWidth - ScreenMargin * 2)
        val marginPx = with(density) { ScreenMargin.roundToPx() }
        val widePx = with(density) { wide.roundToPx() }
        val maxHeightPx = with(density) { ModalMaxHeight.roundToPx() }

        val anchorX = (anchor.offset.x - containerOffset.x).roundToInt()
        val anchorY = (anchor.offset.y - containerOffset.y).roundToInt()
        val rightEdge = anchorX.coerceIn(
            widePx + marginPx,
            (constraints.maxWidth - marginPx).coerceAtLeast(widePx + marginPx)
        )
        val topTarget = anchorY.coerceIn(
            marginPx,
            (constraints.maxHeight - marginPx - maxHeightPx).coerceAtLeast(marginPx)
        )

        // Outside press = close. Exists only while open, and swallows the press so nothing underneath reacts.
        if (visible) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures(onPress = { viewModel.dismissMenu() }) }
            )
        }

        // A fresh key per open: the top offset starts at its target instead of sliding from an old position.
        val openId = remember(visible) { Any() }
        key(openId) {
            val top by animateIntAsState(topTarget, tween(200), label = "menuTop")
            val page = displayStack.lastOrNull()

            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150))
            ) {
                if (page != null) {
                    Box(Modifier.anchoredTopEnd(rightEdge, top)) {
                        Surface(
                            shape = RectangleShape,
                            tonalElevation = 6.dp,
                            shadowElevation = 8.dp,
                            // Taps on non-interactive parts of the modal must not reach the "outside" layer.
                            modifier = Modifier.pointerInput(Unit) { detectTapGestures { } }
                        ) {
                            AnimatedContent(
                                targetState = page,
                                transitionSpec = {
                                    (fadeIn(tween(130, delayMillis = 90)) togetherWith fadeOut(tween(90)))
                                        .using(SizeTransform(clip = true) { _, _ -> tween(240) })
                                },
                                contentAlignment = Alignment.TopEnd,
                                label = "menuPage"
                            ) { current ->
                                MenuPageContent(
                                    page = current,
                                    state = tabState,
                                    videoPlaylistsMap = videoPlaylistsMap,
                                    wide = wide,
                                    flashKey = flashKey,
                                    viewModel = viewModel,
                                    onShareVideo = onShareVideo,
                                    onBrowseVideo = onBrowseVideo,
                                    onReportVideo = onReportVideo,
                                    onMessage = onMessage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Places the child so its top-right corner sits at (rightEdge, top); the child may change size freely. */
private fun Modifier.anchoredTopEnd(rightEdge: Int, top: Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(rightEdge - placeable.width, top)
    }
}

/** User-facing texts of one-shot events. Move them to strings.xml when you localise. */
fun playlistEventMessage(event: PlaylistEvent): String? = when (event) {
    is PlaylistEvent.VideoAdded -> "Added to ${event.playlistName}"
    is PlaylistEvent.VideoAlreadyInPlaylist -> "Already in ${event.playlistName}"
    is PlaylistEvent.VideoRemoved -> "Removed from ${event.playlistName}"
    PlaylistEvent.PlaylistDeleted -> "Playlist deleted"
    is PlaylistEvent.NameRejected -> null // shown as the red flash on the text field, not as a message
    PlaylistEvent.NavigateToPlaylistTab -> null
}

// ───────────────────────────── pages ─────────────────────────────

@Composable
private fun MenuPageContent(
    page: MenuPage,
    state: PlaylistTabState,
    wide: Dp,
    flashKey: Int,
    videoPlaylistsMap: Map<String, List<PlaylistSummary>>,
    viewModel: PlaylistViewModel,
    onShareVideo: (String) -> Unit,
    onBrowseVideo: (String) -> Unit,
    onReportVideo: (String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    when (page) {
        is MenuPage.VideoMenu -> ScrollableMenu(WidthNarrow) {
            MenuItem("Add to playlist", trailing = "›") { viewModel.onAddToPlaylist(page.videoKey) }
            MenuDivider()
            MenuItem("Share") { onShareVideo(page.videoKey); viewModel.dismissMenu() }
            MenuItem("Cast") {
                openSystemCastSettings(context)
                viewModel.dismissMenu()
            }
            MenuItem("Browse") { onBrowseVideo(page.videoKey); viewModel.dismissMenu() }
            // TODO: report video (no backend yet). Shows a message for now.
            MenuItem("Report video") { onMessage("Report video: TODO"); viewModel.dismissMenu() }
        }

        is MenuPage.PlaylistVideoMenu -> ScrollableMenu(WidthMedium) {
            MenuItem("Add to other playlist", trailing = "›") {
                viewModel.onAddToOtherPlaylist(page.videoKey, page.playlistId)
            }
            MenuDivider()
            MenuItem("Remove from playlist") { viewModel.onRemoveFromPlaylist(page.videoKey, page.playlistId) }
        }

        is MenuPage.RemoveFromPlaylistConfirm -> ConfirmPage(
            message = "Are you sure you want to remove it from the playlist?",
            confirmLabel = "Remove",
            width = wide,
            onCancel = viewModel::menuBack,
            onConfirm = { viewModel.onRemoveConfirmed(page.videoKey, page.playlistId) }
        )

        is MenuPage.ChoosePlaylist -> ChoosePage(
            page = page,
            playlists = state.playlistsCustomOrder,
            width = wide,
            onBack = viewModel::menuBack,
            onNew = viewModel::onNewPlaylistFromChooser,
            onChosen = { id -> viewModel.onPlaylistChosen(id, page.videoKey) },
            onLongPress = viewModel::onPlaylistLongPressed
        )

        // Defined in the playlist tab file (part 4): it also owns the drag-to-reorder list.
        MenuPage.PlaylistDropdown -> PlaylistDropdownPage(
            state = state,
            width = wide,
            onSortClick = viewModel::onSortClicked,
            onSelect = viewModel::onPlaylistSelected,
            onLongPress = viewModel::onPlaylistLongPressed,
            onReorder = viewModel::onPlaylistsReordered
        )

        is MenuPage.PlaylistActions -> {
            val playlistName = state.playlistsCustomOrder
                .firstOrNull { it.id == page.playlistId }?.name
                .orEmpty()

            ScrollableMenu(WidthNarrow) {
                MenuHeader(
                    title = playlistName,
                    onBack = if (page.showBack) viewModel::menuBack else null,
                    leading = {
                        Icon(
                            PlaylistIcon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )
                MenuDivider()
                MenuItem("Rename") { viewModel.onRenameClicked(page.playlistId) }
                MenuDivider()
                MenuItem("Delete") { viewModel.onDeleteClicked(page.playlistId) }
            }
        }

        is MenuPage.DeletePlaylistConfirm -> ConfirmPage(
            message = "Are you sure you want to delete?",
            confirmLabel = "Delete",
            width = wide,
            onCancel = viewModel::menuBack,
            onConfirm = { viewModel.onDeleteConfirmed(page.playlistId) }
        )

        is MenuPage.NamePlaylist -> NamePage(
            page = page,
            width = wide,
            flashKey = flashKey,
            onBack = viewModel::menuBack,
            onDone = { text -> viewModel.onNameSubmitted(page, text) }
        )

        is MenuPage.VideoPlaylists -> VideoPlaylistsPage(
            playlists = videoPlaylistsMap[page.videoKey] ?: emptyList(),
            width = wide,
            onBack = viewModel::menuBack,
            onSelect = { viewModel.onPlaylistSelectedFromVideoModal(it) },
            onLongPress = viewModel::onPlaylistLongPressed
        )
    }
}

/** Simple list page. Scrollable when the screen is too short, like the first state in the spec. */
@Composable
private fun ScrollableMenu(width: Dp, content: @Composable () -> Unit) {
    Column(
        Modifier
            .width(width)
            .heightIn(max = ModalMaxHeight)
            .verticalScroll(rememberScrollState())
    ) { content() }
}

@Composable
private fun VideoPlaylistsPage(
    playlists: List<PlaylistSummary>,
    width: Dp,
    onBack: () -> Unit,
    onSelect: (Long) -> Unit,
    onLongPress: (Long) -> Unit
) {
    Column(Modifier.width(width)) {
        MenuHeader(title = "In playlists", onBack = null)
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (playlists.isEmpty()) {
            EmptyText("Not in any playlist")
        } else {
            LazyColumn(Modifier.heightIn(max = ListMaxHeight)) {
                items(playlists, key = { it.id }) { playlist ->
                    PlaylistRow(
                        name = playlist.name,
                        onClick = { onSelect(playlist.id) },
                        onLongClick = { onLongPress(playlist.id) },
                        trailing = playlist.videoCount.toString()
                    )
                }
            }
        }
    }
}

@Composable
private fun ChoosePage(
    page: MenuPage.ChoosePlaylist,
    playlists: List<PlaylistSummary>,
    width: Dp,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onChosen: (Long) -> Unit,
    onLongPress: (Long) -> Unit
) {
    // Alphabetical, as specified. Playlists are small in number; sorting on each recomposition is cheap,
    // but remember() keeps it stable while a long press animates.
    val list = remember(playlists, page.excludePlaylistId) {
        playlists
            .filter { it.id != page.excludePlaylistId }
            .sortedBy { it.name.lowercase() }
    }
    Column(Modifier.width(width)) {
        MenuHeader(title = "Choose playlist", onBack = onBack) {
            HeaderAction(onClick = onNew) {
                Icon(Icons.Default.Add, contentDescription = "New playlist", tint = MaterialTheme.colorScheme.primary)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (list.isEmpty()) {
            val text = if (page.excludePlaylistId != null && playlists.isNotEmpty()) "No other playlists yet"
            else "There are no playlists yet"
            EmptyText(text)
        } else {
            LazyColumn(Modifier.heightIn(max = ListMaxHeight)) {
                items(list, key = { it.id }) { playlist ->
                    PlaylistRow(
                        name = playlist.name,
                        onClick = { onChosen(playlist.id) },
                        onLongClick = { onLongPress(playlist.id) },
                        trailing = playlist.videoCount.toString()
                    )
                }
            }
        }
    }
}

@Composable
private fun NamePage(
    page: MenuPage.NamePlaylist,
    width: Dp,
    flashKey: Int,
    onBack: () -> Unit,
    onDone: (String) -> Unit
) {
    var text by rememberSaveable(page, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(page.initialName, TextRange(page.initialName.length)))
    }

    // Red flash on an invalid name: fade in, hold, fade out. Ignores flashes that happened before this page existed.
    val firstFlashKey = remember { flashKey }
    val flash = remember { Animatable(0f) }
    LaunchedEffect(flashKey) {
        if (flashKey != firstFlashKey) {
            flash.animateTo(1f, tween(180))
            delay(220)
            flash.animateTo(0f, tween(400))
        }
    }

    val colors = MaterialTheme.colorScheme
    val textColor = lerp(colors.onSurface, colors.error, flash.value)
    val hintColor = lerp(colors.onSurfaceVariant, colors.error, flash.value)
    val lineColor = lerp(colors.outline, colors.error, flash.value)

    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Column(Modifier.width(width)) {
        MenuHeader(
            title = if (page.mode is NameMode.Rename) "Rename playlist" else "Name your playlist",
            onBack = onBack
        ) {
            TextButton(onClick = { onDone(text.text) }) { Text("Done") } // primary colour by default
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            BasicTextField(
                value = text,
                onValueChange = { text = it.copy(text = it.text.take(PlaylistRepository.MAX_NAME_LENGTH)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = textColor),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onDone(text.text) }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                decorationBox = { inner ->
                    Box(Modifier.padding(vertical = 6.dp)) {
                        if (text.text.isEmpty()) {
                            Text("Playlist name", style = MaterialTheme.typography.bodyLarge, color = hintColor)
                        }
                        inner()
                    }
                }
            )
            Box(Modifier.fillMaxWidth().height(1.5.dp).background(lineColor))
        }
    }
}

@Composable
private fun ConfirmPage(
    message: String,
    confirmLabel: String,
    width: Dp,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    Column(Modifier.width(width)) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
        )
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onCancel) { Text("Cancel") }
            TextButton(onClick = onConfirm) { Text(confirmLabel) }
        }
    }
}

// ───────────────────────── shared building blocks ─────────────────────────

@Composable
internal fun MenuItem(
    text: String,
    trailing: String? = null,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun MenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 3.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

/** Header row: optional back arrow, title, trailing actions. */
@Composable
internal fun MenuHeader(
    title: String,
    onBack: (() -> Unit)?,
    leading: (@Composable () -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .padding(start = if (onBack != null) 6.dp else 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            HeaderAction(onClick = onBack) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        if (leading != null) {
            leading()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 6.dp)
        )
        trailing()
    }
}

@Composable
internal fun HeaderAction(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(40.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

/** Playlist item: playlist icon, name, optional trailing text (video count). */
@Composable
internal fun PlaylistRow(
    name: String,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    trailing: String? = null,
    selected: Boolean = false,
    leading: @Composable () -> Unit = {
        Icon(PlaylistIcon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
    },
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = RowMinHeight)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leading()
        Spacer(Modifier.width(12.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Unspecified,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
internal fun EmptyText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 20.dp)
    )
}
