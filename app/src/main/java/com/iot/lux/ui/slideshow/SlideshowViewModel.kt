package com.iot.lux.ui.slideshow

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.iot.lux.GiveURL_WS2812B
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL
import androidx.lifecycle.viewModelScope

class SlideshowViewModel : ViewModel() {

    private val sender = GiveURL_WS2812B()


    fun sendCommand(url: String, callback: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    URL(url).readText()
                }
                callback(result)
            } catch (e: Exception) {
                callback("Помилка: ${e.message}")
            }
        }
    }
}