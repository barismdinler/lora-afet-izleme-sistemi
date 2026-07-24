package com.example.afetzlemesistemi

import android.graphics.PorterDuff
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.*
import java.net.HttpURLConnection
import java.net.URL
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter

class DevicesFragment : Fragment() {

    private lateinit var baseStationCard: View
    private lateinit var tvBaseStationId: TextView
    private lateinit var tvBaseStationDeviceId: TextView
    private lateinit var tvConnectedUsers: TextView
    private lateinit var tvConnectedSensors: TextView
    private lateinit var btnBaseStationOptions: ImageButton
    private lateinit var tvConnectionStatus: TextView
    private lateinit var ivWifiIcon: ImageView
    private lateinit var tvConnectionSeparator: TextView
    private lateinit var ivEthernetIcon: ImageView
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DevicesAdapter

    private val dataUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateUI()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_devices, container, false)

        initializeBaseStationViews(view)
        setupBaseStationListeners()

        recyclerView = view.findViewById(R.id.recyclerViewDevices)
        recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = DevicesAdapter(emptyList())
        recyclerView.adapter = adapter

        updateUI()

        return view
    }

    override fun onResume() {
        super.onResume()
        val filter = IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED")
        requireContext().registerReceiver(dataUpdateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        updateUI()
    }

    override fun onPause() {
        super.onPause()
        try {
            requireContext().unregisterReceiver(dataUpdateReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun initializeBaseStationViews(view: View) {
        baseStationCard = view.findViewById(R.id.baseStationCard)
        tvBaseStationId = baseStationCard.findViewById(R.id.tvBaseStationId)
        tvBaseStationDeviceId = baseStationCard.findViewById(R.id.tvBaseStationDeviceId)
        tvConnectedUsers = baseStationCard.findViewById(R.id.tvConnectedUsers)
        tvConnectedSensors = baseStationCard.findViewById(R.id.tvConnectedSensors)
        btnBaseStationOptions = baseStationCard.findViewById(R.id.btnBaseStationOptions)
        tvConnectionStatus = baseStationCard.findViewById(R.id.tvConnectionStatus)
        ivWifiIcon = baseStationCard.findViewById(R.id.ivWifiIcon)
        tvConnectionSeparator = baseStationCard.findViewById(R.id.tvConnectionSeparator)
        ivEthernetIcon = baseStationCard.findViewById(R.id.ivEthernetIcon)
    }

    private fun setupBaseStationListeners() {
        baseStationCard.setOnClickListener {
            (requireActivity() as? MainActivity)?.showBaseStationDetail()
        }

        btnBaseStationOptions.setOnClickListener {
            showBaseStationOptionsMenu(it)
        }
    }

    private fun updateUI() {
        val data = DataRepository.getData()

        if (data == null || !ConnectionManager.isConnected) {
            showNoConnection()
            adapter.updateDevices(emptyList())
        } else {
            tvBaseStationDeviceId.text = data.system.deviceId ?: "--"
            tvConnectedUsers.text = "Bağlı Kullanıcı: ${data.system.activeClients ?: 0}"
            tvConnectedSensors.text = "Sensör İstasyonları: ${data.devices.size}"

            val currentIp = ConnectionManager.currentIp
            val wifiConnected = currentIp == data.system.wifiIp && data.system.wifiConnected
            val ethernetConnected = currentIp == data.system.ethernetIp && data.system.ethernetConnected

            updateConnectionStatus(wifiConnected, ethernetConnected)

            // Sensör istasyonlarını listele
            adapter.updateDevices(data.devices)
        }
    }

    private fun showNoConnection() {
        tvBaseStationId.text = "Base Station"
        tvBaseStationDeviceId.text = "--"
        tvConnectedUsers.text = "Bağlı Kullanıcı: --"
        tvConnectedSensors.text = "Sensör İstasyonları: --"

        tvConnectionStatus.text = "Bağlı Değil"
        tvConnectionStatus.setTextColor(android.graphics.Color.parseColor("#FF9800"))

        ivWifiIcon.visibility = View.VISIBLE
        ivWifiIcon.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)

        tvConnectionSeparator.visibility = View.VISIBLE
        tvConnectionSeparator.text = "-"
        tvConnectionSeparator.setTextColor(android.graphics.Color.parseColor("#FF9800"))

        ivEthernetIcon.visibility = View.VISIBLE
        ivEthernetIcon.setColorFilter(android.graphics.Color.parseColor("#FF9800"), PorterDuff.Mode.SRC_IN)
    }

    private fun updateConnectionStatus(wifiConnected: Boolean, ethernetConnected: Boolean) {
        val isConnected = wifiConnected || ethernetConnected

        if (!isConnected) {
            showNoConnection()
            return
        }

        tvConnectionStatus.text = "Bağlı"
        tvConnectionStatus.setTextColor(android.graphics.Color.parseColor("#4CAF50"))

        when {
            wifiConnected && !ethernetConnected -> {
                ivWifiIcon.visibility = View.VISIBLE
                ivWifiIcon.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
                tvConnectionSeparator.visibility = View.GONE
                ivEthernetIcon.visibility = View.GONE
            }
            !wifiConnected && ethernetConnected -> {
                ivWifiIcon.visibility = View.GONE
                tvConnectionSeparator.visibility = View.GONE
                ivEthernetIcon.visibility = View.VISIBLE
                ivEthernetIcon.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
            }
            wifiConnected && ethernetConnected -> {
                ivWifiIcon.visibility = View.VISIBLE
                ivWifiIcon.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
                tvConnectionSeparator.visibility = View.VISIBLE
                tvConnectionSeparator.text = "-"
                tvConnectionSeparator.setTextColor(android.graphics.Color.parseColor("#4CAF50"))
                ivEthernetIcon.visibility = View.VISIBLE
                ivEthernetIcon.setColorFilter(android.graphics.Color.parseColor("#4CAF50"), PorterDuff.Mode.SRC_IN)
            }
        }
    }

    private fun showBaseStationOptionsMenu(view: View) {
        val popup = PopupMenu(requireContext(), view)
        popup.menu.add(0, 1, 0, "Yenile")
        popup.menu.add(0, 2, 1, "Ayarlar")
        popup.menu.add(0, 3, 2, "Yeniden Başlat")

        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                1 -> {
                    Toast.makeText(context, "Veriler yenileniyor...", Toast.LENGTH_SHORT).show()
                    updateUI()
                    true
                }
                2 -> {
                    Toast.makeText(context, "Ayarlar sayfası yakında eklenecek", Toast.LENGTH_SHORT).show()
                    true
                }
                3 -> {
                    Toast.makeText(context, "Base Station yeniden başlatılıyor...", Toast.LENGTH_SHORT).show()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            val activeIP = ConnectionManager.currentIp ?: return@launch
                            val url = URL("http://$activeIP/api/restart")
                            val connection = url.openConnection() as HttpURLConnection
                            connection.requestMethod = "POST"
                            connection.disconnect()

                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Yeniden başlatıldı", Toast.LENGTH_SHORT).show()
                            }
                        } catch (e: Exception) {
                            withContext(Dispatchers.Main) {
                                Toast.makeText(context, "Yeniden başlatma başarısız", Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                    true
                }
                else -> false
            }
        }
        popup.show()
    }
}