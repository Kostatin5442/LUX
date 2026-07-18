package com.iot.lux.ui.home
import android.os.Vibrator
import android.os.VibrationEffect
import android.content.Context.VIBRATOR_SERVICE
import android.os.Build
import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.iot.lux.GiveURL_WS2812B
import com.iot.lux.R
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL
class HomeFragment : Fragment(R.layout.fragment_home) {

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var statusIndicator: View
    private lateinit var tvStatusText: TextView

    // ✅ Оновлені типи під Material 3
    private lateinit var spinnerIpList: MaterialAutoCompleteTextView
    private lateinit var btnAddIp: MaterialButton // Було ImageButton
    private lateinit var btnConnect: MaterialButton
    private var statusCheckJob: Job? = null
    private var ipList = mutableListOf<String>()
    private var adapter: ArrayAdapter<String>? = null
    private var isUserConnecting = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupUI(view)
        loadIpList()

        if (ipList.isNotEmpty()) {
            // ✅ Для AutoCompleteTextView використовуємо setText замість setSelection
            spinnerIpList.setText(ipList[0], false)
            GiveURL_WS2812B.CURRENT_IP = ipList[0]
        }

        startStatusMonitoring()
    }


    private fun vibrate(duration: Long = 50) {
        val vibrator = requireContext().getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            vibrator.vibrate(duration)
        }
    }
    private fun setupUI(view: View) {
        val tvResult = view.findViewById<TextView>(R.id.tvResult)
        val btnSelectEffect = view.findViewById<MaterialButton>(R.id.btnSelectEffect)

        //val btnSelectEffect3D = view.findViewById<MaterialButton>(R.id.btnSelectEffect3D)
        // Крок 1: Знаходимо кнопку в XML і зберігаємо її в змінну
        val btnSelectEffect3D = view.findViewById<MaterialButton>(R.id.btnSelectEffect3D)

        val btnOff = view.findViewById<MaterialButton>(R.id.btnOff)
        val fabMenu = view.findViewById<com.google.android.material.floatingactionbutton.FloatingActionButton>(R.id.fabMenu)

        // ✅ Material Slider замість SeekBar
        val sliderBrightness = view.findViewById<Slider>(R.id.seekBarBrightness)
        val tvBrightnessValue = view.findViewById<TextView>(R.id.tvBrightnessValue)
        val btnNext = view.findViewById<MaterialButton>(R.id.btnNext)
        val btnPrev = view.findViewById<MaterialButton>(R.id.btnPrev)

        // ✅ MaterialAutoCompleteTextView замість Spinner
        spinnerIpList = view.findViewById(R.id.spinnerIpList)
        btnAddIp = view.findViewById(R.id.btnAddIp)
        btnConnect = view.findViewById(R.id.btnConnect)
        statusIndicator = view.findViewById(R.id.statusIndicator)
        tvStatusText = view.findViewById(R.id.tvStatusText)

        // ✅ Адаптер для AutoCompleteTextView
        adapter = ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, ipList)
        spinnerIpList.setAdapter(adapter)

        btnAddIp.setOnClickListener { showAddIpDialog() }

        btnConnect.setOnClickListener {
            val dialog = IpCarouselDialog()
            dialog.setIpList(ipList)
            dialog.setOnIpSelectedListener { selectedIp ->
                isUserConnecting = true
                GiveURL_WS2812B.CURRENT_IP = selectedIp
                spinnerIpList.setText(selectedIp, false)
                attemptConnect()
            }
            dialog.show(parentFragmentManager, "IpCarouselDialog")

        }

        // ✅ OnItemClickListener замість OnItemSelectedListener
        spinnerIpList.setOnItemClickListener { _, _, position, _ ->
            if (ipList.isNotEmpty() && position >= 0 && position < ipList.size) {
                GiveURL_WS2812B.CURRENT_IP = ipList[position]
                startStatusMonitoring()
            }
        }

        btnNext.setOnClickListener {
            viewModel.sendCommand(GiveURL_WS2812B.NEXT) { result ->
                if (isAdded) {
                    tvResult.visibility = View.VISIBLE
                    tvResult.text = result
                }
            }
            vibrate()
        }

        btnPrev.setOnClickListener {
            viewModel.sendCommand(GiveURL_WS2812B.PREV) { result ->
                if (isAdded) {
                    tvResult.visibility = View.VISIBLE
                    tvResult.text = result
                }
            }
            vibrate()

        }

        // ✅ Слухачі для Slider
        sliderBrightness.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                tvBrightnessValue.text = value.toInt().toString()
            }
        }

        sliderBrightness.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) = Unit

            override fun onStopTrackingTouch(slider: Slider) {
                val brightnessValue = slider.value.toInt()
                val url = "${GiveURL_WS2812B.BRIGHTNESS}$brightnessValue"
                viewModel.sendCommand(url) { result ->
                    if (isAdded) {
                        tvResult.visibility = View.VISIBLE
                        tvResult.text = "Яскравість: $brightnessValue\n$result"
                    }
                }
                vibrate()
            }
        })

        btnSelectEffect.setOnClickListener {
            val dialog = EffectWheelDialog()
            dialog.setOnEffectSelectedListener { effectName ->
                GiveURL_WS2812B.EFFECTS_MAP[effectName]?.let { url ->
                    viewModel.sendCommand(url) { result ->
                        if (isAdded) {
                            val tvResult = view?.findViewById<TextView>(R.id.tvResult)
                            tvResult?.visibility = View.VISIBLE
                            tvResult?.text = "$effectName:\n$result"
                        }
                    }
                }
            }
            dialog.show(parentFragmentManager, "EffectWheelDialog")
        }


        // Крок 2: Встановлюємо обробник натискання на цю кнопку
      //  btnSelectEffect3D.setOnClickListener {
            // Поки що просто показуємо повідомлення
     //       Toast.makeText(requireContext(), "Тут буде 3D карусель!", Toast.LENGTH_SHORT).show()
    //    }
// Обробник для 3D каруселі
        btnSelectEffect3D.setOnClickListener {
            val dialog = EffectCarouselDialog()

            // ✅ Встановлюємо callback для вибору ефекту
            dialog.setOnEffectSelectedListener { effectName ->
                GiveURL_WS2812B.EFFECTS_MAP[effectName]?.let { url ->
                    viewModel.sendCommand(url) { result ->
                        if (isAdded) {
                            val tvResult = view?.findViewById<TextView>(R.id.tvResult)
                            tvResult?.visibility = View.VISIBLE
                            tvResult?.text = "Ефект: $effectName\n$result"

                            // Опціонально: показати Snackbar
                            com.google.android.material.snackbar.Snackbar.make(
                                view!!,
                                "Запущено: $effectName",
                                com.google.android.material.snackbar.Snackbar.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }

            dialog.show(parentFragmentManager, "EffectCarouselDialog")
        }

//++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++++

        btnOff.setOnClickListener {
            viewModel.sendCommand(GiveURL_WS2812B.OFF) { result ->
                if (isAdded) {
                    tvResult.visibility = View.VISIBLE
                    tvResult.text = result
                }
            }
        }

        fabMenu.setOnClickListener {
            val popup = PopupMenu(requireContext(), fabMenu)
            popup.menuInflater.inflate(R.menu.fab_menu, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.menu_discover_lamps -> {
                        findNavController().navigate(R.id.lampDiscoveryFragment)
                        true
                    }
                    R.id.menu_gallery -> {
                        findNavController().navigate(R.id.gallery)
                        true
                    }
                    R.id.menu_add_effect -> {
                        Toast.makeText(requireContext(), "Додати ефект", Toast.LENGTH_SHORT).show()
                        true
                    }
                    R.id.menu_add_network -> {
                        findNavController().navigate(R.id.Ancient)
                        true
                    }
                    R.id.menu_pair -> {
                        Toast.makeText(requireContext(), "Створити пару з лампою", Toast.LENGTH_SHORT).show()
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }

        updateStatusIndicator(false, "Очікування...")
    }

    // СТАЛО:
    private fun loadIpList() {
        val prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        // Додаємо mDNS ім'я як пріоритетний варіант за замовчуванням
        val defaultTargets = mutableSetOf("ledpanel.local", "192.168.4.1")
        val savedSet = prefs.getStringSet("saved_ips", defaultTargets)

        ipList.clear()
        savedSet?.let { ipList.addAll(it) }

        if (ipList.isEmpty()) {
            ipList.addAll(defaultTargets)
        }
        adapter?.notifyDataSetChanged()
    }

    private fun saveIpList() {
        val prefs = requireContext().getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        prefs.edit().putStringSet("saved_ips", ipList.toSet()).apply()
    }

    private fun showAddIpDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Додати нову IP")
        val input = EditText(requireContext())
        input.hint = "192.168.1.XX або ledpanel.local"
        builder.setView(input)
        builder.setPositiveButton("Додати") { dialog, _ ->
            val newIp = input.text.toString().trim()
            if (isValidTarget(newIp)) {
                if (!ipList.contains(newIp)) {
                    ipList.add(0, newIp)
                    // ✅ Перестворюємо адаптер замість notifyDataSetChanged()
                    adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_item, ipList)
                    adapter?.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
                    spinnerIpList.setAdapter(adapter)
                    spinnerIpList.setSelection(0)
                    saveIpList()
                } else {
                    Toast.makeText(requireContext(), "Цей IP вже є у списку", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Невірний формат IP", Toast.LENGTH_SHORT).show()
            }
            dialog.dismiss()
        }
        builder.setNegativeButton("Скасувати") { dialog, _ -> dialog.cancel() }
        builder.show()
    }

    private fun attemptConnect() {
        // ✅ Отримуємо текст з AutoCompleteTextView
        val selectedIp = spinnerIpList.text.toString()
        if (isValidTarget(selectedIp)) {
            GiveURL_WS2812B.CURRENT_IP = selectedIp
            lifecycleScope.launch {
                updateStatusIndicator(false, "Підключення...")
                val isConnected = isLampConnected()
                if (isAdded) {
                    updateStatusIndicator(isConnected, if (isConnected) "Підключено" else "Помилка")
                    if (isUserConnecting) {
                        Toast.makeText(
                            requireContext(),
                            if (isConnected) "✅ Підключено до $selectedIp" else "❌ Не вдалося підключитися",
                            Toast.LENGTH_SHORT
                        ).show()
                        isUserConnecting = false
                    }
                }
            }
        }
    }

    private suspend fun isLampConnected(): Boolean = withContext(Dispatchers.IO) {
        return@withContext try {
            val url = URL("http://${GiveURL_WS2812B.CURRENT_IP}/get_wifi_status")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 2000
            conn.readTimeout = 2000
            conn.requestMethod = "GET"
            conn.connect()
            val response = conn.responseCode == 200
            conn.disconnect()
            response
        } catch (e: Exception) {
            false
        }
    }

    private fun isValidIp(ip: String): Boolean {
        return ip.matches(Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$"))
    }

    // СТАЛО: Перевіряє або IP-адресу, або mDNS ім'я (наприклад, ledpanel.local)
    private fun isValidTarget(target: String): Boolean {
        val isIpAddress = target.matches(Regex("^\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}\\.\\d{1,3}$"))
        val isMdnsName = target.matches(Regex("^[a-zA-Z0-9_-]+\\.local$"))
        return isIpAddress || isMdnsName
    }

    private fun startStatusMonitoring() {
        statusCheckJob?.cancel()
        statusCheckJob = lifecycleScope.launch {
            while (isActive) {
                val isConnected = isLampConnected()
                if (isAdded) {
                    updateStatusIndicator(isConnected, if (isConnected) "Підключено" else "Втрачено зв'язок")
                }
                delay(5000)
            }
        }
    }

    private fun updateStatusIndicator(isConnected: Boolean, text: String) {
        val color = if (isConnected) Color.GREEN else Color.RED
        statusIndicator.setBackgroundColor(color)
        tvStatusText.text = "Статус: $text"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        statusCheckJob?.cancel()
    }
}