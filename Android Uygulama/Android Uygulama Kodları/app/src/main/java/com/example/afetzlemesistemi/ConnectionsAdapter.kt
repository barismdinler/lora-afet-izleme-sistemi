package com.example.afetzlemesistemi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ConnectionsAdapter(
    private var connections: List<ConnectionConfig>,
    private val onSelectClick: (ConnectionConfig, Boolean) -> Unit,
    private val onDeleteClick: (ConnectionConfig) -> Unit
) : RecyclerView.Adapter<ConnectionsAdapter.ConnectionViewHolder>() {

    class ConnectionViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivDragHandle: ImageView = view.findViewById(R.id.ivDragHandle)
        val checkboxSelect: CheckBox = view.findViewById(R.id.checkboxSelect)
        val tvConnectionName: TextView = view.findViewById(R.id.tvConnectionName)
        val tvIpAddress: TextView = view.findViewById(R.id.tvIpAddress)
        val tvPort: TextView = view.findViewById(R.id.tvPort)
        val tvDefault: TextView = view.findViewById(R.id.tvDefault)
        val btnDelete: ImageButton = view.findViewById(R.id.btnDelete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ConnectionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_connection, parent, false)
        return ConnectionViewHolder(view)
    }

    override fun onBindViewHolder(holder: ConnectionViewHolder, position: Int) {
        val connection = connections[position]

        holder.tvConnectionName.text = connection.name
        holder.tvIpAddress.text = connection.ipAddress
        holder.tvPort.text = "Port: ${connection.port}"
        holder.checkboxSelect.isChecked = connection.isSelected

        // Varsayılan göster
        if (connection.isDefault) {
            holder.tvDefault.visibility = View.VISIBLE
        } else {
            holder.tvDefault.visibility = View.GONE
        }

        // Seçili olanları silmeye izin verme
        if (connection.isSelected) {
            holder.btnDelete.isEnabled = false
            holder.btnDelete.alpha = 0.3f
        } else {
            holder.btnDelete.isEnabled = true
            holder.btnDelete.alpha = 1.0f
        }

        holder.checkboxSelect.setOnCheckedChangeListener(null)  // Eski listener'ı temizle
        holder.checkboxSelect.setOnCheckedChangeListener { _, isChecked ->
            onSelectClick(connection, isChecked)
        }

        // Sil butonu
        holder.btnDelete.setOnClickListener {
            if (!connection.isSelected) {
                onDeleteClick(connection)
            }
        }
    }

    override fun getItemCount() = connections.size

    fun updateConnections(newConnections: List<ConnectionConfig>) {
        connections = newConnections
        notifyDataSetChanged()
    }

    fun moveItem(fromPosition: Int, toPosition: Int) {
        val mutableList = connections.toMutableList()
        val item = mutableList.removeAt(fromPosition)
        mutableList.add(toPosition, item)
        connections = mutableList
        notifyItemMoved(fromPosition, toPosition)
    }

    fun getCurrentConnections(): List<ConnectionConfig> {
        return connections
    }
}