package com.iot.lux.ui.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.iot.lux.R

class IpCarouselAdapter(
    private val ipList: List<String>,
    private val onItemClick: (String) -> Unit
) : RecyclerView.Adapter<IpCarouselAdapter.ViewHolder>() {

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvIpAddress: TextView = itemView.findViewById(R.id.tvIpAddress)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ip_carousel, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.tvIpAddress.text = ipList[position]
        holder.itemView.setOnClickListener {
            onItemClick(ipList[position])
        }
    }

    override fun getItemCount(): Int = ipList.size
}