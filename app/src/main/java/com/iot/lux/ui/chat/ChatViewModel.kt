// app/src/main/java/com/iot/lux/ui/chat/ChatViewModel.kt
package com.iot.lux.ui.chat

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.model.ChatMessage
import kotlinx.coroutines.launch

class ChatViewModel : ViewModel() {

    private val _messages = MutableLiveData<MutableList<ChatMessage>>()
    val messages: LiveData<MutableList<ChatMessage>> = _messages

    init {
        _messages.value = mutableListOf()
    }

    fun sendMessage(text: String) {
        if (text.isBlank() || text.length > 30) return

        // Додаємо повідомлення від користувача
        addMessage(ChatMessage(text, true))

        viewModelScope.launch {
            try {
                // Відправляємо на ESP32/chat
                val response = GiveURL_WS2812B().sendChatMessage(text)
                // Додаємо відповідь від ESP
                addMessage(ChatMessage(response, false))
            } catch (e: Exception) {
                addMessage(ChatMessage("❌ Помилка: ${e.message}", false))
            }
        }
    }

    fun clearChat() {
        _messages.value?.clear()
        _messages.postValue(_messages.value)
    }

    private fun addMessage(message: ChatMessage) {
        _messages.value?.add(message)
        _messages.postValue(_messages.value)
    }
}