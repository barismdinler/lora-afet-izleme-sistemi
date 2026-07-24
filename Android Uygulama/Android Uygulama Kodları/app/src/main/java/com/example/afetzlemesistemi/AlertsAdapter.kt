package com.example.afetzlemesistemi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class AlertsAdapter(private var alerts: List<Alert>) : RecyclerView.Adapter<AlertsAdapter.AlertViewHolder>() {

    class AlertViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivAlertIcon: ImageView = view.findViewById(R.id.ivAlertIcon)
        val tvAlertType: TextView = view.findViewById(R.id.tvAlertType)
        val tvDeviceId: TextView = view.findViewById(R.id.tvDeviceId)
        val tvAlertId: TextView = view.findViewById(R.id.tvAlertId)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
        val ivSignal: ImageView = view.findViewById(R.id.ivSignal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_alert, parent, false)
        return AlertViewHolder(view)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        val alert = alerts[position]

        holder.tvAlertType.text = when(alert.type) {
            AlertType.EARTHQUAKE -> "Deprem"
            AlertType.FIRE -> "Yangın"
            AlertType.FLOOD -> "Sel"
            AlertType.LANDSLIDE -> "Heyelan"
        }

        val iconRes = when(alert.type) {
            AlertType.EARTHQUAKE -> R.drawable.ic_earthquake
            AlertType.FIRE -> R.drawable.ic_fire
            AlertType.FLOOD -> R.drawable.ic_wave
            AlertType.LANDSLIDE -> R.drawable.ic_wifi
        }
        holder.ivAlertIcon.setImageResource(iconRes)

        // ✅ Cihaz ID
        holder.tvDeviceId.text = "Cihaz: ${alert.deviceId}"

        // ✅ Alert ID - Her zaman göster
        holder.tvAlertId.text = "ID: ${alert.id}"

        if (alert.gpsValid && alert.time.isNotEmpty()) {
            holder.tvTime.text = "Saat: ${alert.time}"
        } else {
            holder.tvTime.text = "Saat: --"
        }

        updateSignalIcon(holder.ivSignal, alert.signalStrength)

        holder.itemView.setOnClickListener {
            (it.context as? MainActivity)?.showAlertDetail()
        }
    }

    private fun updateSignalIcon(imageView: ImageView, rssi: Int) {
        val iconRes = when {
            rssi >= -50 -> R.drawable.ic_signal_4
            rssi >= -70 -> R.drawable.ic_signal_3
            rssi >= -85 -> R.drawable.ic_signal_2
            else -> R.drawable.ic_signal_1
        }
        imageView.setImageResource(iconRes)
    }

    override fun getItemCount() = alerts.size

    fun updateAlerts(newAlerts: List<Alert>) {
        alerts = newAlerts
        notifyDataSetChanged()
    }
}