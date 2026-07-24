package com.example.afetzlemesistemi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import androidx.core.content.ContextCompat

class DeviceDetailFragment : Fragment(), OnMapReadyCallback {

    private var currentDevice: Device? = null
    private var googleMap: GoogleMap? = null
    private lateinit var mapView: MapView

    private var deviceLastSeenTime: Long = 0
    private var deviceFirstSeenAppTime: Long = 0
    private var deviceLastSeenServerTime: Long = 0
    private lateinit var tvDeviceId: TextView
    private lateinit var tvLastConnection: TextView
    private lateinit var ivSignal: ImageView
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView
    private lateinit var layoutAlertHistory: LinearLayout
    private lateinit var btnDelete: MaterialButton

    private val dataUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateUI()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_device_detail, container, false)

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        tvDeviceId = view.findViewById(R.id.tvDeviceIdDetailPage)
        tvLastConnection = view.findViewById(R.id.tvLastConnection)
        ivSignal = view.findViewById(R.id.ivSignalDeviceDetail)
        tvLatitude = view.findViewById(R.id.tvLatitudeDevice)
        tvLongitude = view.findViewById(R.id.tvLongitudeDevice)
        layoutAlertHistory = view.findViewById(R.id.layoutAlertHistory)
        btnDelete = view.findViewById(R.id.btnDeleteDevice)
        mapView = view.findViewById(R.id.mapViewDeviceDetail)

        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this)

        toolbar.setNavigationOnClickListener {
            (requireActivity() as? MainActivity)?.goBack()
        }

        btnDelete.setOnClickListener {
            deleteDevice()
        }

        updateUI()

        return view
    }

    override fun onResume() {
        super.onResume()
        mapView.onResume()
        val filter = IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED")
        ContextCompat.registerReceiver(
            requireContext(),
            dataUpdateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        view?.postDelayed(object : Runnable {
            override fun run() {
                if (isResumed) {
                    updateLastSeenText()
                    view?.postDelayed(this, 1000)
                }
            }
        }, 1000)

        updateUI()
    }

    override fun onPause() {
        super.onPause()
        mapView.onPause()
        try {
            requireContext().unregisterReceiver(dataUpdateReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap?.mapType = GoogleMap.MAP_TYPE_HYBRID
        googleMap?.uiSettings?.isRotateGesturesEnabled = false
        googleMap?.uiSettings?.isScrollGesturesEnabled = false
        googleMap?.uiSettings?.isZoomGesturesEnabled = false
        googleMap?.uiSettings?.isTiltGesturesEnabled = false
        updateMapMarker()
    }

    private fun updateUI() {
        val data = DataRepository.getData()

        if (data == null || data.devices.isEmpty()) {
            return
        }

        // İlk cihazı göster
        currentDevice = data.devices.firstOrNull()
        currentDevice?.let { device ->

            tvDeviceId.text = device.name

            if (deviceFirstSeenAppTime == 0L || deviceLastSeenServerTime != device.lastSeen) {
                deviceFirstSeenAppTime = System.currentTimeMillis()
                deviceLastSeenServerTime = device.lastSeen
            }

            updateLastSeenText()
            // Sinyal
            updateSignalIcon(ivSignal, device.signalStrength)

            // Bu cihaza ait son uyarıyı bul
            val deviceAlerts = data.alerts.filter { it.deviceId == device.id }
            val lastAlert = deviceAlerts.firstOrNull()

            // Konum bilgisi
            if (lastAlert != null && lastAlert.latitude != 0.0 && lastAlert.longitude != 0.0) {
                tvLatitude.text = String.format("%.6f", lastAlert.latitude)
                tvLongitude.text = String.format("%.6f", lastAlert.longitude)
                updateMapMarker()
            } else {
                tvLatitude.text = "--"
                tvLongitude.text = "--"
            }

            // Son 10 uyarı geçmişi
            updateAlertHistory(deviceAlerts.take(10))
        }
    }

    private fun updateLastSeenText() {
        if (deviceFirstSeenAppTime == 0L) {
            tvLastConnection.text = "--"
            return
        }

        val currentTime = System.currentTimeMillis()
        val diffMs = currentTime - deviceFirstSeenAppTime
        val diffSeconds = diffMs / 1000

        val text = when {
            diffSeconds < 60 -> "${diffSeconds} saniye önce"
            diffSeconds < 3600 -> "${diffSeconds / 60} dakika önce"
            diffSeconds < 86400 -> "${diffSeconds / 3600} saat önce"
            else -> "${diffSeconds / 86400} gün önce"
        }

        tvLastConnection.text = text
    }

    private fun updateMapMarker() {
        val data = DataRepository.getData()
        val device = currentDevice ?: return

        val deviceAlerts = data?.alerts?.filter { it.deviceId == device.id } ?: emptyList()
        val lastAlert = deviceAlerts.firstOrNull()

        if (lastAlert != null && lastAlert.latitude != 0.0 && lastAlert.longitude != 0.0) {
            val position = LatLng(lastAlert.latitude, lastAlert.longitude)
            googleMap?.clear()
            googleMap?.addMarker(MarkerOptions().position(position).title("Cihaz Konumu"))
            googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
        }
    }

    private fun updateAlertHistory(alerts: List<Alert>) {
        layoutAlertHistory.removeAllViews()

        if (alerts.isEmpty()) {
            val emptyText = TextView(context).apply {
                text = "Bu cihaz için uyarı geçmişi yok"
                textSize = 14f
                setTextColor(android.graphics.Color.parseColor("#808080"))
                setPadding(16, 16, 16, 16)
            }
            layoutAlertHistory.addView(emptyText)
            return
        }

        alerts.forEachIndexed { index, alert ->
            val container = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
                setPadding(0, 8, 0, 8)
            }

            val color = when(alert.type) {
                AlertType.EARTHQUAKE -> "#FF9800"
                AlertType.FIRE -> "#F44336"
                AlertType.FLOOD -> "#2196F3"
                AlertType.LANDSLIDE -> "#9C27B0"
            }

            val border = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(4, LinearLayout.LayoutParams.MATCH_PARENT).apply {
                    setMargins(0, 0, 12, 0)
                }
                setBackgroundColor(android.graphics.Color.parseColor(color))
            }

            val textContainer = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            }

            val typeText = when(alert.type) {
                AlertType.EARTHQUAKE -> "Deprem"
                AlertType.FIRE -> "Yangın"
                AlertType.FLOOD -> "Sel"
                AlertType.LANDSLIDE -> "Heyelan"
            }

            val text1 = TextView(context).apply {
                text = typeText
                textSize = 14f
                setTextColor(android.graphics.Color.WHITE)
            }

            val text2 = TextView(context).apply {
                text = "ID: ${alert.id}"
                textSize = 12f
                setTextColor(android.graphics.Color.parseColor("#808080"))
            }

            textContainer.addView(text1)
            textContainer.addView(text2)

            container.addView(border)
            container.addView(textContainer)

            layoutAlertHistory.addView(container)

            if (index < alerts.size - 1) {
                val divider = View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        1
                    ).apply {
                        setMargins(0, 4, 0, 4)
                    }
                    setBackgroundColor(android.graphics.Color.parseColor("#2C3539"))
                }
                layoutAlertHistory.addView(divider)
            }
        }
    }

    private fun updateSignalIcon(imageView: ImageView, rssi: Int) {
        val iconRes = when {
            rssi >= -60 -> R.drawable.ic_signal_4
            rssi >= -80 -> R.drawable.ic_signal_3
            rssi >= -100 -> R.drawable.ic_signal_2
            else -> R.drawable.ic_signal_1
        }
        imageView.setImageResource(iconRes)
    }

    private fun deleteDevice() {
        val deviceId = currentDevice?.id ?: return

        lifecycleScope.launch {
            try {
                val success = ConnectionManager.deleteDevice(deviceId)
                if (success) {
                    Toast.makeText(context, "Cihaz silindi", Toast.LENGTH_SHORT).show()
                    (requireActivity() as? MainActivity)?.goBack()
                } else {
                    Toast.makeText(context, "Cihaz silinemedi", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                e.printStackTrace()
                Toast.makeText(context, "Hata: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView.onLowMemory()
    }
}