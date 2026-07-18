// app/src/main/java/com/iot/lux/ui/chat/ChatFragment.kt
package com.iot.lux.ui.chat

import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.iot.lux.databinding.FragmentChatBinding
import com.iot.lux.ui.chat.adapter.ChatAdapter

class ChatFragment : Fragment() {

    private var _binding: FragmentChatBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ChatViewModel
    private lateinit var adapter: ChatAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(this)[ChatViewModel::class.java]

        setupRecyclerView()
        setupSendButton()
        setupEditText()
        setupClearButton()
        observeMessages()




    }

    private fun setupRecyclerView() {
        adapter = ChatAdapter()
        binding.recyclerChat.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerChat.adapter = adapter
        // Автопрокрутка вниз
        viewModel.messages.observe(viewLifecycleOwner) { _ ->
            binding.recyclerChat.scrollToPosition(adapter.itemCount - 1)
        }
    }

    private fun setupSendButton() {
        binding.btnSend.setOnClickListener {
            val text = binding.editMessage.text.toString().trim()
            if (text.length > 30) {
                Toast.makeText(context, "❗ Повідомлення має бути до 30 символів", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            viewModel.sendMessage(text)
            binding.editMessage.setText("")
        }
    }

    private fun setupEditText() {
        binding.editMessage.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEND ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_DOWN)) {
                val text = binding.editMessage.text.toString().trim()
                if (text.length <= 30) {
                    viewModel.sendMessage(text)
                    binding.editMessage.setText("")
                } else {
                    Toast.makeText(context, "❗ До 30 символів", Toast.LENGTH_SHORT).show()
                }
                true
            } else {
                false
            }
        }
    }

    private fun setupClearButton() {
        // Додаємо кнопку очищення — наприклад, замість або поряд з кнопкою відправки
        // Для цього треба оновити XML — див. нижче
        binding.btnClear.setOnClickListener {
            viewModel.clearChat()
        }
    }

    private fun observeMessages() {
        viewModel.messages.observe(viewLifecycleOwner) { messages ->
            adapter.submitList(messages)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}