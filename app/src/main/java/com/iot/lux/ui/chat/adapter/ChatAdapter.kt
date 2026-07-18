// app/src/main/java/com/iot/lux/ui/chat/adapter/ChatAdapter.kt
package com.iot.lux.ui.chat.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.iot.lux.R
import com.iot.lux.model.ChatMessage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatAdapter : ListAdapter<ChatMessage, ChatAdapter.ViewHolder>(MessageDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        // 🔹 Контейнери для двох типів повідомлень
        private val containerIncoming: ConstraintLayout = itemView.findViewById(R.id.containerIncoming)
        private val containerOutgoing: ConstraintLayout = itemView.findViewById(R.id.containerOutgoing)

        // 🔹 Текст повідомлень
        private val tvMessageIncoming: TextView = itemView.findViewById(R.id.tvMessageIncoming)
        private val tvMessageOutgoing: TextView = itemView.findViewById(R.id.tvMessageOutgoing)

        // 🔹 Час
        private val tvTimeIncoming: TextView = itemView.findViewById(R.id.tvTimeIncoming)
        private val tvTimeOutgoing: TextView = itemView.findViewById(R.id.tvTimeOutgoing)

        // 🔹 Статуси
        private val tvStatusIncoming: TextView = itemView.findViewById(R.id.tvStatusIncoming)
        private val ivStatusOutgoing: ImageView = itemView.findViewById(R.id.ivStatusOutgoing)

        // ✅ Форматування часу (оптимізовано - кешуємо екземпляр)
        private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
        private fun formatTime(timestamp: Long): String = timeFormatter.format(Date(timestamp))

        fun bind(message: ChatMessage) {
            // 🔑 ГОЛОВНА ЛОГІКА: перемикаємо видимість контейнерів
            if (message.isSentByUser) {
                // ➡️ ВИХІДНЕ (користувач → пристрій)
                containerOutgoing.visibility = View.VISIBLE
                containerIncoming.visibility = View.GONE

                tvMessageOutgoing.text = message.message
                tvTimeOutgoing.text = formatTime(message.sentTime)

                // Статус доставки: дві галочки = доставлено, одна = надіслано
                ivStatusOutgoing.setImageResource(
                    if (message.isDelivered) R.drawable.ic_check_done else R.drawable.ic_check_single
                )
                ivStatusOutgoing.visibility = View.VISIBLE

            } else {
                // ⬅️ ВХІДНЕ (пристрій → користувач)
                containerIncoming.visibility = View.VISIBLE
                containerOutgoing.visibility = View.GONE

                tvMessageIncoming.text = message.message
                tvTimeIncoming.text = formatTime(message.sentTime)

                // Статус пристрою (онлайн/офлайн) - можна розширити в майбутньому
                tvStatusIncoming.text = "● ONLINE"
                tvStatusIncoming.setTextColor(
                    if (message.isDelivered) 0xFF4FC3F7.toInt() else 0xFFB0BEC5.toInt()
                )
            }
        }
    }

    class MessageDiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            // Унікальний ідентифікатор повідомлення (використовуємо час + напрямок)
            return oldItem.sentTime == newItem.sentTime && oldItem.isSentByUser == newItem.isSentByUser
        }

        override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem.message == newItem.message &&
                    oldItem.isDelivered == newItem.isDelivered &&
                    oldItem.receivedTime == newItem.receivedTime
        }
    }
}