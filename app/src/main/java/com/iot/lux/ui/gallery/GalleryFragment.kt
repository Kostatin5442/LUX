package com.iot.lux.ui.gallery

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import com.iot.lux.databinding.FragmentGalleryBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

data class Effect(
    val id: Int,
    val name: String,
    val endpoint: String,
    val previewIcon: Int
)

class GalleryFragment : Fragment() {

    private var _binding: FragmentGalleryBinding? = null
    private val binding get() = _binding!!

    private val effects = listOf(
        Effect(1, "Радуга", GiveURL_WS2812B.RAINBOW, R.drawable.rainbow),
        Effect(2, "Вогонь", GiveURL_WS2812B.FIRE, R.drawable.fire),
        Effect(3, "Блимання", GiveURL_WS2812B.FLASHING, R.drawable.ic_flashing),
        Effect(4, "Зоряне поле", GiveURL_WS2812B.STARFIELD, R.drawable.ic_starfield),
        Effect(5, "Хвилі кольорів", GiveURL_WS2812B.COLOR_WAVES, R.drawable.ic_color_waves),
        Effect(6, "Метеор", GiveURL_WS2812B.METEOR, R.drawable.ic_meteor),
        Effect(7, "Рябіння", GiveURL_WS2812B.RIPPLE, R.drawable.ic_ripple),
        Effect(8, "Матриця", GiveURL_WS2812B.MATRIX_RAIN, R.drawable.ic_matrix),
        Effect(9, "Сяйво", GiveURL_WS2812B.AURORA, R.drawable.ic_aurora),
        Effect(10, "Галактика", GiveURL_WS2812B.GALAXY, R.drawable.ic_galaxy),
        Effect(11, "Тунель", GiveURL_WS2812B.TUNNEL, R.drawable.ic_tunnel),
        Effect(12, "Спіраль", GiveURL_WS2812B.SPIRAL, R.drawable.ic_spiral),
        Effect(13, "Туманність", GiveURL_WS2812B.NEBULA, R.drawable.ic_nebula),
        Effect(14, "Іскри", GiveURL_WS2812B.SPARKLES, R.drawable.ic_sparkles),
        Effect(255, "Вимкнути", GiveURL_WS2812B.OFF, R.drawable.ic_off)
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGalleryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Налаштування RecyclerView
        binding.recyclerViewEffects.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.recyclerViewEffects.adapter = EffectAdapter(effects) { effect ->
            applyEffect(effect)
        }

        // Повернення до головного екрану
        binding.btnBackToHome.setOnClickListener {
     //       parentFragmentManager.beginTransaction()
      //          .replace(R.id.fragment_home, com.iot.lux.ui.home.HomeFragment())
       //         .commit()
        }
    }

    private fun applyEffect(effect: Effect) {
        lifecycleScope.launch {
            try {
                val ip = GiveURL_WS2812B.CURRENT_IP
                val fullUrl = "http://$ip${effect.endpoint}"

                val result = withContext(Dispatchers.IO) {
                    val connection = URL(fullUrl).openConnection() as HttpURLConnection
                    connection.connectTimeout = 5000
                    connection.readTimeout = 5000
                    connection.requestMethod = "GET"
                    connection.connect()

                    val responseCode = connection.responseCode
                    val inputStream = if (responseCode in 200..299) {
                        connection.inputStream
                    } else {
                        connection.errorStream ?: connection.inputStream
                    }
                    val text = inputStream.bufferedReader().use { it.readText() }
                    connection.disconnect()
                    "HTTP $responseCode"
                }

                requireActivity().runOnUiThread {
                    Toast.makeText(
                        requireContext(),
                        "✅ ${effect.name} активовано",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(
                        requireContext(),
                        "❌ Помилка: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    // Адаптер для RecyclerView
    class EffectAdapter(
        private val effects: List<Effect>,
        private val onItemClick: (Effect) -> Unit
    ) : RecyclerView.Adapter<EffectAdapter.EffectViewHolder>() {

        class EffectViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val preview: ImageView = view.findViewById(R.id.ivPreview)
            val name: TextView = view.findViewById(R.id.tvEffectName)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EffectViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_effect, parent, false)
            return EffectViewHolder(view)
        }

        override fun onBindViewHolder(holder: EffectViewHolder, position: Int) {
            val effect = effects[position]
            holder.preview.setImageResource(effect.previewIcon)
            holder.name.text = effect.name

            holder.itemView.setOnClickListener {
                onItemClick(effect)
            }
        }

        override fun getItemCount() = effects.size
    }
}