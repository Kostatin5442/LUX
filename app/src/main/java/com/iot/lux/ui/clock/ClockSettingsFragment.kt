package com.iot.lux.ui.clock

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import com.iot.lux.databinding.FragmentClockSettingsBinding
import kotlinx.coroutines.*
import java.text.SimpleDateFormat
import java.util.*
import androidx.lifecycle.lifecycleScope
import androidx.appcompat.app.AlertDialog


class ClockSettingsFragment : Fragment() {

    private var _binding: FragmentClockSettingsBinding? = null
    private val binding get() = _binding!!
    private var previewJob: Job? = null
    private var timeColor = Color.GREEN
    private var dateColor = Color.YELLOW

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentClockSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Ініціалізація прев'ю матриці
        initMatrixPreview()

        // Обробник кольорів
        binding.cbSameColor.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked) {
                dateColor = timeColor
                updateColorPreview()
            }
        }

        binding.btnPickTimeColor.setOnClickListener {
            showColorPicker { color ->
                timeColor = color
                if (binding.cbSameColor.isChecked) dateColor = color
                updateColorPreview()
            }
        }

        binding.btnPickDateColor.setOnClickListener {
            if (!binding.cbSameColor.isChecked) {
                showColorPicker { color ->
                    dateColor = color
                    updateColorPreview()
                }
            }
        }

        // Швидкість анімації
        binding.seekAnimationSpeed.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                binding.tvSpeedValue.text = when {
                    progress < 30 -> "Повільна"
                    progress < 70 -> "Середня"
                    else -> "Швидка"
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        // Ширина рамки
        binding.seekBorderWidth.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                binding.tvBorderWidthValue.text = "${progress + 1}px"
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) = Unit
            override fun onStopTrackingTouch(seekBar: SeekBar) = Unit
        })

        // Збереження
        binding.btnSaveClock.setOnClickListener {
            saveClockSettings()
        }

        // Початок анімації прев'ю
        startPreviewAnimation()
    }

    private fun initMatrixPreview() {
        val gridSize = 16
        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val pixel = View(requireContext())
                pixel.layoutParams = GridLayout.LayoutParams().apply {
                    width = 12
                    height = 12
                    setMargins(1, 1, 1, 1)
                }
                pixel.setBackgroundColor(Color.BLACK)
                binding.matrixPreview.addView(pixel)
            }
        }
    }

    private fun startPreviewAnimation() {
        previewJob?.cancel()
        previewJob = lifecycleScope.launch {
            while (isActive) {
                updatePreview()
                delay(500) // Оновлення двічі на секунду
            }
        }
    }

    private fun updatePreview() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)

        // Проста візуалізація: "піксельний годинник" на 16×16
        val pixels = Array(16) { Array(16) { Color.BLACK } }

        // Малюємо години (верхня частина)
        val hourBar = (hour * 16) / 24
        for (x in 0 until hourBar) {
            for (y in 0..3) {
                pixels[y][x] = timeColor
            }
        }

        // Малюємо хвилини (середина)
        val minuteBar = (minute * 16) / 60
        for (x in 0 until minuteBar) {
            for (y in 5..8) {
                pixels[y][x] = timeColor
            }
        }

        // Малюємо секунди (нижня частина)
        val secondBar = (second * 16) / 60
        for (x in 0 until secondBar) {
            for (y in 10..13) {
                pixels[y][x] = Color.RED
            }
        }

        // Малюємо рамку
        val borderWidth = binding.seekBorderWidth.progress + 1
        for (b in 0 until borderWidth) {
            for (x in b until 16 - b) {
                pixels[b][x] = if (binding.cbAnimatedBorder.isChecked)
                    Color.HSVToColor(floatArrayOf((System.currentTimeMillis() / 50f) % 360f, 1f, 1f))
                else Color.WHITE
                pixels[15 - b][x] = pixels[b][x]
            }
            for (y in b until 16 - b) {
                pixels[y][b] = pixels[b][b]
                pixels[y][15 - b] = pixels[b][b]
            }
        }

        // Оновлюємо пікселі на екрані
        var index = 0
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val pixel = binding.matrixPreview.getChildAt(index) as View
                pixel.setBackgroundColor(pixels[y][x])
                index++
            }
        }
    }

    private fun updateColorPreview() {
        binding.colorPreviewTime.setBackgroundColor(timeColor)
        binding.colorPreviewDate.setBackgroundColor(dateColor)
    }

    private fun showColorPicker(onColorSelected: (Int) -> Unit) {
        val colors = arrayOf(
            "#FF0000", "#00FF00", "#0000FF", "#FFFF00",
            "#FF00FF", "#00FFFF", "#FFFFFF", "#FF8000"
        )
        val items = colors.map { it }.toTypedArray()

        AlertDialog.Builder(requireContext())
            .setTitle("Оберіть колір")
            .setItems(items) { _, which ->
                val color = Color.parseColor(colors[which])
                onColorSelected(color)
            }
            .show()
    }

    private fun saveClockSettings() {
        // Формуємо JSON для надсилання на лампу
        val settings = """
            {
                "auto_sync": ${binding.cbAutoSync.isChecked},
                "time_format": "${if (binding.rb24h.isChecked) "24h" else "12h"}",
                "date_format": "${binding.spDateFormat.selectedItem.toString()}",
                "display_order": "${binding.spDisplayOrder.selectedItemPosition}",
                "time_color": "${String.format("#%06X", 0xFFFFFF and timeColor)}",
                "date_color": "${String.format("#%06X", 0xFFFFFF and dateColor)}",
                "animation_speed": ${binding.seekAnimationSpeed.progress},
                "border_width": ${binding.seekBorderWidth.progress + 1},
                "animated_border": ${binding.cbAnimatedBorder.isChecked}
            }
        """.trimIndent()

        // Надсилаємо на лампу
        lifecycleScope.launch {
            try {
                val url = "http://${GiveURL_WS2812B.CURRENT_IP}/clock_settings"
                val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.write(settings.toByteArray())
                conn.connect()

                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "✅ Налаштування збережено", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "❌ Помилка: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        previewJob?.cancel()
        _binding = null
    }
}