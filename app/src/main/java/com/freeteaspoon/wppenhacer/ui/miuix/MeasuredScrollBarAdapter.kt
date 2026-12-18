@file:OptIn(top.yukonga.miuix.kmp.interfaces.ExperimentalScrollBarApi::class)

package com.freeteaspoon.wppenhacer.ui.miuix

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import top.yukonga.miuix.kmp.basic.ScrollBarAdapter
import kotlin.math.abs

/**
 * Scrollbar adapter for [LazyListState] that caches each measured item's height by key
 * instead of relying on Compose's visible-items-only average. Prevents the scrollbar thumb
 * from jumping, reversing, or resizing as items of different heights enter and leave the viewport.
 */
@Composable
internal fun rememberMeasuredScrollBarAdapter(
    listState: LazyListState,
    reverseLayout: Boolean = false,
): ScrollBarAdapter = remember(listState, reverseLayout) {
    MeasuredLazyListScrollBarAdapter(listState, reverseLayout)
}

private data class MeasuredItemSnapshot(
    val index: Int,
    val key: Any,
    val size: Int,
)

private data class MeasuredListSnapshot(
    val totalItemsCount: Int,
    val firstVisibleItemIndex: Int,
    val firstVisibleItemScrollOffset: Int,
    val viewportSize: Int,
    val beforeContentPadding: Int,
    val afterContentPadding: Int,
    val mainAxisItemSpacing: Int,
    val reverseLayout: Boolean,
    val visibleItems: List<MeasuredItemSnapshot>,
)

private data class ListScrollTarget(
    val index: Int,
    val scrollOffset: Int,
)

private class MeasuredListScrollMetrics {
    private val sizeByKey = HashMap<Any, Int>()
    private val keyByIndex = HashMap<Int, Any>()
    private var lastTotalItemsCount = -1
    private var cachedFallback = 0
    private var fallbackDirty = true
    private var cachedVisibleFallback = false

    fun viewportSize(snapshot: MeasuredListSnapshot): Double =
        snapshot.viewportSize.toDouble().coerceAtLeast(0.0)

    fun contentSize(snapshot: MeasuredListSnapshot): Double {
        if (snapshot.totalItemsCount <= 0 || snapshot.visibleItems.isEmpty()) return 0.0
        val fallback = syncAndFallbackSize(snapshot)
        return computeTotalSize(snapshot, fallback)
    }

    fun scrollOffset(snapshot: MeasuredListSnapshot): Double {
        if (snapshot.totalItemsCount <= 0 || snapshot.visibleItems.isEmpty()) return 0.0
        val fallback = syncAndFallbackSize(snapshot)
        val viewport = viewportSize(snapshot)
        val total = computeTotalSize(snapshot, fallback)
        val max = (total - viewport).coerceAtLeast(0.0)
        if (max <= 0.0) return 0.0

        val spacing = snapshot.mainAxisItemSpacing
        val firstIndex = snapshot.firstVisibleItemIndex.coerceIn(0, snapshot.totalItemsCount - 1)
        var beforeFirst = 0.0
        for (i in 0 until firstIndex) {
            beforeFirst += estimatedSizeAt(i, fallback) + spacing
        }
        val logical = (beforeFirst + snapshot.firstVisibleItemScrollOffset.coerceAtLeast(0))
            .coerceIn(0.0, max)
        return if (snapshot.reverseLayout) (max - logical).coerceIn(0.0, max) else logical
    }

    fun resolveTarget(snapshot: MeasuredListSnapshot, visualTargetOffset: Double): ListScrollTarget {
        val totalItems = snapshot.totalItemsCount
        if (totalItems <= 0 || snapshot.visibleItems.isEmpty()) return ListScrollTarget(0, 0)
        val fallback = syncAndFallbackSize(snapshot)
        val total = computeTotalSize(snapshot, fallback)
        val max = (total - viewportSize(snapshot)).coerceAtLeast(0.0)
        if (max <= 0.0) return ListScrollTarget(0, 0)

        val clampedVisual = visualTargetOffset.coerceIn(0.0, max)
        val logicalTarget = if (snapshot.reverseLayout) max - clampedVisual else clampedVisual
        val spacing = snapshot.mainAxisItemSpacing

        var accumulated = 0.0
        for (i in 0 until totalItems) {
            val size = estimatedSizeAt(i, fallback)
            val span = size + if (i < totalItems - 1) spacing else 0
            if (logicalTarget < accumulated + span || i == totalItems - 1) {
                val itemOffset = (logicalTarget - accumulated).toInt().coerceIn(0, size.coerceAtLeast(0))
                return ListScrollTarget(index = i, scrollOffset = itemOffset)
            }
            accumulated += span
        }
        return ListScrollTarget(totalItems - 1, 0)
    }

    private fun syncAndFallbackSize(snapshot: MeasuredListSnapshot): Int {
        if (snapshot.totalItemsCount != lastTotalItemsCount) {
            keyByIndex.clear()
            lastTotalItemsCount = snapshot.totalItemsCount
            fallbackDirty = true
        } else {
            var shifted = false
            for (item in snapshot.visibleItems) {
                val previousKey = keyByIndex[item.index]
                if (previousKey != null && previousKey != item.key) {
                    shifted = true
                    break
                }
            }
            if (shifted) {
                keyByIndex.clear()
                fallbackDirty = true
            }
        }

        for (item in snapshot.visibleItems) {
            val prevKey = keyByIndex.put(item.index, item.key)
            val prevSize = sizeByKey.put(item.key, item.size)
            if (prevKey != item.key || prevSize != item.size) {
                fallbackDirty = true
            }
        }

        if (sizeByKey.size > MAX_CACHED_KEYS) {
            val activeKeys = keyByIndex.values.toHashSet()
            sizeByKey.keys.retainAll(activeKeys)
            fallbackDirty = true
        }

        if (!fallbackDirty && !cachedVisibleFallback) {
            return cachedFallback
        }

        val knownSizes = ArrayList<Int>(keyByIndex.size.coerceAtLeast(snapshot.visibleItems.size))
        for ((index, key) in keyByIndex) {
            if (index in 0 until snapshot.totalItemsCount) {
                val size = sizeByKey[key]
                if (size != null && size > 0) knownSizes.add(size)
            }
        }
        var usedVisibleFallback = false
        if (knownSizes.isEmpty()) {
            usedVisibleFallback = true
            for (item in snapshot.visibleItems) {
                if (item.size > 0) knownSizes.add(item.size)
            }
        }
        val fallback = when {
            knownSizes.isEmpty() -> 0
            knownSizes.size < 3 -> (knownSizes.sum().toDouble() / knownSizes.size).toInt().coerceAtLeast(1)
            else -> {
                knownSizes.sort()
                knownSizes[knownSizes.size / 2]
            }
        }
        cachedFallback = fallback
        cachedVisibleFallback = usedVisibleFallback
        fallbackDirty = false
        return fallback
    }

    private fun estimatedSizeAt(index: Int, fallback: Int): Int {
        val key = keyByIndex[index]
        return if (key != null) sizeByKey[key] ?: fallback else fallback
    }

    private fun computeTotalSize(snapshot: MeasuredListSnapshot, fallback: Int): Double {
        val totalItems = snapshot.totalItemsCount
        var total = snapshot.beforeContentPadding.toDouble() + snapshot.afterContentPadding.toDouble()
        for (i in 0 until totalItems) {
            total += estimatedSizeAt(i, fallback)
        }
        total += snapshot.mainAxisItemSpacing.toDouble() * (totalItems - 1).coerceAtLeast(0)
        return total.coerceAtLeast(0.0)
    }

    private companion object {
        private const val MAX_CACHED_KEYS = 4096
    }
}

private class MeasuredLazyListScrollBarAdapter(
    private val listState: LazyListState,
    private val reverseLayout: Boolean,
) : ScrollBarAdapter {
    private val metrics = MeasuredListScrollMetrics()
    private var cachedLayoutInfo: LazyListLayoutInfo? = null
    private var cachedFirstIndex = -1
    private var cachedFirstOffset = -1
    private var cachedSnapshot: MeasuredListSnapshot? = null
    private var cachedViewportSize = 0.0
    private var cachedContentSize = 0.0
    private var cachedScrollOffset = 0.0

    private fun ensureFrameCache(): MeasuredListSnapshot {
        val info: LazyListLayoutInfo = listState.layoutInfo
        val firstIndex = listState.firstVisibleItemIndex
        val firstOffset = listState.firstVisibleItemScrollOffset
        val existing = cachedSnapshot
        if (existing != null &&
            cachedLayoutInfo === info &&
            cachedFirstIndex == firstIndex &&
            cachedFirstOffset == firstOffset
        ) {
            return existing
        }
        val visible = info.visibleItemsInfo
        val items = ArrayList<MeasuredItemSnapshot>(visible.size)
        for (i in visible.indices) {
            val item = visible[i]
            items.add(MeasuredItemSnapshot(index = item.index, key = item.key, size = item.size))
        }
        val current = MeasuredListSnapshot(
            totalItemsCount = info.totalItemsCount,
            firstVisibleItemIndex = firstIndex,
            firstVisibleItemScrollOffset = firstOffset,
            viewportSize = (info.viewportEndOffset - info.viewportStartOffset).coerceAtLeast(0),
            beforeContentPadding = info.beforeContentPadding,
            afterContentPadding = info.afterContentPadding,
            mainAxisItemSpacing = info.mainAxisItemSpacing,
            reverseLayout = info.reverseLayout || reverseLayout,
            visibleItems = items,
        )
        cachedLayoutInfo = info
        cachedFirstIndex = firstIndex
        cachedFirstOffset = firstOffset
        cachedSnapshot = current
        cachedViewportSize = metrics.viewportSize(current)
        cachedContentSize = metrics.contentSize(current)
        cachedScrollOffset = metrics.scrollOffset(current)
        return current
    }

    override val viewportSize: Double
        get() {
            ensureFrameCache()
            return cachedViewportSize
        }

    override val contentSize: Double
        get() {
            ensureFrameCache()
            return cachedContentSize
        }

    override val scrollOffset: Double
        get() {
            ensureFrameCache()
            return cachedScrollOffset
        }

    override suspend fun scrollTo(scrollOffset: Double) {
        val current = ensureFrameCache()
        val viewport = cachedViewportSize
        val total = cachedContentSize
        val max = (total - viewport).coerceAtLeast(0.0)
        if (max <= 0.0) return

        val clampedTarget = scrollOffset.coerceIn(0.0, max)
        val visualDelta = clampedTarget - cachedScrollOffset
        val logicalDelta = if (current.reverseLayout) -visualDelta else visualDelta
        if (abs(logicalDelta) <= viewport) {
            listState.scrollBy(logicalDelta.toFloat())
            return
        }
        val target = metrics.resolveTarget(current, clampedTarget)
        listState.scrollToItem(target.index, target.scrollOffset)
    }
}
