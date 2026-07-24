package com.example.afetzlemesistemi

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import android.widget.TextView
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText

class ConnectionSettingsFragment : Fragment() {

    private lateinit var actvConnectionType: AutoCompleteTextView
    private lateinit var etIpAddress: TextInputEditText
    private lateinit var etPort: TextInputEditText
    private lateinit var btnAdd: MaterialButton
    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ConnectionsAdapter

    private var isWifiMode = true


    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_connection_settings, container, false)

        val toolbar = view.findViewById<MaterialToolbar>(R.id.toolbar)
        actvConnectionType = view.findViewById(R.id.actvConnectionType)
        etIpAddress = view.findViewById(R.id.etIpAddress)
        etPort = view.findViewById(R.id.etPort)
        btnAdd = view.findViewById(R.id.btnAdd)
        recyclerView = view.findViewById(R.id.recyclerViewConnections)

        etIpAddress.inputType = android.text.InputType.TYPE_CLASS_PHONE

        toolbar.setNavigationOnClickListener {
            (requireActivity() as? MainActivity)?.goBack()
        }

        setupDropdown()
        setupRecyclerView()
        loadConnections()

        btnAdd.setOnClickListener {
            addConnection()
        }

        return view
    }

    private fun setupDropdown() {
        val types = arrayOf("WiFi", "Ethernet")
        val adapter = android.widget.ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            types
        )
        actvConnectionType.setAdapter(adapter)
        actvConnectionType.setText("WiFi", false)
    }

    private fun updateConnectionStatus() {
        view?.postDelayed({
            if (isAdded) {
                val statusText = if (ConnectionManager.isConnected) {
                    "✅ Bağlı: ${ConnectionManager.currentIp}"
                } else {
                    "❌ Bağlantı yok"
                }
                // Toast yerine toolbar subtitle kullanabilirsin
                view?.findViewById<MaterialToolbar>(R.id.toolbar)?.subtitle = statusText

                // 2 saniye sonra tekrar kontrol et
                updateConnectionStatus()
            }
        }, 2000)
    }


    private fun setupRecyclerView() {
        adapter = ConnectionsAdapter(
            connections = emptyList(),
            onSelectClick = { connection, isChecked ->
                selectConnection(connection, isChecked)
            },
            onDeleteClick = { connection ->
                deleteConnection(connection)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // Drag & Drop için ItemTouchHelper
        val itemTouchHelper = ItemTouchHelper(object : ItemTouchHelper.SimpleCallback(
            ItemTouchHelper.UP or ItemTouchHelper.DOWN,
            0
        ) {
            override fun onMove(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder,
                target: RecyclerView.ViewHolder
            ): Boolean {
                val fromPosition = viewHolder.adapterPosition
                val toPosition = target.adapterPosition
                adapter.moveItem(fromPosition, toPosition)
                return true
            }

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                // Swipe kullanmıyoruz
            }

            override fun clearView(
                recyclerView: RecyclerView,
                viewHolder: RecyclerView.ViewHolder
            ) {
                super.clearView(recyclerView, viewHolder)
                // Sıralama değiştiğinde kaydet
                saveConnectionOrder()
            }
        })

        itemTouchHelper.attachToRecyclerView(recyclerView)
    }

    private fun loadConnections() {
        val connections = PreferencesManager.getConnections(requireContext())
        adapter.updateConnections(connections)
    }

    private fun addConnection() {
        val name = actvConnectionType.text.toString().trim()
        val ip = etIpAddress.text.toString().trim()
        val portStr = etPort.text.toString().trim()

        if (name.isEmpty()) {
            Toast.makeText(context, "Bağlantı tipi seçin", Toast.LENGTH_SHORT).show()
            return
        }

        if (ip.isEmpty()) {
            Toast.makeText(context, "IP adresi boş olamaz", Toast.LENGTH_SHORT).show()
            return
        }

        if (portStr.isEmpty()) {
            Toast.makeText(context, "Port boş olamaz", Toast.LENGTH_SHORT).show()
            return
        }

        val port = portStr.toIntOrNull()
        if (port == null || port !in 1..65535) {
            Toast.makeText(context, "Geçerli bir port girin (1-65535)", Toast.LENGTH_SHORT).show()
            return
        }

        // IP formatı kontrol et (basit)
        val ipParts = ip.split(".")
        if (ipParts.size != 4 || ipParts.any { it.toIntOrNull() == null || it.toInt() !in 0..255 }) {
            Toast.makeText(context, "Geçerli bir IP adresi girin", Toast.LENGTH_SHORT).show()
            return
        }

        PreferencesManager.addConnection(requireContext(), name, ip, port)
        loadConnections()

        actvConnectionType.setText("WiFi", false)
        etIpAddress.setText("192.168.1.")
        etPort.setText("8888")

        Toast.makeText(context, "Bağlantı eklendi", Toast.LENGTH_SHORT).show()

        val connections = PreferencesManager.getConnections(requireContext())
        if (connections.size == 1) {
            PreferencesManager.selectConnection(requireContext(), connections.first().id)
            restartConnectionManager()
        }
    }

    private fun selectConnection(connection: ConnectionConfig, isChecked: Boolean) {
        view?.post {
            val connections = PreferencesManager.getConnections(requireContext()).toMutableList()
            val selectedCount = connections.count { it.isSelected }

            if (isChecked) {
                if (selectedCount >= 2) {
                    Toast.makeText(context, "En fazla 2 bağlantı seçebilirsiniz", Toast.LENGTH_SHORT).show()
                    loadConnections()  // UI'ı geri al
                    return@post
                }
            } else {
                if (selectedCount <= 1) {
                    Toast.makeText(context, "En az 1 bağlantı seçili olmalı", Toast.LENGTH_SHORT).show()
                    loadConnections()  // UI'ı geri al
                    return@post
                }
            }

            val updatedConnections = connections.map { conn ->
                if (conn.id == connection.id) {
                    conn.copy(isSelected = isChecked)
                } else {
                    conn
                }
            }

            PreferencesManager.saveConnections(requireContext(), updatedConnections)
            loadConnections()

            restartConnectionManager()

            val message = if (isChecked) "Bağlantı seçildi" else "Bağlantı seçimi kaldırıldı"
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun deleteConnection(connection: ConnectionConfig) {
        view?.post {
            val success = PreferencesManager.deleteConnection(requireContext(), connection.id)

            if (success) {
                loadConnections()
                Toast.makeText(context, "Bağlantı silindi", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(
                    context,
                    "Seçili bağlantı silinemez. Önce başka bir bağlantı seçin.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun saveConnectionOrder() {
        view?.post {
            val currentConnections = adapter.getCurrentConnections()
            PreferencesManager.updateConnectionOrder(requireContext(), currentConnections)

            restartConnectionManager()
        }
    }

    private fun restartConnectionManager() {
        if (PreferencesManager.isBackgroundServiceEnabled(requireContext())) {
            ConnectionManager.stop()
            ConnectionManager.start(requireContext())
            Toast.makeText(context, "Bağlantı güncelleniyor...", Toast.LENGTH_SHORT).show()
        }
    }
}