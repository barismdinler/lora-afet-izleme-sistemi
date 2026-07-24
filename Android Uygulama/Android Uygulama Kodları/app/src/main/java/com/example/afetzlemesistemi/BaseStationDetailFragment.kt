package com.example.afetzlemesistemi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PorterDuff
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.slider.Slider
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat

class BaseStationDetailFragment : Fragment() {

    private lateinit var switchBuzzer: SwitchMaterial
    private lateinit var sliderBuzzerDuration: Slider
    private lateinit var tvBuzzerDuration: TextView

    private var isUserInteraction = false

    private val dataUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateUI()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_base_station_detail, container, false)

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        switchBuzzer = view.findViewById(R.id.switchBuzzerDetail)
        sliderBuzzerDuration = view.findViewById(R.id.sliderBuzzerDurationDetail)
        tvBuzzerDuration = view.findViewById(R.id.tvBuzzerDurationDetailValue)

        switchBuzzer.setOnTouchListener { _, event ->
            if (event.action == android.view.MotionEvent.ACTION_DOWN) {
                isUserInteraction = true
            }
            false
        }

        switchBuzzer.setOnCheckedChangeListener { _, isChecked ->
            sliderBuzzerDuration.isEnabled = isChecked
            tvBuzzerDuration.alpha = if (isChecked) 1.0f else 0.5f
            if (isUserInteraction) {
                saveSettings()
                isUserInteraction = false
            }
        }

        toolbar.setNavigationOnClickListener {
            (requireActivity() as? MainActivity)?.goBack()
        }

        sliderBuzzerDuration.addOnChangeListener { _, value, fromUser ->
            if (fromUser) {
                tvBuzzerDuration.text = "${value.toInt()} saniye"
            }
        }

        sliderBuzzerDuration.addOnSliderTouchListener(object : Slider.OnSliderTouchListener {
            override fun onStartTrackingTouch(slider: Slider) {
                isUserInteraction = true
            }
            override fun onStopTrackingTouch(slider: Slider) {
                saveSettings()
                isUserInteraction = false
            }
        })

        updateUI()

        return view
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED")
        ContextCompat.registerReceiver(
            requireContext(),
            dataUpdateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateUI()
    }

    override fun onPause() {
        super.onPause()
        android.util.Log.e("BaseStationDetail", "onPause() called", Exception("Stack trace"))
        try {
            requireContext().unregisterReceiver(dataUpdateReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStop() {
        super.onStop()
        android.util.Log.e("BaseStationDetail", "onStop() called", Exception("Stack trace"))
    }

    override fun onDestroyView() {
        android.util.Log.e("BaseStationDetail", "onDestroyView() called", Exception("Stack trace"))
        super.onDestroyView()
    }

    private fun updateUI() {
        android.util.Log.d("BaseStationDetail", "updateUI called - isVisible: $isVisible, isAdded: $isAdded")
        val data = DataRepository.getData()
        val view = view ?: return

        if (data == null || !ConnectionManager.isConnected) {
            showDisconnectedUI(view)
        } else {
            showConnectedUI(view, data)
        }
    }

    private fun showDisconnectedUI(view: View) {
        view.findViewById<TextView>(R.id.tvBaseStationIdDetail).text = "--"

        val ivWifi = view.findViewById<ImageView>(R.id.ivWifiIconDetail)
        val tvWifiStatus = view.findViewById<TextView>(R.id.tvWifiStatusDetail)
        val tvWifiIp = view.findViewById<TextView>(R.id.tvWifiIpDetail)

        ivWifi.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)
        tvWifiStatus.text = "Bağlı Değil"
        tvWifiStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
        tvWifiIp.text = "IP: --"

        val ivEthernet = view.findViewById<ImageView>(R.id.ivEthernetIconDetail)
        val tvEthernetStatus = view.findViewById<TextView>(R.id.tvEthernetStatusDetail)
        val tvEthernetIp = view.findViewById<TextView>(R.id.tvEthernetIpDetail)

        ivEthernet.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)
        tvEthernetStatus.text = "Bağlı Değil"
        tvEthernetStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
        tvEthernetIp.text = "IP: --"

        view.findViewById<TextView>(R.id.tvActiveClientsDetail).text = "--"
        view.findViewById<TextView>(R.id.tvConnectedSensorsDetail).text = "--"

        view.findViewById<TextView>(R.id.tvLoraFrequency).text = "--"
        view.findViewById<TextView>(R.id.tvLoraBandwidth).text = "--"
        view.findViewById<TextView>(R.id.tvLoraSpreadingFactor).text = "--"
        view.findViewById<TextView>(R.id.tvLoraCodingRate).text = "--"
        view.findViewById<TextView>(R.id.tvLoraTxPower).text = "--"
        view.findViewById<TextView>(R.id.tvLoraSyncWord).text = "--"
        view.findViewById<TextView>(R.id.tvLoraPreamble).text = "--"
        view.findViewById<TextView>(R.id.tvLoraRssi).text = "--"

        isUserInteraction = false
        switchBuzzer.isEnabled = false
        switchBuzzer.isChecked = false
        sliderBuzzerDuration.isEnabled = false
        sliderBuzzerDuration.value = 1f
        tvBuzzerDuration.text = "--"
        tvBuzzerDuration.alpha = 0.5f
    }

    private fun showConnectedUI(view: View, data: SystemData) {
        view.findViewById<TextView>(R.id.tvBaseStationIdDetail).text =
            data.system.deviceId?.takeIf { it.isNotEmpty() } ?: "--"

        val ivWifi = view.findViewById<ImageView>(R.id.ivWifiIconDetail)
        val tvWifiStatus = view.findViewById<TextView>(R.id.tvWifiStatusDetail)
        val tvWifiIp = view.findViewById<TextView>(R.id.tvWifiIpDetail)
        val ivEthernet = view.findViewById<ImageView>(R.id.ivEthernetIconDetail)
        val tvEthernetStatus = view.findViewById<TextView>(R.id.tvEthernetStatusDetail)
        val tvEthernetIp = view.findViewById<TextView>(R.id.tvEthernetIpDetail)

        val currentIp = ConnectionManager.currentIp

        when {
            currentIp == data.system.wifiIp && data.system.wifiConnected -> {
                ivWifi.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
                tvWifiStatus.text = "Bağlı"
                tvWifiStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                tvWifiIp.text = "IP: ${data.system.wifiIp}"

                ivEthernet.setColorFilter(android.graphics.Color.parseColor("#808080"), PorterDuff.Mode.SRC_IN)
                tvEthernetStatus.text = "Bağlı Değil"
                tvEthernetStatus.setTextColor(android.graphics.Color.parseColor("#808080"))
                tvEthernetIp.text = "IP: --"
            }
            currentIp == data.system.ethernetIp && data.system.ethernetConnected -> {
                ivEthernet.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
                tvEthernetStatus.text = "Bağlı"
                tvEthernetStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                tvEthernetIp.text = "IP: ${data.system.ethernetIp}"

                ivWifi.setColorFilter(android.graphics.Color.parseColor("#808080"), PorterDuff.Mode.SRC_IN)
                tvWifiStatus.text = "Bağlı Değil"
                tvWifiStatus.setTextColor(android.graphics.Color.parseColor("#808080"))
                tvWifiIp.text = "IP: --"
            }
            else -> {
                ivWifi.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)
                tvWifiStatus.text = "Bağlı Değil"
                tvWifiStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
                tvWifiIp.text = "IP: --"

                ivEthernet.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)
                tvEthernetStatus.text = "Bağlı Değil"
                tvEthernetStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))
                tvEthernetIp.text = "IP: --"
            }
        }

        view.findViewById<TextView>(R.id.tvActiveClientsDetail).text =
            data.system.activeClients?.toString() ?: "--"
        view.findViewById<TextView>(R.id.tvConnectedSensorsDetail).text =
            data.system.totalConnectedDevices?.toString() ?: "--"

        // ✅ LoRa Bilgileri
        view.findViewById<TextView>(R.id.tvLoraFrequency).text =
            data.lora.frequency?.takeIf { it.isNotEmpty() } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraBandwidth).text =
            data.lora.bandwidth?.takeIf { it.isNotEmpty() } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraSpreadingFactor).text =
            data.lora.spreadingFactor?.takeIf { it.isNotEmpty() } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraCodingRate).text =
            data.lora.codingRate?.let { "4/$it" } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraTxPower).text =
            data.lora.txPower?.let { "$it dBm" } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraSyncWord).text =
            data.lora.syncWord?.let { "0x${it.uppercase()}" } ?: "--"
        view.findViewById<TextView>(R.id.tvLoraPreamble).text =
            data.lora.preambleLength?.toString() ?: "--"

        val lastRssi = data.alerts.firstOrNull()?.signalStrength
        view.findViewById<TextView>(R.id.tvLoraRssi).text =
            lastRssi?.let { "$it dBm" } ?: "--"

        // Switch ve slider'ı güncelle
        if (!isUserInteraction) {
            switchBuzzer.isEnabled = true
            switchBuzzer.isChecked = data.system.buzzerEnabled
            sliderBuzzerDuration.value = data.system.buzzerDuration.toFloat()
            tvBuzzerDuration.text = "${data.system.buzzerDuration} saniye"
            sliderBuzzerDuration.isEnabled = data.system.buzzerEnabled
            tvBuzzerDuration.alpha = if (data.system.buzzerEnabled) 1.0f else 0.5f
        }
    }

    private fun saveSettings() {
        lifecycleScope.launch {
            try {
                val enabledSuccess = ConnectionManager.setBuzzerEnabled(switchBuzzer.isChecked)
                val durationSuccess = ConnectionManager.setBuzzerDuration(sliderBuzzerDuration.value.toInt())

                if (enabledSuccess && durationSuccess) {
                    Toast.makeText(context, "Ayarlar kaydedildi", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Ayarlar kaydedilemedi", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
}