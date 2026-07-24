package com.example.afetzlemesistemi

import android.content.Context
import android.content.Intent
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.Socket
import androidx.core.app.NotificationCompat

object ConnectionManager {

    private var selectedIPs = listOf<ConnectionConfig>()
    private const val TIMEOUT = 5000
    private const val UPDATE_INTERVAL = 1000L
    private const val MAX_RETRY_COUNT = 3
    private const val RETRY_DELAY = 300L
    private var lastAlertCount = 0
    private var managerScope: CoroutineScope? = null
    private var updateJob: Job? = null
    private var appContext: Context? = null
    private var consecutiveFailures = 0
    private const val MAX_CONSECUTIVE_FAILURES = 3

    var currentIp: String? = null
        private set

    var isConnected: Boolean = false
        private set

    fun start(context: Context) {
        appContext = context

        var connections = PreferencesManager.getSelectedConnections(context)

        if (connections.isEmpty()) {
            // Fallback: ilk bağlantıyı otomatik seç
            val allConnections = PreferencesManager.getConnections(context)
            if (allConnections.isNotEmpty()) {
                PreferencesManager.selectConnection(context, allConnections.first().id)
                connections = listOf(allConnections.first())
            } else {
                // Hiç bağlantı yoksa çık
                return
            }
        }

        selectedIPs = connections

        managerScope = CoroutineScope(Dispatchers.Default + SupervisorJob())

        updateJob = managerScope?.launch {
            while (isActive) {
                performUpdate()
                delay(UPDATE_INTERVAL)
            }
        }
    }

    fun stop() {
        updateJob?.cancel()
        managerScope?.cancel()
        managerScope = null
        appContext = null
        currentIp = null
        isConnected = false
        DataRepository.clearData()
        sendBroadcast()
    }

    private suspend fun performUpdate() {
        val data = fetchData()

        if (data != null) {
            consecutiveFailures = 0
            val wasConnected = isConnected
            isConnected = true

            if (wasConnected && data.alerts.isNotEmpty()) {
                val currentAlertCount = data.lora.totalAlerts
                if (currentAlertCount > lastAlertCount && lastAlertCount > 0) {
                    val newAlert = data.alerts.first()
                    sendAlertNotification(newAlert)
                }
                lastAlertCount = currentAlertCount
            } else if (!wasConnected && data.alerts.isNotEmpty()) {
                lastAlertCount = data.lora.totalAlerts
            }

            DataRepository.updateData(data)
        } else {
            consecutiveFailures++

            if (consecutiveFailures >= 3) {
                val wasConnected = isConnected
                isConnected = false
                currentIp = null
                lastAlertCount = 0
                DataRepository.clearData()

                if (wasConnected) {
                    android.util.Log.w("ConnectionManager", "Bağlantı koptu - yeniden bağlanılıyor...")
                }

            }
        }

        sendBroadcast()
    }

    private suspend fun fetchData(): SystemData? = withContext(Dispatchers.IO) {
        for (config in selectedIPs) {
            val data = tryFetchFromIPWithRetry(config.ipAddress, config.port)
            if (data != null) {
                if (currentIp != config.ipAddress) {
                    android.util.Log.i("ConnectionManager", "Bağlantı değişti: $currentIp -> ${config.ipAddress}")
                }
                currentIp = config.ipAddress
                return@withContext data
            }
        }

        android.util.Log.w("ConnectionManager", "Tüm IP'ler başarısız oldu")
        return@withContext null
    }

    private suspend fun tryFetchFromIPWithRetry(ip: String, port: Int): SystemData? {
        repeat(2) { attempt ->
            try {
                val data = tryFetchFromIP(ip, port)
                if (data != null) {
                    return data
                }
            } catch (e: Exception) {
                if (attempt < 1) {
                    delay(RETRY_DELAY)
                }
            }
        }
        return null
    }
    private fun tryFetchFromIP(ip: String, port: Int): SystemData? {
        var socket: Socket? = null
        var writer: PrintWriter? = null
        var reader: BufferedReader? = null

        return try {
            socket = Socket()
            socket.connect(InetSocketAddress(ip, port), TIMEOUT)
            socket.soTimeout = TIMEOUT

            writer = PrintWriter(socket.getOutputStream(), true)
            reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            writer.println("GET")
            val response = reader.readLine()

            if (response != null) parseSystemData(response) else null
        } catch (e: Exception) {
            null
        } finally {
            try {
                writer?.close()
                reader?.close()
                socket?.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    private fun parseSystemData(json: String): SystemData? {
        try {
            val root = JSONObject(json)

            // System Info
            val systemInfo = SystemInfo(
                wifiConnected = root.getBoolean("wifi"),
                ethernetConnected = root.getBoolean("ethernet"),
                ethernetIp = "192.168.1.124",
                wifiIp = "192.168.1.123",
                activeClients = root.optInt("connected_clients", 0),
                buzzerEnabled = root.getBoolean("buzzer_enabled"),
                buzzerDuration = root.getInt("buzzer_duration"),
                uptimeMs = root.getLong("uptime"),
                deviceId = root.optString("device_id", null),
                totalConnectedDevices = null
            )

            // Devices
            val devicesObject = root.getJSONObject("devices")
            val devicesList = mutableListOf<Device>()
            val devicesArray = devicesObject.getJSONArray("list")


            for (i in 0 until devicesArray.length()) {
                val d = devicesArray.getJSONObject(i)

                // Son uyarı zamanını formatla
                var lastAlertTime: String? = null
                val alertId = d.optString("alert_id", null)

                if (alertId != null) {
                    val alertsObj = root.optJSONObject("alerts")
                    val alertsArr = alertsObj?.optJSONArray("list")
                    if (alertsArr != null) {
                        for (j in 0 until alertsArr.length()) {
                            val a = alertsArr.getJSONObject(j)
                            if (a.getString("device") == d.getString("id")) {
                                val gpsValid = a.getInt("gps_valid") == 1
                                val year = a.optInt("year", 0)
                                val hour = a.optInt("hour", 0)
                                val minute = a.optInt("minute", 0)

                                if (gpsValid && year > 0) {
                                    lastAlertTime = String.format("%02d:%02d", hour, minute)
                                }
                                break
                            }
                        }
                    }
                }

                devicesList.add(
                    Device(
                        id = d.getString("id"),
                        name = "Cihaz ${d.getString("id")}",
                        signalStrength = d.getInt("rssi"),
                        lastSeen = d.getLong("last_seen"),
                        lastAlertTime = lastAlertTime
                    )
                )
            }

            // Alerts
            val alertsObject = root.getJSONObject("alerts")
            val alertsList = mutableListOf<Alert>()
            val alertsArray = alertsObject.getJSONArray("list")

            for (i in 0 until alertsArray.length()) {
                val a = alertsArray.getJSONObject(i)

                val gpsValid = a.getInt("gps_valid") == 1
                val year = a.optInt("year", 0)
                val month = a.optInt("month", 0)
                val day = a.optInt("day", 0)
                val hour = a.optInt("hour", 0)
                val minute = a.optInt("minute", 0)

                // Saat formatla: GPS varsa göster, yoksa boş
                val timeString = if (gpsValid && year > 0) {
                    String.format("%02d:%02d", hour, minute)
                } else {
                    ""
                }

                alertsList.add(
                    Alert(
                        id = a.getString("id"),
                        type = when (a.getString("type")) {
                            "DEPREM" -> AlertType.EARTHQUAKE
                            "YANGIN" -> AlertType.FIRE
                            "SEL" -> AlertType.FLOOD
                            "HEYELAN" -> AlertType.LANDSLIDE
                            else -> AlertType.EARTHQUAKE
                        },
                        deviceId = a.getString("device"),
                        latitude = a.getDouble("lat"),
                        longitude = a.getDouble("lng"),
                        time = timeString,
                        signalStrength = a.getInt("rssi"),
                        gpsValid = gpsValid,
                        hour = hour,
                        minute = minute,
                        second = 0
                    )
                )
            }

            val loraConfig = root.optJSONObject("lora_config")
            val loraInfo = LoraInfo(
                frequency = if (loraConfig != null) "${loraConfig.getDouble("frequency")} MHz" else "868.0 MHz",
                bandwidth = if (loraConfig != null) "${loraConfig.getDouble("bandwidth")} kHz" else "125.0 kHz",
                spreadingFactor = if (loraConfig != null) "SF${loraConfig.getInt("spreading_factor")}" else "SF12",
                totalAlerts = alertsObject.getInt("count"),
                rssi = alertsList.firstOrNull()?.signalStrength,
                codingRate = loraConfig?.optInt("coding_rate")?.takeIf { it != 0 }?.toString(),
                syncWord = loraConfig?.optString("sync_word")?.takeIf { it.isNotEmpty() }?.uppercase(),
                txPower = loraConfig?.optInt("tx_power")?.takeIf { it != 0 },
                preambleLength = loraConfig?.optInt("preamble_length")?.takeIf { it != 0 }
            )

            // SystemInfo'yu güncelle
            val updatedSystemInfo = systemInfo.copy(
                totalConnectedDevices = devicesList.size
            )

            return SystemData(
                system = updatedSystemInfo,
                lora = loraInfo,
                alerts = alertsList,
                devices = devicesList
            )

        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }

    private fun sendAlertNotification(alert: Alert) {
        val context = appContext ?: return

        if (!PreferencesManager.isNotificationsEnabled(context)) return

        val alertTypeName = when(alert.type) {
            AlertType.EARTHQUAKE -> "Deprem"
            AlertType.FIRE -> "Yangın"
            AlertType.FLOOD -> "Sel"
            AlertType.LANDSLIDE -> "Heyelan"
        }

        if (PreferencesManager.isSoundEnabled(context)) {
            try {
                val notification = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_ALARM)
                val ringtone = android.media.RingtoneManager.getRingtone(context, notification)
                ringtone.play()

                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    ringtone.stop()
                }, 3000)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (PreferencesManager.isVibrationEnabled(context)) {
            try {
                val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as android.os.Vibrator
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    vibrator.vibrate(android.os.VibrationEffect.createWaveform(
                        longArrayOf(0, 500, 200, 500, 200, 500),
                        -1
                    ))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(longArrayOf(0, 500, 200, 500, 200, 500), -1)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        if (PreferencesManager.isStatusBarEnabled(context)) {
            showNotification(context, alert, alertTypeName)
        }
    }

    private fun showNotification(context: Context, alert: Alert, alertTypeName: String) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        val channelId = "disaster_alerts"

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Afet Uyarıları",
                android.app.NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Afet izleme sistemi uyarıları"
                enableVibration(true)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val iconRes = when(alert.type) {
            AlertType.EARTHQUAKE -> R.drawable.ic_earthquake
            AlertType.FIRE -> R.drawable.ic_fire
            AlertType.FLOOD -> R.drawable.ic_wave
            AlertType.LANDSLIDE -> R.drawable.ic_wifi
        }

        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(iconRes)
            .setContentTitle("⚠️ $alertTypeName Uyarısı!")
            .setContentText("Cihaz: ${alert.deviceId} | RSSI: ${alert.signalStrength} dBm")
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setDefaults(0)
            .build()

        notificationManager.notify(alert.id.hashCode(), notification)
    }

    private fun sendBroadcast() {
        appContext?.sendBroadcast(Intent("com.example.afetzlemesistemi.DATA_UPDATED"))
    }

    suspend fun setBuzzerEnabled(enabled: Boolean): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand(if (enabled) "SET BUZZER ON" else "SET BUZZER OFF")
    }

    suspend fun setBuzzerDuration(seconds: Int): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand("SET BUZZER DURATION $seconds")
    }

    suspend fun clearAllAlerts(): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand("DELETE ALERTS ALL")
    }

    suspend fun deleteAlert(alertId: String): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand("DELETE ALERT $alertId")
    }

    suspend fun clearAllDevices(): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand("DELETE DEVICES ALL")
    }

    suspend fun deleteDevice(deviceId: String): Boolean = withContext(Dispatchers.IO) {
        if (currentIp == null) return@withContext false
        return@withContext sendCommand("DELETE DEVICE $deviceId")
    }

    private fun sendCommand(command: String): Boolean {
        var socket: Socket? = null
        var writer: PrintWriter? = null
        var reader: BufferedReader? = null

        return try {
            val activeConfig = selectedIPs.find { it.ipAddress == currentIp }
            val port = activeConfig?.port ?: 8888  // Fallback port

            socket = Socket()
            socket.connect(InetSocketAddress(currentIp!!, port), TIMEOUT)
            socket.soTimeout = TIMEOUT

            writer = PrintWriter(socket.getOutputStream(), true)
            reader = BufferedReader(InputStreamReader(socket.getInputStream()))

            writer.println(command)
            val response = reader.readLine()

            if (response != null) {
                val obj = JSONObject(response)
                obj.getString("result") == "OK"
            } else {
                false
            }
        } catch (e: Exception) {
            e.printStackTrace()
            false
        } finally {
            try {
                writer?.close()
                reader?.close()
                socket?.close()
            } catch (e: Exception) {
                // Ignore
            }
        }
    }
}