package com.example.afetzlemesistemi

import android.content.Context
import android.content.SharedPreferences

object PreferencesManager {

    private const val PREF_NAME = "disaster_monitoring_prefs"

    // Keys
    private const val KEY_BACKGROUND_SERVICE = "background_service_enabled"
    private const val KEY_NOTIFICATIONS = "notifications_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_VIBRATION = "vibration_enabled"
    private const val KEY_STATUS_BAR = "status_bar_enabled"
    private const val KEY_DARK_THEME = "dark_theme_enabled"

    private const val KEY_CONNECTIONS = "connections"
    private const val KEY_SELECTED_CONNECTION = "selected_connection"

    fun getDefaultConnections(): List<ConnectionConfig> {
        return listOf(
            ConnectionConfig("default_1", "WiFi", "192.168.1.123", 8888, isDefault = true, isSelected = true, priority = 0),
            ConnectionConfig("default_2", "Ethernet", "192.168.1.124", 8888, isDefault = true, isSelected = true, priority = 1)
        )
    }

    fun getConnections(context: Context): List<ConnectionConfig> {
        val prefs = getPreferences(context)
        val json = prefs.getString(KEY_CONNECTIONS, null)

        return if (json != null) {
            try {
                val jsonArray = org.json.JSONArray(json)
                val list = mutableListOf<ConnectionConfig>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add(
                        ConnectionConfig(
                            id = obj.getString("id"),
                            name = obj.optString("name", "Özel"),
                            ipAddress = obj.getString("ip"),
                            port = obj.getInt("port"),
                            isDefault = obj.getBoolean("default"),
                            isSelected = obj.getBoolean("selected"),
                            priority = obj.getInt("priority")
                        )
                    )
                }
                list.sortedBy { it.priority }
            } catch (e: Exception) {
                e.printStackTrace()
                getDefaultConnections()
            }
        } else {

            val defaults = getDefaultConnections()
            saveConnections(context, defaults)
            defaults
        }
    }

    fun saveConnections(context: Context, connections: List<ConnectionConfig>) {
        val prefs = getPreferences(context)
        val jsonArray = org.json.JSONArray()

        connections.forEach { conn ->
            val obj = org.json.JSONObject()
            obj.put("id", conn.id)
            obj.put("name", conn.name)
            obj.put("ip", conn.ipAddress)
            obj.put("port", conn.port)
            obj.put("default", conn.isDefault)
            obj.put("selected", conn.isSelected)
            obj.put("priority", conn.priority)
            jsonArray.put(obj)
        }

        prefs.edit().putString(KEY_CONNECTIONS, jsonArray.toString()).apply()
    }

    fun addConnection(context: Context, name: String, ipAddress: String, port: Int) {
        val connections = getConnections(context).toMutableList()
        val newId = "conn_${System.currentTimeMillis()}"
        val newPriority = connections.maxOfOrNull { it.priority }?.plus(1) ?: 0

        connections.add(
            ConnectionConfig(
                id = newId,
                name = name,
                ipAddress = ipAddress,
                port = port,
                isDefault = false,
                isSelected = false,
                priority = newPriority
            )
        )

        saveConnections(context, connections)
    }

    // Bağlantı sil
    fun deleteConnection(context: Context, id: String): Boolean {
        val connections = getConnections(context).toMutableList()
        val toDelete = connections.find { it.id == id } ?: return false

        // Seçili olanı silmeye çalışıyorsa engelle
        if (toDelete.isSelected) {
            return false
        }

        connections.removeIf { it.id == id }
        saveConnections(context, connections)
        return true
    }

    // Bağlantıyı seç
    fun selectConnection(context: Context, id: String) {
        val connections = getConnections(context).map { conn ->
            conn.copy(isSelected = conn.id == id)
        }
        saveConnections(context, connections)
    }

    fun updateConnectionOrder(context: Context, connections: List<ConnectionConfig>) {
        val updated = connections.mapIndexed { index, conn ->
            conn.copy(priority = index)
        }
        saveConnections(context, updated)
    }

    fun getSelectedConnections(context: Context): List<ConnectionConfig> {
        return getConnections(context).filter { it.isSelected }
    }

    fun getSelectedConnection(context: Context): ConnectionConfig? {
        return getSelectedConnections(context).firstOrNull()
    }

    private fun getPreferences(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    }

    // Background Service
    fun isBackgroundServiceEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_BACKGROUND_SERVICE, true)
    }

    fun setBackgroundServiceEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_BACKGROUND_SERVICE, enabled).apply()
    }

    // Notifications
    fun isNotificationsEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_NOTIFICATIONS, true)
    }

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_NOTIFICATIONS, enabled).apply()
    }

    // Sound
    fun isSoundEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_SOUND, true)
    }

    fun setSoundEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_SOUND, enabled).apply()
    }

    // Vibration
    fun isVibrationEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_VIBRATION, true)
    }

    fun setVibrationEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_VIBRATION, enabled).apply()
    }

    // Status Bar
    fun isStatusBarEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_STATUS_BAR, true)
    }

    fun setStatusBarEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_STATUS_BAR, enabled).apply()
    }

    // Dark Theme
    fun isDarkThemeEnabled(context: Context): Boolean {
        return getPreferences(context).getBoolean(KEY_DARK_THEME, true)
    }

    fun setDarkThemeEnabled(context: Context, enabled: Boolean) {
        getPreferences(context).edit().putBoolean(KEY_DARK_THEME, enabled).apply()
    }
}