package com.example.afetzlemesistemi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.core.content.ContextCompat

class AlertsFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: AlertsAdapter
    private lateinit var tvNoAlerts: TextView
    private lateinit var tvLoraFrequency: TextView
    private lateinit var tvLoraBandwidth: TextView
    private lateinit var tvLoraSpreadingFactor: TextView
    private lateinit var tvLoraCodingRate: TextView
    private lateinit var tvLoraTxPower: TextView
    private lateinit var tvLoraSyncWord: TextView
    private lateinit var tvLoraPreamble: TextView
    private lateinit var tvTotalAlerts: TextView

    private val dataReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            updateUI()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_alerts, container, false)

        recyclerView = view.findViewById(R.id.recyclerViewAlerts)
        tvNoAlerts = view.findViewById(R.id.tvNoAlerts)
        tvLoraFrequency = view.findViewById(R.id.tvLoraFrequency)
        tvLoraBandwidth = view.findViewById(R.id.tvLoraBandwidth)
        tvLoraSpreadingFactor = view.findViewById(R.id.tvLoraSpreadingFactor)
        tvLoraCodingRate = view.findViewById(R.id.tvLoraCodingRate)
        tvLoraTxPower = view.findViewById(R.id.tvLoraTxPower)
        tvLoraSyncWord = view.findViewById(R.id.tvLoraSyncWord)
        tvLoraPreamble = view.findViewById(R.id.tvLoraPreamble)
        tvTotalAlerts = view.findViewById(R.id.tvTotalAlerts)

        adapter = AlertsAdapter(emptyList())
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        return view
    }

    override fun onResume() {
        super.onResume()
        ContextCompat.registerReceiver(
            requireContext(),
            dataReceiver,
            IntentFilter("com.example.afetzlemesistemi.DATA_UPDATED"),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        updateUI()
    }

    override fun onPause() {
        super.onPause()
        requireContext().unregisterReceiver(dataReceiver)
    }

    private fun updateUI() {
        val data = DataRepository.getData()

        if (data == null || !ConnectionManager.isConnected) {
            tvLoraFrequency.text = "-"
            tvLoraBandwidth.text = "-"
            tvLoraSpreadingFactor.text = "-"
            tvLoraCodingRate.text = "-"
            tvLoraTxPower.text = "-"
            tvLoraSyncWord.text = "-"
            tvLoraPreamble.text = "-"
            tvTotalAlerts.text = "-"
            tvNoAlerts.visibility = View.VISIBLE
            tvNoAlerts.text = "Bağlantı kesildi"
            recyclerView.visibility = View.GONE
        } else {
            tvLoraFrequency.text = data.lora.frequency ?: "-"
            tvLoraBandwidth.text = data.lora.bandwidth ?: "-"
            tvLoraSpreadingFactor.text = data.lora.spreadingFactor ?: "-"
            tvLoraCodingRate.text = data.lora.codingRate?.let { "4/$it" } ?: "-"
            tvLoraTxPower.text = data.lora.txPower?.let { "$it dBm" } ?: "-"
            tvLoraSyncWord.text = data.lora.syncWord?.let { "0x${it.uppercase()}" } ?: "-"
            tvLoraPreamble.text = data.lora.preambleLength?.toString() ?: "-"
            tvTotalAlerts.text = data.lora.totalAlerts.toString()

            if (data.alerts.isEmpty()) {
                tvNoAlerts.visibility = View.VISIBLE
                tvNoAlerts.text = "Henüz uyarı yok"
                recyclerView.visibility = View.GONE
            } else {
                tvNoAlerts.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
                adapter.updateAlerts(data.alerts)
            }
        }
    }
}