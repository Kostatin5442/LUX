package com.iot.lux.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import com.iot.lux.GiveURL_WS2812B

class HomeViewModel : ViewModel() {

    fun sendCommand(url: String, onResult: (String) -> Unit) {
        viewModelScope.launch {
            try {
                // ✅ Викликаємо sendRequest — вона suspend, тож launch {...} дозволяє це
                val result = GiveURL_WS2812B().sendRequest(url)
                withContext(Dispatchers.Main) {
                    onResult(result)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onResult("❌ Помилка: ${e.message}")
                }
            }
        }
    }
}