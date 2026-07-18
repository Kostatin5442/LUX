package com.iot.lux.ui.Ancient

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.WifiManager
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.iot.lux.R

class AncientFragment : Fragment(R.layout.fragment_ancient) {

    private lateinit var wifiManager: WifiManager
    private lateinit var wifiList: Spinner
    private lateinit var scanButton: Button
    private lateinit var ssidEditText: EditText
    private lateinit var statusTextView: TextView
    private var wifiReceiver: BroadcastReceiver? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Ініціалізація віджетів
        wifiManager = requireContext().applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        wifiList = view.findViewById(R.id.spWiFiList)
        scanButton = view.findViewById(R.id.btnScanWiFi)
        ssidEditText = view.findViewById(R.id.etSSID)
        statusTextView = view.findViewById(R.id.tvStatus)

        // Перевірка дозволів при запуску
        checkPermissions()

        // Обробник сканування
        scanButton.setOnClickListener {
            checkPermissions()
        }
    }

    private fun checkPermissions() {
        // Для Android 10+ потрібен дозвіл на точну геолокацію
        if (ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                requireActivity(),
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                1001
            )
            return
        }

        // Для Android 13+ потрібен додатковий дозвіл на Wi-Fi
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.NEARBY_WIFI_DEVICES
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    requireActivity(),
                    arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES),
                    1002
                )
                return
            }
        }

        startWifiScan()
    }

    private fun startWifiScan() {
        if (!wifiManager.isWifiEnabled) {
            Toast.makeText(requireContext(), "⚠️ Увімкніть Wi‑Fi на телефоні!", Toast.LENGTH_LONG).show()
            statusTextView.text = "Помилка: Wi‑Fi вимкнено"
            return
        }

        // Реєстрація приймача ПЕРЕД запуском сканування
        wifiReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == WifiManager.SCAN_RESULTS_AVAILABLE_ACTION) {
                    handleScanResults()
                }
            }
        }

        val intentFilter = IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        requireContext().registerReceiver(wifiReceiver, intentFilter)

        // Запуск сканування
        val success = wifiManager.startScan()
        statusTextView.text = if (success) {
            "🔍 Сканування запущено..."
        } else {
            "❌ Помилка сканування (можливо, занадто часті запити)"
        }

        // Резервний таймаут (на випадок, якщо подія не прийде)
        view?.postDelayed({
            if (wifiReceiver != null) {
                handleScanResults()
            }
        }, 5000)
    }

    private fun handleScanResults() {
        try {
            // Отримуємо результати
            val results = wifiManager.scanResults
            statusTextView.text = "📡 Знайдено мереж: ${results.size}"

            // Фільтрація корисних мереж
            val networkNames = results
                .map { it.SSID.replace("\"", "") }  // Видаляємо лапки
                .filter { it.isNotEmpty() && it != "<unknown ssid>" && it.length > 1 }
                .distinct()
                .sorted()

            if (networkNames.isEmpty()) {
                statusTextView.text = "⚠️ Мережі не знайдено (переконайтеся, що ви біля роутера)"
                // Додаємо тестові мережі для демонстрації
                ArrayAdapter(
                    requireContext(),
                    android.R.layout.simple_spinner_item,
                    listOf("MyHomeWiFi", "GuestNetwork", "eAntNet-Setup-XXXX")
                ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
                    .let { wifiList.adapter = it }
                return
            }

            // Заповнюємо спінер
            ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                networkNames
            ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
                .let { wifiList.adapter = it }

            // Обробник вибору
            wifiList.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>, view: View?, position: Int, id: Long) {
                    val selectedSSID = parent.getItemAtPosition(position).toString()
                    ssidEditText.setText(selectedSSID)
                    statusTextView.text = "✅ Обрано: $selectedSSID"
                }

                override fun onNothingSelected(parent: AdapterView<*>) {}
            }

            statusTextView.text = "✅ Готово: ${networkNames.size} мереж у списку"

        } catch (e: Exception) {
            statusTextView.text = "❌ Помилка: ${e.message}"
            Toast.makeText(requireContext(), "Помилка обробки мереж: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            // Очищення приймача
            wifiReceiver?.let {
                try {
                    requireContext().unregisterReceiver(it)
                } catch (ignored: Exception) {}
                wifiReceiver = null
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if ((requestCode == 1001 || requestCode == 1002) &&
            grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startWifiScan()
        } else {
            Toast.makeText(
                requireContext(),
                "❌ Дозвіл не надано. Сканування неможливе без геолокації.",
                Toast.LENGTH_LONG
            ).show()
            statusTextView.text = "Помилка: дозвіл не надано"
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        // Гарантоване очищення приймача
        wifiReceiver?.let {
            try {
                requireContext().unregisterReceiver(it)
            } catch (ignored: Exception) {}
            wifiReceiver = null
        }
    }
}