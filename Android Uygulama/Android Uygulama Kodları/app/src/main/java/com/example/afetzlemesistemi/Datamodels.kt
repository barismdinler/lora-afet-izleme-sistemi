package com.example.afetzlemesistemi

data class SystemData(
    val system: SystemInfo,
    val lora: LoraInfo,
    val alerts: List<Alert>,
    val devices: List<Device>
)

data class SystemInfo(
    val wifiConnected: Boolean,
    val ethernetConnected: Boolean,
    val ethernetIp: String,
    val wifiIp: String,
    val activeClients: Int?,
    val buzzerEnabled: Boolean,
    val buzzerDuration: Int,
    val uptimeMs: Long,
    val deviceId: String?,
    val totalConnectedDevices: Int?
)

data class LoraInfo(
    val frequency: String?,
    val bandwidth: String?,
    val spreadingFactor: String?,
    val totalAlerts: Int,
    val rssi: Int?,
    val codingRate: String? = null,
    val syncWord: String? = null,
    val txPower: Int? = null,
    val preambleLength: Int? = null
)

data class ConnectionConfig(
    val id: String,
    val name: String,
    val ipAddress: String,
    val port: Int,
    val isDefault: Boolean = false,
    val isSelected: Boolean = false,
    val priority: Int = 0
)

data class Alert(
    val id: String,
    val type: AlertType,
    val deviceId: String,
    val latitude: Double,
    val longitude: Double,
    val time: String,
    val signalStrength: Int,
    val gpsValid: Boolean,
    val hour: Int,
    val minute: Int,
    val second: Int
)

data class Device(
    val id: String,
    val name: String,
    val signalStrength: Int,
    val lastSeen: Long,
    val lastAlertTime: String?
)

enum class AlertType {
    EARTHQUAKE,
    FIRE,
    FLOOD,
    LANDSLIDE
}