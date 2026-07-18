package com.iot.lux.ui.home

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import kotlin.math.abs

class EffectCarouselDialog : DialogFragment(R.layout.dialog_effect_carousel) {

    private var onEffectSelected: ((String) -> Unit)? = null
    private lateinit var rvCarousel: RecyclerView
    private lateinit var layoutManager: LinearLayoutManager

    fun setOnEffectSelectedListener(listener: (String) -> Unit) {
        onEffectSelected = listener
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        rvCarousel = view.findViewById(R.id.rvCarousel)
        val fabClose = view.findViewById<FloatingActionButton>(R.id.fabClose)

        layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvCarousel.layoutManager = layoutManager

        // Прив'язка до сторінок — після свайпу зупиняється рівно на картці
        val snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(rvCarousel)

        // Адаптер з обробником кліку
        rvCarousel.adapter = EffectCarouselAdapter(GiveURL_WS2812B.EFFECT_NAMES) { effectName ->
            // Перевіряємо, чи клікнули по центральній картці
            val centerPosition = getCenterItemPosition()
            val clickedPosition = GiveURL_WS2812B.EFFECT_NAMES.indexOf(effectName)

            if (clickedPosition == centerPosition) {
                // Якщо картка в центрі — вибираємо ефект
                onEffectSelected?.invoke(effectName)
                dismiss()
            } else {
                // Якщо ні — центруємо її
                rvCarousel.smoothScrollToPosition(clickedPosition)
            }
        }

        // 3D-ефект при прокрутці
        rvCarousel.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                apply3DEffect(recyclerView)
            }
        })

        rvCarousel.post { apply3DEffect(rvCarousel) }

        fabClose.setOnClickListener { dismiss() }
    }

    /**
     * Визначає позицію картки, яка зараз знаходиться в центрі екрана
     */
    private fun getCenterItemPosition(): Int {
        val snapView = rvCarousel.findChildViewUnder(
            rvCarousel.width / 2f,
            rvCarousel.height / 2f
        )
        return if (snapView != null) {
            rvCarousel.getChildAdapterPosition(snapView)
        } else {
            RecyclerView.NO_POSITION
        }
    }

    private fun apply3DEffect(recyclerView: RecyclerView) {
        val centerX = recyclerView.width / 2f

        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            val childCenterX = (child.left + child.right) / 2f
            val distanceFromCenter = abs(childCenterX - centerX)
            val maxDistance = recyclerView.width / 2f
            val progress = (distanceFromCenter / maxDistance).coerceIn(0f, 1f)

            val scale = 1f - (progress * 0.3f)
            val alpha = 1f - (progress * 0.6f)
            val rotationY = progress * 45f * if (childCenterX < centerX) 1f else -1f

            child.scaleX = scale
            child.scaleY = scale
            child.alpha = alpha
            child.rotationY = rotationY
            child.cameraDistance = 8000f
            child.elevation = (1f - progress) * 20f
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        dialog?.window?.setDimAmount(0.8f)
    }
}