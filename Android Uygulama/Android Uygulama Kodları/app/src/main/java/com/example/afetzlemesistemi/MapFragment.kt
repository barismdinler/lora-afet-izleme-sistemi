package com.example.afetzlemesistemi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import androidx.fragment.app.Fragment
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.material.button.MaterialButton
import androidx.core.content.ContextCompat

class MapFragment : Fragment(), OnMapReadyCallback {
    private var mapView: MapView? = null
    private var btnMapType: MaterialButton? = null
    private var btnAlertType: MaterialButton? = null
    private var btnDateRange: MaterialButton? = null
    private var googleMap: GoogleMap? = null
    private var currentMapType = GoogleMap.MAP_TYPE_HYBRID
    private var autoFocusEnabled = true
    private var selectedAlertType: AlertType? = null

    private val dataUpdateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateMarkers()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View? {
        val view = inflater.inflate(R.layout.fragment_map, container, false)
        mapView = view.findViewById(R.id.mapView)
        btnMapType = view.findViewById(R.id.btnMapType)
        btnAlertType = view.findViewById(R.id.btnAlertType)
        btnDateRange = view.findViewById(R.id.btnDateRange)

        mapView?.onCreate(savedInstanceState)
        mapView?.getMapAsync(this)

        btnMapType?.setOnClickListener { showMapTypeMenu() }
        btnAlertType?.setOnClickListener { showAlertTypeMenu() }
        btnDateRange?.setOnClickListener { showDateRangeMenu() }

        val checkboxAutoFocus = view.findViewById<com.google.android.material.checkbox.MaterialCheckBox>(R.id.checkboxAutoFocus)
        checkboxAutoFocus.setOnCheckedChangeListener { _, isChecked ->
            autoFocusEnabled = isChecked
            if (isChecked) updateMarkers()
        }

        return view
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
        val filter = IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED")
        ContextCompat.registerReceiver(
            requireContext(),
            dataUpdateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateMarkers()
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
        try {
            requireContext().unregisterReceiver(dataUpdateReceiver)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onMapReady(map: GoogleMap) {
        googleMap = map
        googleMap?.mapType = currentMapType
        googleMap?.uiSettings?.isRotateGesturesEnabled = false

        applyDarkMode()

        val turkey = LatLng(39.0, 35.0)
        googleMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(turkey, 6f))

        updateMarkers()
    }

    private fun applyDarkMode() {
        try {
            googleMap?.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(
                    requireContext(),
                    R.raw.map_style_dark
                )
            )
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateMarkers() {
        val data = DataRepository.getData()
        googleMap?.clear()

        if (data == null) return

        // Filtrelenmiş uyarıları al
        val filteredAlerts = if (selectedAlertType != null) {
            data.alerts.filter { it.type == selectedAlertType }
        } else {
            data.alerts
        }

        // Her uyarı için marker ekle
        filteredAlerts.forEach { alert ->
            if (alert.latitude != 0.0 && alert.longitude != 0.0) {
                val position = LatLng(alert.latitude, alert.longitude)

                val markerColor = when(alert.type) {
                    AlertType.EARTHQUAKE -> BitmapDescriptorFactory.HUE_ORANGE
                    AlertType.FIRE -> BitmapDescriptorFactory.HUE_RED
                    AlertType.FLOOD -> BitmapDescriptorFactory.HUE_BLUE
                    AlertType.LANDSLIDE -> BitmapDescriptorFactory.HUE_VIOLET
                }

                val markerTitle = when(alert.type) {
                    AlertType.EARTHQUAKE -> "Deprem"
                    AlertType.FIRE -> "Yangın"
                    AlertType.FLOOD -> "Sel"
                    AlertType.LANDSLIDE -> "Heyelan"
                }

                val snippetText = if (alert.gpsValid && alert.time.isNotEmpty()) {
                    "Cihaz: ${alert.deviceId} | Saat: ${alert.time} | RSSI: ${alert.signalStrength} dBm"
                } else {
                    "Cihaz: ${alert.deviceId} | ID: ${alert.id} | RSSI: ${alert.signalStrength} dBm"
                }

                googleMap?.addMarker(
                    MarkerOptions()
                        .position(position)
                        .title(markerTitle)
                        .snippet(snippetText)
                        .icon(BitmapDescriptorFactory.defaultMarker(markerColor))
                )
            }
        }

        if (autoFocusEnabled && filteredAlerts.isNotEmpty()) {
            val latestAlert = filteredAlerts.first()  // İlk eleman en son gelen
            if (latestAlert.latitude != 0.0 && latestAlert.longitude != 0.0) {
                val position = LatLng(latestAlert.latitude, latestAlert.longitude)
                googleMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 17f))
            }
        }
    }

    private fun showMapTypeMenu() {
        val popup = PopupMenu(requireContext(), btnMapType)
        popup.menu.add(0, GoogleMap.MAP_TYPE_HYBRID, 0, "Uydu")
        popup.menu.add(0, GoogleMap.MAP_TYPE_NORMAL, 1, "Normal")
        popup.menu.add(0, GoogleMap.MAP_TYPE_TERRAIN, 2, "Arazi")
        popup.menu.add(0, GoogleMap.MAP_TYPE_SATELLITE, 3, "Uydu (Sadece)")

        popup.setOnMenuItemClickListener { item ->
            currentMapType = item.itemId
            googleMap?.mapType = currentMapType
            true
        }
        popup.show()
    }

    private fun showAlertTypeMenu() {
        val popup = PopupMenu(requireContext(), btnAlertType)
        popup.menu.add(0, 0, 0, "Tümü")
        popup.menu.add(0, 1, 1, "Deprem")
        popup.menu.add(0, 2, 2, "Yangın")
        popup.menu.add(0, 3, 3, "Sel")
        popup.menu.add(0, 4, 4, "Heyelan")

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                0 -> {
                    selectedAlertType = null
                    btnAlertType?.text = "Afet Türü"
                }
                1 -> {
                    selectedAlertType = AlertType.EARTHQUAKE
                    btnAlertType?.text = "Deprem"
                }
                2 -> {
                    selectedAlertType = AlertType.FIRE
                    btnAlertType?.text = "Yangın"
                }
                3 -> {
                    selectedAlertType = AlertType.FLOOD
                    btnAlertType?.text = "Sel"
                }
                4 -> {
                    selectedAlertType = AlertType.LANDSLIDE
                    btnAlertType?.text = "Heyelan"
                }
            }
            updateMarkers()
            true
        }
        popup.show()
    }

    private fun showDateRangeMenu() {
        val popup = PopupMenu(requireContext(), btnDateRange)
        popup.menu.add(0, 0, 0, "Tümü")
        popup.menu.add(0, 1, 1, "Son 24 Saat")
        popup.menu.add(0, 2, 2, "Son 7 Gün")
        popup.menu.add(0, 3, 3, "Son 30 Gün")

        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                0 -> btnDateRange?.text = "Tarih"
                1 -> btnDateRange?.text = "Son 24 Saat"
                2 -> btnDateRange?.text = "Son 7 Gün"
                3 -> btnDateRange?.text = "Son 30 Gün"
            }
            // Tarih filtreleme şimdilik sadece UI
            true
        }
        popup.show()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDestroy()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }
}