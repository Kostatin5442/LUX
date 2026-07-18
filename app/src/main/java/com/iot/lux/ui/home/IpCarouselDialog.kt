package com.iot.lux.ui.home

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.iot.lux.R
import kotlin.math.abs

class IpCarouselDialog : DialogFragment(R.layout.dialog_ip_carousel) {

    private var ipList: List<String> = emptyList()
    private var onIpSelected: ((String) -> Unit)? = null

    fun setIpList(list: List<String>) {
        ipList = list
    }

    fun setOnIpSelectedListener(listener: (String) -> Unit) {
        onIpSelected = listener
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val rvCarousel = view.findViewById<RecyclerView>(R.id.rvIpCarousel)
        val fabClose = view.findViewById<FloatingActionButton>(R.id.fabCloseIp)

        val layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        rvCarousel.layoutManager = layoutManager

        val snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(rvCarousel)

        rvCarousel.adapter = IpCarouselAdapter(ipList) { selectedIp ->
            onIpSelected?.invoke(selectedIp)
            dismiss()
        }

        rvCarousel.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                apply3DEffect(recyclerView)
            }
        })

        rvCarousel.post { apply3DEffect(rvCarousel) }

        fabClose.setOnClickListener { dismiss() }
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