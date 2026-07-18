package com.iot.lux

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log // 👈 додай цей імпорт для логів
import com.iot.lux.model.CurrentDevice

class GiveURL_WS2812B {
    companion object {
        // ⚠️ IP тепер НЕ const, а var — щоб можна було змінювати під час роботи
        var CURRENT_IP = "192.168.31.27" // за замовчуванням — STA

        val CURRENT_HOST: String
            get() = CurrentDevice.host

        // Нові ендпоінти для лампи eAntNet
        const val WIFI_STATUS = "/get_wifi_status"
        const val WIFI_CONFIG = "/wifi_config"

        // Тепер URL — це функції (val з getter), а не константи
        private val BASE_URL get() = "http://$CURRENT_IP/effects_fire/"
        private val BASE_URL2 get() = "http://$CURRENT_IP/ws2812/"
        val BRIGHTNESS get() = "http://$CURRENT_IP/brightness?value="
        val RAINBOW get() = BASE_URL + "state1"
        val FIRE get() = BASE_URL + "state2"
        val FLASHING get() = BASE_URL + "state3"
        val STARFIELD get() = BASE_URL + "state4"
        val COLOR_WAVES get() = BASE_URL + "state5"
        val METEOR get() = BASE_URL + "state6"
        val RIPPLE get() = BASE_URL + "state7"
        val MATRIX_RAIN get() = BASE_URL + "state8"
        val AURORA get() = BASE_URL + "state9"
        val GALAXY get() = BASE_URL + "state10"
        val TUNNEL get() = BASE_URL + "state11"
        val SPIRAL get() = BASE_URL + "state12"
        val NEBULA get() = BASE_URL + "state13"
        val SPARKLES get() = BASE_URL + "state14"
        val AURORA_2 get() = BASE_URL2 + "ws2812b_1"
        val DALAS_ALTITUDE get() = BASE_URL + "Altimeter"
        val DALAS_ATLANTIS get() = BASE_URL + "Altitude_Show"
        val OFF get() = BASE_URL + "off"
        val GLITCH_BARS get() = BASE_URL2 + "glitch_bars"
        val PIXEL_NOISE get() = BASE_URL2 + "pixel_noise"
        val GLITCH_COLUMNS get() = BASE_URL2 + "glitch_columns"
        val PSYCHEDELIC_FLOW get() = BASE_URL2 + "psychedelic_flow"
        val NEXT get() = BASE_URL2 + "next"
        val PREV get() = BASE_URL2 + "prev"
        val EFFECTS_MAP: Map<String, String> get() = mapOf(
            "PSYCHEDELIC_FLOW" to PSYCHEDELIC_FLOW,
            "GLITCH_BARS" to GLITCH_BARS,
            "PIXEL_NOISE" to PIXEL_NOISE,
            "GLITCH_COLUMNS" to GLITCH_COLUMNS,
            "Rainbow- Веселка" to RAINBOW,
            "Вогнище" to FIRE,
            "Вогнище_2" to FLASHING,
            "Зорепад" to STARFIELD,
            "Color Waves" to COLOR_WAVES,
            "Метеорити" to METEOR,
            "Ripple" to RIPPLE,
            "Matrix Rain" to MATRIX_RAIN,
            "Південе сяйво" to AURORA,
            "Галактика" to GALAXY,
            "Tunnel" to TUNNEL,
            "Spiral" to SPIRAL,
            "Nebula" to NEBULA,
            "Sparkles" to SPARKLES,
            "Show Altitude" to DALAS_ATLANTIS,
            "Ata" to DALAS_ALTITUDE,
            "Північне сяйво" to AURORA_2,
            "Turn Off" to OFF
        )

        val EFFECT_NAMES get() = EFFECTS_MAP.keys.toList()
    }
    // 👇 Suspend функція для відправки запитів
    suspend fun sendRequest(urlString: String): String {
        return withContext(Dispatchers.IO) {
            try {
                Log.d("ESP", "🔵 Відправляю запит: $urlString")

                val url = URL(urlString)
                val con = url.openConnection() as HttpURLConnection
                con.requestMethod = "GET"
                con.connectTimeout = 5000
                con.readTimeout = 5000

                val responseCode = con.responseCode
                Log.d("ESP", "🟢 Код відповіді: $responseCode")

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    val response = con.inputStream.bufferedReader().use { it.readText() }
                    Log.d("ESP", "📩 Відповідь від ESP: $response")
                    response
                } else {
                    Log.w("ESP", "⚠️ Помилка: код $responseCode")
                    "Помилка: код $responseCode"
                }.also {
                    con.disconnect()
                }
            } catch (e: Exception) {
                Log.e("ESP", "❌ Виключення при запиті: ${e.message}", e)
                "Помилка: ${e.message}"
            }
        }
    }
    // Додай цей метод в клас GiveURL_WS2812B (не в companion object!)
    suspend fun sendChatMessage(message: String): String {
        return withContext(Dispatchers.IO) {
            val urlString = "http://$CURRENT_IP/chat?text=${message.encodeToUriComponent()}"
            try {
                Log.d("ESP_CHAT", "📤 Відправляю в чат: $message")
                val url = URL(urlString)
                val con = url.openConnection() as HttpURLConnection
                con.requestMethod = "GET"
                con.connectTimeout = 5000
                con.readTimeout = 5000

                val responseCode = con.responseCode
                Log.d("ESP_CHAT", "📬 Код: $responseCode")

                val response = if (responseCode == HttpURLConnection.HTTP_OK) {
                    con.inputStream.bufferedReader().use { it.readText() }.ifEmpty { "OK" }
                } else {
                    "Помилка сервера: $responseCode"
                }

                Log.d("ESP_CHAT", "📩 Відповідь: $response")
                con.disconnect()
                response
            } catch (e: Exception) {
                Log.e("ESP_CHAT", "💥 Помилка: ${e.message}", e)
                "❌ Помилка зв'язку: ${e.message}"
            }
        }
    }
    // Допоміжна функція для кодування URL
    private fun String.encodeToUriComponent(): String {
        return this.replace("%", "%25")
            .replace(" ", "%20")
            .replace("!", "%21")
            .replace("#", "%23")
            .replace("$", "%24")
            .replace("&", "%26")
            .replace("'", "%27")
            .replace("(", "%28")
            .replace(")", "%29")
            .replace("*", "%2A")
            .replace("+", "%2B")
            .replace(",", "%2C")
            .replace("/", "%2F")
            .replace(":", "%3A")
            .replace(";", "%3B")
            .replace("=", "%3D")
            .replace("?", "%3F")
            .replace("@", "%40")
            .replace("[", "%5B")
            .replace("]", "%5D")
    }
    // 👇 У кінець класу GiveURL_WS2812B (після encodeToUriComponent)
    suspend fun setHostname(hostname: String): Boolean {
        val ip = "192.168.4.1" // завжди AP для налаштувань
        val url = "http://$ip/set_hostname?name=${hostname.encodeToUriComponent()}"
        return try {
            withContext(Dispatchers.IO) {
                val con = URL(url).openConnection() as HttpURLConnection
                con.connectTimeout = 3000
                con.readTimeout = 3000
                con.responseCode == 200.also { con.disconnect() }
            }.also {
                if (it) CURRENT_IP = "$hostname.local"
            }
        } catch (e: Exception) {
            false
        }
    }
    suspend fun getHostname(): String {
        val ip = if (CURRENT_IP.endsWith(".local")) CURRENT_IP else "192.168.4.1"
        return try {
            withContext(Dispatchers.IO) {
                val con = URL("http://$ip/get_hostname").openConnection() as HttpURLConnection
                con.connectTimeout = 3000
                con.readTimeout = 3000
                con.inputStream.bufferedReader().readText().trim()
            }
        } catch (e: Exception) {
            ""
        }
    }
}