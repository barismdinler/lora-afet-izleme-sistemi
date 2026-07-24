package com.example.afetzlemesistemi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class DevicesAdapter(private var devices: List<Device>) : RecyclerView.Adapter<DevicesAdapter.DeviceViewHolder>() {

    class DeviceViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvDeviceId: TextView = view.findViewById(R.id.tvDeviceId)
        val tvLastAlert: TextView = view.findViewById(R.id.tvLastAlert)
        val tvLocation: TextView = view.findViewById(R.id.tvLocation)
        val ivSignal: ImageView = view.findViewById(R.id.ivSignal)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeviceViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_device, parent, false)
        return DeviceViewHolder(view)
    }

    override fun onBindViewHolder(holder: DeviceViewHolder, position: Int) {
        val device = devices[position]

        holder.tvDeviceId.text = device.name

        // Son uyarı zamanı
        if (device.lastAlertTime != null && device.lastAlertTime.isNotEmpty()) {
            holder.tvLastAlert.visibility = View.VISIBLE
            holder.tvLastAlert.text = "Son Uyarı: ${device.lastAlertTime}"
        } else {
            holder.tvLastAlert.visibility = View.GONE
        }

        // RSSI bilgisi
        holder.tvLocation.text = "RSSI: ${device.signalStrength} dBm"

        updateSignalIcon(holder.ivSignal, device.signalStrength)

        holder.itemView.setOnClickListener {
            (it.context as? MainActivity)?.showDeviceDetail()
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

    override fun getItemCount() = devices.size

    fun updateDevices(newDevices: List<Device>) {
        devices = newDevices
        notifyDataSetChanged()
    }
}