package com.iot.lux.ui.control

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import com.iot.lux.R
import com.iot.lux.GiveURL_WS2812B
import java.net.HttpURLConnection
import java.net.URL

class ControlFragment : Fragment(R.layout.fragment_control) {

    private val savedNetworks = mutableListOf<Pair<String, String>>()
    private lateinit var savedWifiList: ListView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // UI elements
        savedWifiList = view.findViewById(R.id.listSavedWifi)
        val btnAdd = view.findViewById<Button>(R.id.btnAddWifiNetwork)
        val editDeviceName = view.findViewById<EditText>(R.id.editDeviceName)
        val btnApplyDeviceName = view.findViewById<Button>(R.id.btnApplyDeviceName)
        val switchProtectName = view.findViewById<Switch>(R.id.switchProtectName)
        val btnSyncHostname = view.findViewById<Button>(R.id.btnSyncHostname)
        val btnResetWifi = view.findViewById<Button>(R.id.btnResetWifi)
        val btnFactoryReset = view.findViewById<Button>(R.id.btnFactoryReset)


        // Sync hostname manually
        btnSyncHostname.setOnClickListener {
            syncHostnameFromESP()
        }

        // Wi-Fi setup
        btnAdd.setOnClickListener { showWifiSetupDialog() }
        loadSavedNetworksFromPrefs()
        loadSavedWifi()

        // Sync hostname on open
        syncHostnameFromESP()

        // Apply device name
        btnApplyDeviceName.setOnClickListener {
            if (switchProtectName.isChecked) {
                Toast.makeText(requireContext(), "🔒 Захист увімкнено. Вимкніть для зміни імені.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val name = editDeviceName.text.toString().trim()
            if (name.isEmpty()) {
                Toast.makeText(requireContext(), "⚠️ Введіть ім’я (лише a-z, 0-9, '-')", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            setDeviceHostname(name)
        }

        // Sync from ESP
        btnSyncHostname.setOnClickListener {
            syncHostnameFromESP()
        }

        // Reset Wi-Fi
        btnResetWifi.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Підтвердження")
                .setMessage("Скинути збережену Wi-Fi мережу на ESP32?")
                .setPositiveButton("Так") { _, _ ->
                    sendCommandToESP("192.168.4.1", "/reset_wifi") { result ->
                        when {
                            result.contains("OK") -> {
                                Toast.makeText(requireContext(), "✅ Wi-Fi скинуто. ESP32 перезавантажується...", Toast.LENGTH_LONG).show()
                            }
                            else -> {
                                Toast.makeText(requireContext(), "❌ ${result.take(100)}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                .setNegativeButton("Ні", null)
                .show()
        }

        // Factory Reset
        btnFactoryReset.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("❗️УВАГА!")
                .setMessage("Скинути **всі налаштування** на ESP32 (Wi-Fi, ім’я, яскравість)?\nЦю дію не можна скасувати.")
                .setPositiveButton("Скинути") { _, _ ->
                    sendCommandToESP("192.168.4.1", "/factory_reset") { result ->
                        when {
                            result.contains("done") -> {
                                Toast.makeText(requireContext(), "✅ Factory Reset виконано. ESP32 перезавантажується...", Toast.LENGTH_LONG).show()
                            }
                            else -> {
                                Toast.makeText(requireContext(), "❌ ${result.take(100)}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                .setNegativeButton("Скасувати", null)
                .show()
        }
    }

    // === HTTP helpers ===
    private fun sendCommandToESP(ip: String, endpoint: String, callback: (String) -> Unit) {
        val url = "http://$ip$endpoint"
        Thread {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "GET"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                val code = conn.responseCode
                val msg = if (code == 200) {
                    conn.inputStream.bufferedReader().readText()
                } else {
                    "HTTP $code"
                }
                conn.disconnect()
                requireActivity().runOnUiThread { callback(msg) }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    callback("❌ Помилка: ${e.message ?: "невідома"}")
                }
            }
        }.start()
    }

    private fun sendPostToESP(ip: String, endpoint: String, postData: String, callback: (String) -> Unit) {
        val url = "http://$ip$endpoint"
        Thread {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                conn.doOutput = true
                conn.connectTimeout = 5000
                conn.readTimeout = 5000
                conn.outputStream.write(postData.toByteArray())
                val code = conn.responseCode
                val msg = if (code == 200) {
                    conn.inputStream.bufferedReader().readText()
                } else {
                    "HTTP $code"
                }
                conn.disconnect()
                requireActivity().runOnUiThread { callback(msg) }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    callback("❌ Помилка: ${e.message ?: "невідома"}")
                }
            }
        }.start()
    }

    // === Hostname management ===
    private fun syncHostnameFromESP() {
        sendCommandToESP("192.168.4.1", "/get_hostname") { hostname ->
            if (hostname.isNotBlank() && !hostname.startsWith("❌")) {
                requireActivity().runOnUiThread {
                    val edit = view?.findViewById<EditText>(R.id.editDeviceName)
                    edit?.setText(hostname.trim())
                }
            }
        }
    }

    private fun setDeviceHostname(hostname: String): Boolean {
        // валідація: a-z, 0-9, '-', 1-32 символи
        val clean = hostname.lowercase()
            .replace(Regex("[^a-z0-9\\-]"), "")
            .take(32)
            .ifEmpty { "ledpanel" }

        sendCommandToESP("192.168.4.1", "/set_hostname?name=${encode(clean)}") { result ->
            requireActivity().runOnUiThread {
                if (result.contains("OK")) {
                    // 🔁 Оновлюємо IP у додатку — тепер можна використовувати mDNS!
                    GiveURL_WS2812B.CURRENT_IP = "$clean.local"
                    Toast.makeText(
                        requireContext(),
                        "✅ Ім’я оновлено: $clean\n\nТепер використовуйте: http://$clean.local",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    Toast.makeText(requireContext(), "❌ $result", Toast.LENGTH_LONG).show()
                }
            }
        }
        return true
    }

    // === Wi-Fi management ===
    private fun loadSavedNetworksFromPrefs() {
        val prefs = requireContext().getSharedPreferences("wifi_prefs", Context.MODE_PRIVATE)
        val size = prefs.getInt("size", 0)
        savedNetworks.clear()
        for (i in 0 until size) {
            val ssid = prefs.getString("ssid_$i", "") ?: ""
            val pass = prefs.getString("pass_$i", "") ?: ""
            if (ssid.isNotEmpty()) savedNetworks.add(ssid to pass)
        }
    }

    private fun saveSavedNetworksToPrefs() {
        val editor = requireContext().getSharedPreferences("wifi_prefs", Context.MODE_PRIVATE).edit()
        editor.putInt("size", savedNetworks.size)
        for (i in savedNetworks.indices) {
            editor.putString("ssid_$i", savedNetworks[i].first)
            editor.putString("pass_$i", savedNetworks[i].second)
        }
        editor.apply()
    }

    private fun loadSavedWifi() {
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_list_item_1,
            savedNetworks.map { it.first }
        )
        savedWifiList.adapter = adapter
        savedWifiList.setOnItemClickListener { _, _, pos, _ ->
            showWifiSetupDialog(ssid = savedNetworks[pos].first, password = savedNetworks[pos].second)
        }
    }

    private fun showWifiSetupDialog(ssid: String = "", password: String = "") {
        val dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_wifi_setup, null)
        val editSsid = dialogView.findViewById<EditText>(R.id.editWifiSsid)
        val editPassword = dialogView.findViewById<EditText>(R.id.editWifiPassword)
        editSsid.setText(ssid)
        editPassword.setText(password)

        AlertDialog.Builder(requireContext())
            .setTitle("Додати Wi-Fi мережу")
            .setView(dialogView)
            .setPositiveButton("Зберегти") { _, _ ->
                val newSsid = editSsid.text.toString().trim()
                val newPass = editPassword.text.toString()
                if (newSsid.isEmpty()) {
                    Toast.makeText(requireContext(), "⚠️ SSID не може бути порожнім", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }

                // Додаємо/оновлюємо в списку
                val existing = savedNetworks.indexOfFirst { it.first == newSsid }
                if (existing >= 0) {
                    savedNetworks[existing] = newSsid to newPass
                } else {
                    savedNetworks.add(newSsid to newPass)
                }
                saveSavedNetworksToPrefs()
                loadSavedWifi()

                // Відправляємо на ESP32
                val postData = "ssid=${encode(newSsid)}&password=${encode(newPass)}"
                sendPostToESP("192.168.4.1", "/save_wifi", postData) { result ->
                    when {
                        result.contains("OK") -> {
                            Toast.makeText(
                                requireContext(),
                                "✅ Мережу збережено. ESP32 перезавантажується…",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        result.contains("400") -> {
                            Toast.makeText(
                                requireContext(),
                                "❌ Некоректний SSID або пароль",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                        else -> {
                            Toast.makeText(
                                requireContext(),
                                "❌ $result",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }
            }
            .setNegativeButton("Скасувати", null)
            .show()
    }

    private fun autoDetectESPIP(onReady: () -> Unit) {
        Thread {
            try {
                val conn = URL("http://192.168.4.1/get_wifi_status").openConnection() as HttpURLConnection
                conn.connectTimeout = 3000
                conn.readTimeout = 3000
                val code = conn.responseCode

                if (code == 200) {
                    val text = conn.inputStream.bufferedReader().readText()
                    val json = org.json.JSONObject(text)
                    val ip = json.getString("ip")

                    // Зберігаємо правильний IP
                    GiveURL_WS2812B.CURRENT_IP = ip

                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "ESP IP: $ip", Toast.LENGTH_SHORT).show()
                        onReady()
                    }
                } else {
                    requireActivity().runOnUiThread {
                        Toast.makeText(requireContext(), "ESP недоступний", Toast.LENGTH_LONG).show()
                    }
                }
            } catch (e: Exception) {
                requireActivity().runOnUiThread {
                    Toast.makeText(requireContext(), "❌ Немає зв’язку з ESP: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
    }

    // === Utils ===
    private fun encode(s: String): String = java.net.URLEncoder.encode(s, "UTF-8")
}