package com.iot.lux.ui.home

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI

class EffectWheelDialog : DialogFragment(R.layout.dialog_effect_wheel) {

    private var onEffectSelected: ((String) -> Unit)? = null

    fun setOnEffectSelectedListener(listener: (String) -> Unit) {
        onEffectSelected = listener
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvEffects = view.findViewById<RecyclerView>(R.id.rvEffects)
        val fabClose = view.findViewById<FloatingActionButton>(R.id.fabClose)

        rvEffects.layoutManager = LinearLayoutManager(requireContext())
        rvEffects.adapter = EffectWheelAdapter(GiveURL_WS2812B.EFFECT_NAMES) { effectName ->
            onEffectSelected?.invoke(effectName)
            dismiss()
        }

        // Застосовуємо ефект при скролі
        rvEffects.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                applyArcEffect(recyclerView)
            }
        })

        // Застосовуємо при першому відображенні
        rvEffects.post { applyArcEffect(rvEffects) }

        fabClose.setOnClickListener { dismiss() }
    }

    private fun applyArcEffect(recyclerView: RecyclerView) {
        val centerX = recyclerView.width / 2f
        val centerY = recyclerView.height / 2f
        val maxDistance = recyclerView.height / 2f

        for (i in 0 until recyclerView.childCount) {
            val child = recyclerView.getChildAt(i)
            val childCenterY = (child.top + child.bottom) / 2f
            val distanceFromCenter = kotlin.math.abs(childCenterY - centerY)
            val progress = (distanceFromCenter / maxDistance).coerceIn(0f, 1f)

            // 🎯 ДУГА: від лівого нижнього → центр праворуч → лівий верхній
            // Кут: від -90° (низ) через 0° (центр праворуч) до +90° (верх)
            val angle = (progress * 90f - 45f) // Від -45° до +45°
            val rad = Math.toRadians(angle.toDouble())

            // Радіус дуги
            val radius = recyclerView.width * 0.6f

            // X: зміщення вправо в центрі, вліво на краях
            val translationX = (radius * cos(rad)).toFloat() - (recyclerView.width * 0.3f)

            // Y: стандартне вертикальне розташування
            val translationY = 0f

            // Масштаб: найбільший в центрі, менший на краях
            val scale = 1f - (progress * 0.4f) // Від 1.0 до 0.6

            // Прозорість
            val alpha = 1f - (progress * 0.6f) // Від 1.0 до 0.4

            // Обертання для ефекту дуги
            val rotation = progress * 15f * if (childCenterY < centerY) -1f else 1f

            child.translationX = translationX
            child.translationY = translationY
            child.scaleX = scale
            child.scaleY = scale
            child.alpha = alpha
            child.rotation = rotation
            child.elevation = (1f - progress) * 20f

            // Підсвітка центрального елемента
            val cardContainer = child.findViewById<FrameLayout>(R.id.cardEffectContainer)
            if (progress < 0.15f) {
                cardContainer.scaleX = 1.05f
                cardContainer.scaleY = 1.05f
            } else {
                cardContainer.scaleX = 1f
                cardContainer.scaleY = 1f
            }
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