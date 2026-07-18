package com.iot.lux.model

data class ChatMessage(
    val message: String,
    val isSentByUser: Boolean, // true — відправлено користувачем, false — отримано від ESP32
    val sentTime: Long = System.currentTimeMillis(), // ⏱️ Час відправлення
    val receivedTime: Long? = null, // ⏱️ Час отримання (для відповідей від ESP32)
    val isDelivered: Boolean = false,
    // 🔑 Нове поле для типу повідомлення
    val type: MessageType = MessageType.TEXT
) {
    enum class MessageType {
        TEXT,
        IMAGE,
        STICKER
    }
}