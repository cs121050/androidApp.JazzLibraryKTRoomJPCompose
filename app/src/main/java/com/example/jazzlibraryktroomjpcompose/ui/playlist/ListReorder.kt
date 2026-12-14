package com.example.jazzlibraryktroomjpcompose.ui.playlist

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Drag-to-reorder for a LazyColumn whose items have FIXED height.
 *
 * How it works:
 *  - [order] is what the list must display. While nothing is dragged it is simply the `keys` you pass in
 *    (the database order). While dragging it is a local copy that is re-ordered live.
 *  - The dragged item follows the finger through [dragOffset] (apply it as translationY).
 *    When its centre crosses a neighbour, the two swap in the local order and the offset is corrected,
 *    so the item never jumps under the finger. Neighbours animate with Modifier.animateItem().
 *  - On release the item settles into its slot, [onDrop] receives the final order, and the local copy is
 *    kept until the database emits that same order (so the list never flickers back to the old order).
 *  - The list auto-scrolls while the dragged item is near the top/bottom edge, even with the finger still.
 *
 * [firstItemIndex] = how many LazyColumn items come before the first draggable one (e.g. a header = 1).
 */
@Stable
class ListReorderState<K : Any>(
    private val listState: LazyListState,
    private val scope: CoroutineScope,
    private val firstItemIndex: Int,
    private val onDrop: (List<K>) -> Unit
) {
    internal var currentKeys: List<K> = emptyList()
    internal var enabled: Boolean = true

    private var localOrder by mutableStateOf<List<K>?>(null)
    private var awaiting by mutableStateOf<List<K>?>(null)
    private var settling = false
    private var scrollJob: Job? = null

    var draggingKey by mutableStateOf<K?>(null)
        private set
    var dragOffset by mutableFloatStateOf(0f)
        private set

    /** The order to display. */
    val order: List<K> get() = localOrder ?: currentKeys

    internal val isAwaiting: Boolean get() = awaiting != null

    /** Put this on the element that should start the drag (a thumbnail, a playlist icon...). */
    fun dragHandle(key: K): Modifier = Modifier.pointerInput(key, enabled) {
        if (!enabled) return@pointerInput
        detectDragGestures(
            onDragStart = { start(key) },
            onDrag = { change, amount ->
                change.consume()
                dragBy(amount.y)
            },
            onDragEnd = { end() },
            onDragCancel = { end() }
        )
    }

    private fun start(key: K) {
        if (!enabled || settling || draggingKey != null) return
        if (key !in order) return
        localOrder = order.toList()
        draggingKey = key
        dragOffset = 0f
        scrollJob?.cancel()
        scrollJob = scope.launch {
            while (isActive) {
                withFrameNanos { }
                autoScrollStep()
            }
        }
    }

    private fun dragBy(dy: Float) {
        val key = draggingKey ?: return
        dragOffset += dy
        val items = listState.layoutInfo.visibleItemsInfo
        val info = items.firstOrNull { it.key == key } ?: return
        val middle = info.offset + dragOffset + info.size / 2f
        val lastIndex = firstItemIndex + order.size - 1
        val target = items.firstOrNull {
            it.key != key &&
                it.index in firstItemIndex..lastIndex &&
                middle >= it.offset && middle <= it.offset + it.size
        } ?: return

        val current = localOrder?.toMutableList() ?: return
        val from = info.index - firstItemIndex
        val to = target.index - firstItemIndex
        if (from !in current.indices || to !in current.indices) return
        current.add(to, current.removeAt(from))
        localOrder = current
        // The dragged item's layout slot moved by (target.offset - info.offset): compensate, so it stays under the finger.
        dragOffset += info.offset - target.offset
    }

    private suspend fun autoScrollStep() {
        val key = draggingKey ?: return
        val layout = listState.layoutInfo
        val info = layout.visibleItemsInfo.firstOrNull { it.key == key } ?: return
        val top = info.offset + dragOffset
        val bottom = top + info.size
        val zone = info.size * 0.5f
        val delta = when {
            top < layout.viewportStartOffset + zone -> -MAX_SCROLL_PER_FRAME
            bottom > layout.viewportEndOffset - zone -> MAX_SCROLL_PER_FRAME
            else -> 0f
        }
        if (delta != 0f) {
            val consumed = listState.scrollBy(delta)
            dragOffset += consumed // the content moved under the finger, keep the item with the finger
        }
    }

    private fun end() {
        if (draggingKey == null || settling) return
        settling = true
        scrollJob?.cancel()
        scope.launch {
            animate(dragOffset, 0f, animationSpec = tween(140)) { value, _ -> dragOffset = value }
            val result = localOrder
            draggingKey = null
            dragOffset = 0f
            settling = false
            if (result != null && result != currentKeys) {
                awaiting = result
                onDrop(result)
            } else {
                localOrder = null
            }
        }
    }

    internal fun onKeysChanged(keys: List<K>) {
        if (awaiting != null && awaiting == keys) releaseOverride()
    }

    internal fun releaseOverride() {
        if (draggingKey != null) return
        localOrder = null
        awaiting = null
    }

    private companion object {
        const val MAX_SCROLL_PER_FRAME = 18f
    }
}

@Composable
fun <K : Any> rememberListReorderState(
    keys: List<K>,
    listState: LazyListState,
    firstItemIndex: Int = 0,
    enabled: Boolean = true,
    onDrop: (List<K>) -> Unit
): ListReorderState<K> {
    val scope = rememberCoroutineScope()
    val latestOnDrop = rememberUpdatedState(onDrop)
    val state = remember(listState, firstItemIndex) {
        ListReorderState(listState, scope, firstItemIndex) { latestOnDrop.value(it) }
    }
    state.currentKeys = keys
    state.enabled = enabled

    // The database confirmed our order: drop the local copy.
    LaunchedEffect(keys) { state.onKeysChanged(keys) }
    // Safety net: if the confirmation never arrives (write failed), go back to the database order.
    LaunchedEffect(state.isAwaiting) {
        if (state.isAwaiting) {
            delay(1500)
            state.releaseOverride()
        }
    }
    return state
}
