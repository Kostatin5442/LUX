package com.iot.lux.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.slider.Slider
import com.iot.lux.R

class EffectCarouselAdapter(
    private val effects: List<String>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<EffectCarouselAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val clickableArea: LinearLayout = itemView.findViewById(R.id.clickableArea)
        val tvEffectName: TextView = itemView.findViewById(R.id.tvEffectName)
        val sliderSpeed: Slider = itemView.findViewById(R.id.sliderSpeed)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_effect_carousel, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val effectName = effects[position]
        holder.tvEffectName.text = effectName

        // ✅ Обробник натискання ТІЛЬКИ на clickableArea (іконка + назва)
        holder.clickableArea.setOnClickListener {
            onItemClick(effectName)
        }

        // ✅ Слайдер має свій окремий обробник (не впливає на вибір ефекту)
        holder.sliderSpeed.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                // Тут можна відправляти команду зміни швидкості
                // наприклад: sendSpeedCommand(effectName, value.toInt())
                println("Швидкість для $effectName: $value")
            }
        }
    }

    override fun getItemCount(): Int = effects.size
}