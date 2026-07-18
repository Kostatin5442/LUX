package com.iot.lux.ui.discovery

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.iot.lux.databinding.ItemLampBinding

class LampAdapter(
    private val lamps: List<LampDiscoveryFragment.LampDevice>,
    private val onItemClick: (LampDiscoveryFragment.LampDevice) -> Unit
) : RecyclerView.Adapter<LampAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemLampBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemLampBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val lamp = lamps[position]
        holder.binding.tvLampName.text = lamp.name
        holder.binding.tvLampIp.text = lamp.ip
        holder.itemView.setOnClickListener {
            onItemClick(lamp)
        }
    }

    override fun getItemCount(): Int = lamps.size
}