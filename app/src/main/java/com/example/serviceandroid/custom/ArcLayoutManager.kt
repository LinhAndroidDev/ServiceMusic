package com.example.serviceandroid.custom

import android.content.Context
import android.graphics.PointF
import android.util.DisplayMetrics
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.sin

/**
 * Horizontal LayoutManager that places items on an arc (dome shape), with the
 * item at [centerPosition] in the middle of the RecyclerView.
 *
 * Every item occupies a fixed slot of [itemSlotDp]. Combined with an adapter
 * that reports a very large item count (see RadioAdapter) the list appears
 * to loop forever, and with a PagerSnapHelper it scrolls one item at a time.
 */
class ArcLayoutManager(
    context: Context,
    itemSlotDp: Float = 120f,
) : RecyclerView.LayoutManager(), RecyclerView.SmoothScroller.ScrollVectorProvider {

    private val density = context.resources.displayMetrics.density
    private val slotWidth = (itemSlotDp * density).roundToInt()

    /** Distance in px between item 0 being centered and the current scroll. */
    private var scrollOffset = 0
    private var pendingPosition = RecyclerView.NO_POSITION

    /** Adapter position whose slot is currently closest to the center. */
    val centerPosition: Int
        get() = if (itemCount == 0) RecyclerView.NO_POSITION
        else (scrollOffset.toFloat() / slotWidth).roundToInt().coerceIn(0, itemCount - 1)

    override fun generateDefaultLayoutParams(): RecyclerView.LayoutParams =
        RecyclerView.LayoutParams(WRAP_CONTENT, WRAP_CONTENT)

    override fun isAutoMeasureEnabled(): Boolean = true

    override fun canScrollHorizontally(): Boolean = true

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        if (itemCount == 0) {
            removeAndRecycleAllViews(recycler)
            scrollOffset = 0
            return
        }
        if (pendingPosition != RecyclerView.NO_POSITION) {
            scrollOffset = pendingPosition.coerceIn(0, itemCount - 1) * slotWidth
            pendingPosition = RecyclerView.NO_POSITION
        }
        scrollOffset = scrollOffset.coerceIn(0, maxOffset())
        fill(recycler)
    }

    override fun scrollHorizontallyBy(
        dx: Int,
        recycler: RecyclerView.Recycler,
        state: RecyclerView.State,
    ): Int {
        if (childCount == 0 || dx == 0) return 0
        val newOffset = (scrollOffset + dx).coerceIn(0, maxOffset())
        val consumed = newOffset - scrollOffset
        scrollOffset = newOffset
        fill(recycler)
        return consumed
    }

    override fun scrollToPosition(position: Int) {
        pendingPosition = position
        requestLayout()
    }

    override fun smoothScrollToPosition(
        recyclerView: RecyclerView,
        state: RecyclerView.State,
        position: Int,
    ) {
        val scroller = object : LinearSmoothScroller(recyclerView.context) {
            // Bring the target to the center rather than just "visible".
            override fun calculateDtToFit(
                viewStart: Int, viewEnd: Int, boxStart: Int, boxEnd: Int, snapPreference: Int,
            ): Int = (boxStart + (boxEnd - boxStart) / 2) - (viewStart + (viewEnd - viewStart) / 2)

            override fun calculateSpeedPerPixel(displayMetrics: DisplayMetrics): Float =
                MILLISECONDS_PER_INCH / displayMetrics.densityDpi
        }
        scroller.targetPosition = position
        startSmoothScroll(scroller)
    }

    override fun computeScrollVectorForPosition(targetPosition: Int): PointF? {
        if (childCount == 0) return null
        return PointF((targetPosition - centerPosition).toFloat().sign, 0f)
    }

    override fun computeHorizontalScrollOffset(state: RecyclerView.State): Int = scrollOffset
    override fun computeHorizontalScrollRange(state: RecyclerView.State): Int =
        maxOffset() + width
    override fun computeHorizontalScrollExtent(state: RecyclerView.State): Int = width

    private fun maxOffset(): Int = ((itemCount - 1).coerceAtLeast(0)) * slotWidth

    /** Lays out only the items whose slot intersects the visible width. */
    private fun fill(recycler: RecyclerView.Recycler) {
        detachAndScrapAttachedViews(recycler)
        val parentWidth = width
        if (parentWidth == 0) return

        val halfWidth = parentWidth / 2f
        val first = floor((scrollOffset - halfWidth) / slotWidth - 1).toInt()
            .coerceAtLeast(0)
        val last = ceil((scrollOffset + halfWidth) / slotWidth + 1).toInt()
            .coerceAtMost(itemCount - 1)

        for (position in first..last) {
            val view = recycler.getViewForPosition(position)
            addView(view)
            measureChildWithMargins(view, 0, 0)
            val childWidth = getDecoratedMeasuredWidth(view)
            val childHeight = getDecoratedMeasuredHeight(view)

            val centerX = halfWidth + position * slotWidth - scrollOffset
            val (top, alpha) = computeArc(centerX, childHeight.toFloat(), parentWidth)
            view.rotation = (alpha * (180 / PI)).toFloat() - 90f

            val left = (centerX - childWidth / 2f).roundToInt()
            layoutDecoratedWithMargins(view, left, top, left + childWidth, top + childHeight)
        }

        // Anything left in the scrap list is off-screen.
        recycler.scrapList.toList().forEach { recycler.recycleView(it.itemView) }
    }

    /** Returns the top offset on the arc and the angle used for rotation. */
    private fun computeArc(centerX: Float, h: Float, parentWidth: Int): Pair<Int, Double> {
        val s = parentWidth.toDouble() / 2
        val radius = (h * h + s * s) / (h * 2) + 300
        val xFraction = centerX.toDouble() / parentWidth
        val beta = acos(s / radius)
        val alpha = beta + xFraction * (PI - 2 * beta)
        val y = radius - radius * sin(alpha)
        return y.toInt() to alpha
    }

    private companion object {
        const val MILLISECONDS_PER_INCH = 60f
    }
}
