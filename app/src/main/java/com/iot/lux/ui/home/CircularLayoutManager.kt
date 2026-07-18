package com.iot.lux.ui.home

import android.view.View
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class CircularLayoutManager(private val context: android.content.Context) : RecyclerView.LayoutManager() {

    private val recyclerView: RecyclerView? get() = this.recyclerView
    private var scrollOffset = 0f
    private val itemSpacing = 20f
    private val radius = 150f
    private val centerAngle = -90f // Починаємо зверху

    override fun generateDefaultLayoutParams(): RecyclerView.LayoutParams {
        return RecyclerView.LayoutParams(
            RecyclerView.LayoutParams.WRAP_CONTENT,
            RecyclerView.LayoutParams.WRAP_CONTENT
        )
    }

    override fun onLayoutChildren(recycler: RecyclerView.Recycler, state: RecyclerView.State) {
        detachAndScrapAttachedViews(recycler)

        val centerX = width / 2f
        val centerY = height / 2f

        for (i in 0 until itemCount) {
            val view = recycler.getViewForPosition(i)
            addView(view)
            measureChildWithMargins(view, 0, 0)

            val itemWidth = getDecoratedMeasuredWidth(view)
            val itemHeight = getDecoratedMeasuredHeight(view)

            // Обчислюємо позицію на колі
            val angle = centerAngle + (i * 30) // 30 градусів між елементами
            val rad = Math.toRadians(angle.toDouble())

            val x = centerX + (radius * cos(rad)).toFloat() - itemWidth / 2f
            val y = centerY + (radius * sin(rad)).toFloat() - itemHeight / 2f

            layoutDecoratedWithMargins(view, x.toInt(), y.toInt(),
                (x + itemWidth).toInt(), (y + itemHeight).toInt())

            // Масштабування та прозорість
            val distanceFromCenter = abs(i - itemCount / 2f)
            val scale = 1f - (distanceFromCenter * 0.1f)
            view.scaleX = scale
            view.scaleY = scale
            view.alpha = 1f - (distanceFromCenter * 0.2f)
        }
    }

    override fun canScrollHorizontally(): Boolean = false
    override fun canScrollVertically(): Boolean = true

    override fun scrollVerticallyBy(dy: Int, recycler: RecyclerView.Recycler, state: RecyclerView.State): Int {
        scrollOffset += dy
        requestLayout()
        return dy
    }
}