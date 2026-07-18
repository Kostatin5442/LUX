package com.iot.lux.ui.discovery

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import com.iot.lux.databinding.FragmentLampDiscoveryBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class LampDiscoveryFragment : Fragment() {

    private var _binding: FragmentLampDiscoveryBinding? = null
    private val binding get() = _binding!!

    private lateinit var nsdManager: NsdManager
    private lateinit var discoveryListener: NsdManager.DiscoveryListener
    private val discoveredLamps = mutableListOf<LampDevice>()
    private lateinit var lampAdapter: LampAdapter
    private var isDiscovering = false
    private var currentFilter = "all" // "all" або "active"

    data class LampDevice(
        val name: String,
        val ip: String,
        val port: Int = 80,
        val isAPMode: Boolean = false,
        val isActive: Boolean = false // ✅ Нове поле для фільтрації
    ) {
        val displayName: String
            get() = if (isAPMode) "$name (режим налаштування)" else "$name ($ip)"
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLampDiscoveryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        nsdManager = requireContext().getSystemService(Context.NSD_SERVICE) as NsdManager

        // ✅ Налаштовуємо RecyclerView з адаптером
        lampAdapter = LampAdapter(discoveredLamps) { lamp ->
            selectLamp(lamp)
        }
        binding.rvLamps.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLamps.adapter = lampAdapter

        // ✅ Обробники нових кнопок
        binding.btnFilterActive.setOnClickListener {
            currentFilter = "active"
            filterLamps()
            updateFilterButtons()
        }

        binding.btnFilterAll.setOnClickListener {
            currentFilter = "all"
            filterLamps()
            updateFilterButtons()
        }

        binding.btnSetupNewLamp.setOnClickListener {
            // ✅ Функція в розробці
            Toast.makeText(
                requireContext(),
                "🚧 Функція в розробці. Чекайте оновлень!",
                Toast.LENGTH_LONG
            ).show()
        }

        binding.btnClearList.setOnClickListener {
            showClearListConfirmation()
        }

        // ✅ Існуючі обробники
        binding.btnScanMdns.setOnClickListener {
            if (isDiscovering) return@setOnClickListener
            startMdnsDiscovery()
        }

        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }

        loadSavedLamps()
        updateFilterButtons()
    }

    private fun updateFilterButtons() {
        if (currentFilter == "active") {
            // Активна кнопка — заповнена (Tonal)
            binding.btnFilterActive.backgroundTintList =
                androidx.core.content.ContextCompat.getColorStateList(requireContext(), R.color.md_theme_secondaryContainer)
            binding.btnFilterActive.setTextColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.md_theme_onSecondaryContainer)
            )

            // Неактивна кнопка — контурна (Outlined)
            binding.btnFilterAll.backgroundTintList =
                androidx.core.content.ContextCompat.getColorStateList(requireContext(), android.R.color.transparent)
            binding.btnFilterAll.setTextColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.md_theme_primary)
            )
        } else {
            // Навпаки
            binding.btnFilterAll.backgroundTintList =
                androidx.core.content.ContextCompat.getColorStateList(requireContext(), R.color.md_theme_secondaryContainer)
            binding.btnFilterAll.setTextColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.md_theme_onSecondaryContainer)
            )

            binding.btnFilterActive.backgroundTintList =
                androidx.core.content.ContextCompat.getColorStateList(requireContext(), android.R.color.transparent)
            binding.btnFilterActive.setTextColor(
                androidx.core.content.ContextCompat.getColor(requireContext(), R.color.md_theme_primary)
            )
        }
    }

    private fun filterLamps() {
        val prefs = requireContext().getSharedPreferences("saved_lamps", Context.MODE_PRIVATE)
        val lamps = prefs.getStringSet("lamps", emptySet()) ?: emptySet()

        discoveredLamps.clear()

        lamps.forEach { entry ->
            val parts = entry.split("|")
            if (parts.size >= 2) {
                val lamp = LampDevice(
                    name = parts[0],
                    ip = parts[1],
                    port = parts.getOrNull(2)?.toIntOrNull() ?: 80,
                    isAPMode = parts.getOrNull(3)?.toBoolean() ?: false,
                    isActive = parts.getOrNull(4)?.toBoolean() ?: false
                )

                // ✅ Фільтрація
                if (currentFilter == "active" && !lamp.isActive) {
                    return@forEach
                }

                discoveredLamps.add(lamp)
            }
        }

        lampAdapter.notifyDataSetChanged()
        updateStatusText()
    }

    private fun showClearListConfirmation() {
        AlertDialog.Builder(requireContext())
            .setTitle("Очистити список?")
            .setMessage("Ви впевнені, що хочете видалити всі збережені лампи?")
            .setPositiveButton("Видалити") { _, _ ->
                clearSavedLamps()
                filterLamps()
                Toast.makeText(requireContext(), "✅ Список очищено", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Скасувати", null)
            .show()
    }

    private fun clearSavedLamps() {
        val prefs = requireContext().getSharedPreferences("saved_lamps", Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        discoveredLamps.clear()
        lampAdapter.notifyDataSetChanged()
    }

    private fun startMdnsDiscovery() {
        discoveredLamps.clear()
        lampAdapter.notifyDataSetChanged()
        isDiscovering = true

        binding.btnScanMdns.isEnabled = false
        binding.btnScanMdns.text = "Сканування..."
        binding.tvStatus.text = "Шукаємо лампи в мережі..."
        binding.progressIndicator.visibility = View.VISIBLE

        discoveryListener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}

            override fun onServiceFound(service: NsdServiceInfo) {
                if (service.serviceName.startsWith("eantnet-led-")) {
                    nsdManager.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val host = serviceInfo.host?.hostAddress ?: return
                            val lamp = LampDevice(
                                serviceInfo.serviceName,
                                host,
                                serviceInfo.port,
                                isActive = true // ✅ Нові знайдені лампи активні
                            )
                            activity?.runOnUiThread {
                                if (discoveredLamps.none { it.ip == host }) {
                                    discoveredLamps.add(lamp)
                                    lampAdapter.notifyItemInserted(discoveredLamps.size - 1)
                                    updateStatusText()
                                }
                            }
                        }
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    })
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {
                val lamp = discoveredLamps.find { it.name == service.serviceName }
                lamp?.let {
                    activity?.runOnUiThread {
                        val position = discoveredLamps.indexOf(it)
                        if (position >= 0) {
                            discoveredLamps.removeAt(position)
                            lampAdapter.notifyItemRemoved(position)
                            updateStatusText()
                        }
                    }
                }
            }

            override fun onDiscoveryStopped(serviceType: String) {
                activity?.runOnUiThread {
                    isDiscovering = false
                    binding.btnScanMdns.isEnabled = true
                    binding.btnScanMdns.text = "Повторити сканування"
                    binding.progressIndicator.visibility = View.GONE
                }
            }

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                nsdManager.stopServiceDiscovery(this)
                activity?.runOnUiThread {
                    isDiscovering = false
                    binding.btnScanMdns.isEnabled = true
                    binding.btnScanMdns.text = "Повторити сканування"
                    binding.progressIndicator.visibility = View.GONE
                    binding.tvStatus.text = "Помилка сканування (код: $errorCode)"
                }
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                nsdManager.stopServiceDiscovery(this)
            }
        }

        try {
            nsdManager.discoverServices("_http._tcp.", NsdManager.PROTOCOL_DNS_SD, discoveryListener)

            // Автоматична зупинка через 10 секунд
            viewLifecycleOwner.lifecycleScope.launch {
                delay(10000)
                try {
                    nsdManager.stopServiceDiscovery(discoveryListener)
                } catch (e: Exception) {
                    // Ігноруємо
                }
            }
        } catch (e: Exception) {
            activity?.runOnUiThread {
                isDiscovering = false
                binding.btnScanMdns.isEnabled = true
                binding.btnScanMdns.text = "Повторити сканування"
                binding.progressIndicator.visibility = View.GONE
                binding.tvStatus.text = "Помилка: ${e.message}"
            }
        }

}
    private fun selectLamp(lamp: LampDevice) {
        saveLamp(lamp)
        GiveURL_WS2812B.CURRENT_IP = lamp.ip

        Toast.makeText(
            requireContext(),
            "✅ Обрано лампу: ${lamp.displayName}",
            Toast.LENGTH_SHORT
        ).show()

        findNavController().popBackStack()
    }

    private fun saveLamp(lamp: LampDevice) {
        val prefs = requireContext().getSharedPreferences("saved_lamps", Context.MODE_PRIVATE)
        val lamps = prefs.getStringSet("lamps", emptySet())?.toMutableSet() ?: mutableSetOf()
        lamps.add("${lamp.name}|${lamp.ip}|${lamp.port}|${lamp.isAPMode}|${lamp.isActive}")
        prefs.edit().putStringSet("lamps", lamps).apply()
    }

    private fun loadSavedLamps() {
        filterLamps()
    }

    private fun updateStatusText() {
        binding.tvStatus.text = if (discoveredLamps.isEmpty()) {
            "Немає збережених ламп. Натисніть 'Сканувати' для пошуку."
        } else {
            "Знайдено: ${discoveredLamps.size} ламп"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        if (isDiscovering) {
            try {
                nsdManager.stopServiceDiscovery(discoveryListener)
            } catch (e: Exception) {
                // Ігноруємо
            }
            isDiscovering = false
        }
    }
}