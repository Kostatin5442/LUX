package com.iot.lux.ui.slideshow

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.iot.lux.R

class SlideshowFragment : Fragment(R.layout.fragment_slideshow) {

    private val viewModel: SlideshowViewModel by viewModels()
    private var selectedColor = "#FF0000" // Початковий колір — червоний

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Ініціалізація палітри
        setupColorPalette(view)

        // Створення сітки 16x16
        val gridCanvas = view.findViewById<GridLayout>(R.id.gridCanvas)
        createGrid(gridCanvas)
    }

    private fun setupColorPalette(view: View) {
        val colors = mapOf(
            R.id.colorRed to "#FF0000",
            R.id.colorGreen to "#00FF00",
            R.id.colorBlue to "#0000FF",
            R.id.colorWhite to "#FFFFFF",
            R.id.colorBlack to "#000000"
        )

        colors.forEach { (viewId, colorHex) ->
            view.findViewById<View>(viewId).setOnClickListener {
                selectedColor = colorHex
                // Опціонально: візуальна підказка, який колір вибрано
                view.findViewById<View>(viewId).alpha = 1.0f
                colors.keys.filter { it != viewId }.forEach { id ->
                    view.findViewById<View>(id).alpha = 0.5f
                }
            }
        }
    }

    private fun createGrid(gridLayout: GridLayout) {
        gridLayout.removeAllViews()
        val cellSize = resources.getDimensionPixelSize(R.dimen.grid_cell_size)

        for (row in 0 until 16) {
            for (col in 0 until 16) {
                val cell = View(requireContext()).apply {
                    layoutParams = GridLayout.LayoutParams().apply {
                        width = cellSize
                        height = cellSize
                        setMargins(1, 1, 1, 1)
                    }
                    setBackgroundColor(Color.parseColor("#222222")) // Темно-сірий фон клітинки
                    isClickable = true

                    setOnClickListener {
                        setBackgroundColor(Color.parseColor(selectedColor))
                        sendPixelToESP(row, col, selectedColor)
                    }
                }
                gridLayout.addView(cell)
            }
        }
    }

    private fun sendPixelToESP(row: Int, col: Int, colorHex: String) {
        // Формат: http://192.168.4.1/draw?x=5&y=10&color=FF0000
        // Видаляємо # з кольору
        val colorWithoutHash = colorHex.replace("#", "")
        val url = "http://192.168.31.27/ws2812/draw?x=$col&y=$row&color=$colorWithoutHash"

        viewModel.sendCommand(url) { result ->
            // Опціонально: показати результат у Log або Toast
            // Toast.makeText(requireContext(), "Надіслано: $result", Toast.LENGTH_SHORT).show()
        }
    }
}