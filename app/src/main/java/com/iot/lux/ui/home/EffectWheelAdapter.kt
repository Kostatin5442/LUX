package com.iot.lux.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.iot.lux.R

class EffectWheelAdapter(
    private val effects: List<String>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<EffectWheelAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvEffectName: TextView = itemView.findViewById(R.id.tvEffectName)
        val cardContainer: CardView = itemView.findViewById(R.id.cardEffectContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_effect_wheel, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.tvEffectName.text = effects[position]
        holder.itemView.setOnClickListener {
            onItemClick(effects[position])
        }
    }

    override fun getItemCount(): Int = effects.size
}