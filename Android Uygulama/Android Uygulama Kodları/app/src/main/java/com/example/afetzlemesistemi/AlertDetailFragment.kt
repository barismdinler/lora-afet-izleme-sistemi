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

class AlertDetailFragment : Fragment(), OnMapReadyCallback {

    private lateinit var mapView: MapView
    private var googleMap: GoogleMap? = null
    private var currentAlert: Alert? = null

    private lateinit var leftBorder: View
    private lateinit var ivAlertIcon: ImageView
    private lateinit var tvAlertType: TextView
    private lateinit var tvAlertTime: TextView
    private lateinit var tvDeviceId: TextView
    private lateinit var tvAlertIdDetail: TextView

    private lateinit var ivSignal: ImageView
    private lateinit var tvLatitude: TextView
    private lateinit var tvLongitude: TextView
    private lateinit var btnDelete: MaterialButton

    private val dataUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateUI()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_alert_detail, container, false)

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        leftBorder = view.findViewById(R.id.leftBorderDetail)
        ivAlertIcon = view.findViewById(R.id.ivAlertIconDetail)
        tvAlertType = view.findViewById(R.id.tvAlertTypeDetail)
        tvAlertIdDetail = view.findViewById(R.id.tvAlertIdDetail)
        tvAlertTime = view.findViewById(R.id.tvAlertTime)
        tvDeviceId = view.findViewById(R.id.tvDeviceIdDetail)
        ivSignal = view.findViewById(R.id.ivSignalDetail)
        tvLatitude = view.findViewById(R.id.tvLatitude)
        tvLongitude = view.findViewById(R.id.tvLongitude)
        btnDelete = view.findViewById(R.id.btnDeleteAlert)

        mapView = view.findViewById(R.id.mapViewDetail)
        mapView.onCreate(savedInstanceState)
        mapView.getMapAsync(this)

        toolbar.setNavigationOnClickListener {
            (requireActivity() as? MainActivity)?.goBack()
        }

        btnDelete.setOnClickListener {
            deleteAlert()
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

        if (data == null || data.alerts.isEmpty()) {
            return
        }

        currentAlert = data.alerts.firstOrNull()
        currentAlert?.let { alert ->

            // Renk ve ikon
            val (color, icon) = when(alert.type) {
                AlertType.EARTHQUAKE -> Pair("#FF9800", R.drawable.ic_earthquake)
                AlertType.FIRE -> Pair("#F44336", R.drawable.ic_fire)
                AlertType.FLOOD -> Pair("#2196F3", R.drawable.ic_wave)
                AlertType.LANDSLIDE -> Pair("#9C27B0", R.drawable.ic_wifi)
            }

            leftBorder.setBackgroundColor(android.graphics.Color.parseColor(color))
            ivAlertIcon.setImageResource(icon)

            // Tip
            tvAlertType.text = when(alert.type) {
                AlertType.EARTHQUAKE -> "Deprem"
                AlertType.FIRE -> "Yangın"
                AlertType.FLOOD -> "Sel"
                AlertType.LANDSLIDE -> "Heyelan"
            }

            tvAlertIdDetail.text = "ID: ${alert.id}"

            if (alert.gpsValid && alert.time.isNotEmpty()) {
                tvAlertTime.text = "Saat: ${alert.time}"
            } else {
                tvAlertTime.text = "Saat: --"
            }

            // Cihaz
            tvDeviceId.text = alert.deviceId

            // Sinyal
            updateSignalIcon(ivSignal, alert.signalStrength)

            // Konum
            if (alert.latitude != 0.0 && alert.longitude != 0.0) {
                tvLatitude.text = String.format("%.6f", alert.latitude)
                tvLongitude.text = String.format("%.6f", alert.longitude)
                updateMapMarker()
            } else {
                tvLatitude.text = "--"
                tvLongitude.text = "--"
            }
        }
    }

    private fun updateMapMarker() {
        currentAlert?.let { alert ->
            if (alert.latitude != 0.0 && alert.longitude != 0.0) {
                val position = LatLng(alert.latitude, alert.longitude)
                googleMap?.clear()
                googleMap?.addMarker(MarkerOptions().position(position).title("Uyarı Konumu"))
                googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
            }
        }
    }

    private fun updateSignalIcon(imageView: ImageView, rssi: Int) {
        // LoRa RSSI: -30 (mükemmel) to -120 (çok zayıf)
        val iconRes = when {
            rssi >= -60 -> R.drawable.ic_signal_4  // Mükemmel
            rssi >= -80 -> R.drawable.ic_signal_3  // İyi
            rssi >= -100 -> R.drawable.ic_signal_2 // Orta
            else -> R.drawable.ic_signal_1         // Zayıf
        }
        imageView.setImageResource(iconRes)
    }

    private fun deleteAlert() {
        val alertId = currentAlert?.id ?: return

        lifecycleScope.launch {
            try {
                val success = ConnectionManager.deleteAlert(alertId)
                if (success) {
                    Toast.makeText(context, "Uyarı silindi", Toast.LENGTH_SHORT).show()
                    (requireActivity() as? MainActivity)?.goBack()
                } else {
                    Toast.makeText(context, "Uyarı silinemedi", Toast.LENGTH_SHORT).show()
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