#include "network.h"
#include "lora.h"
#include <ArduinoJson.h>
#include "lora.h" 

bool wifiConnected = false;
bool ethernetConnected = false;
int connectedClients = 0;
Preferences preferences;

extern AlertData alertList[];
extern int alertCount;

DeviceInfo deviceList[50];
int deviceCount = 0;

// **YENİ: TCP Client aktivite takibi**
TCPClientInfo clientActivity[5];
int activeClientCount = 0;

#define CLIENT_TIMEOUT 5000 // 5 saniye içinde veri almayan client aktif sayılmaz

void WiFiEvent(WiFiEvent_t event)
{
    static bool staticConfigured = false;

    switch (event)
    {
    case ARDUINO_EVENT_ETH_START:
        Serial.println("[Ethernet] ETH Baslatildi");
        ETH.setHostname("afet-izleme");

        if (!staticConfigured)
        {
            delay(100);
            if (ETH.config(ETH_IP, ETH_GATEWAY, ETH_SUBNET, ETH_DNS))
            {
                Serial.println(ETH_IP);
                staticConfigured = true;
            }
        }
        break;

    case ARDUINO_EVENT_ETH_CONNECTED:
        Serial.println("[Ethernet] Kablo Baglandi");

        if (!staticConfigured)
        {
            delay(100);
            ETH.config(ETH_IP, ETH_GATEWAY, ETH_SUBNET, ETH_DNS);
            staticConfigured = true;
        }
        break;

    case ARDUINO_EVENT_ETH_GOT_IP:
        Serial.print("[Ethernet] IP: ");
        Serial.println(ETH.localIP());
        ethernetConnected = true;
        break;

    case ARDUINO_EVENT_ETH_DISCONNECTED:
        Serial.println("[Ethernet] Baglanti Kesildi");
        ethernetConnected = false;
        staticConfigured = false;
        break;

    default:
        break;
    }
}

void saveBuzzerSettings()
{
    preferences.begin("buzzer", false);
    preferences.putBool("enabled", buzzerEnabled);
    preferences.putInt("duration", buzzerDuration);
    preferences.end();
    Serial.println("[Flash] Buzzer kaydedildi");
}

void loadBuzzerSettings()
{
    preferences.begin("buzzer", true);
    buzzerEnabled = preferences.getBool("enabled", true);
    buzzerDuration = preferences.getInt("duration", 5);
    preferences.end();
    Serial.println("[Flash] Buzzer yuklendi");
}

void addDevice(const char *deviceId, const char *alertId, int rssi)
{
    for (int i = 0; i < deviceCount; i++)
    {
        if (strcmp(deviceList[i].deviceId, deviceId) == 0)
        {
            deviceList[i].rssi = rssi;
            deviceList[i].lastSeen = millis();
            strcpy(deviceList[i].alertId, alertId);
            return;
        }
    }

    if (deviceCount < 50)
    {
        strcpy(deviceList[deviceCount].deviceId, deviceId);
        strcpy(deviceList[deviceCount].alertId, alertId);
        deviceList[deviceCount].rssi = rssi;
        deviceList[deviceCount].lastSeen = millis();
        deviceCount++;
        Serial.print("[Device] Yeni cihaz: ");
        Serial.println(deviceId);
    }
}

// **YENİ: Aktif client sayısını hesapla**
int getActiveClients()
{
    unsigned long currentTime = millis();
    int count = 0;

    for (int i = 0; i < 5; i++)
    {
        if (clientActivity[i].active &&
            (currentTime - clientActivity[i].lastRequest < CLIENT_TIMEOUT))
        {
            count++;
        }
        else if (clientActivity[i].active)
        {
            // Timeout oldu, aktiflikten çıkar
            clientActivity[i].active = false;
        }
    }

    activeClientCount = count;
    return count;
}

WiFiServer tcpServer(TCP_PORT);
WiFiClient tcpClients[5];

void handleTCPClients()
{
    unsigned long currentTime = millis();

    if (tcpServer.hasClient())
    {
        WiFiClient newClient = tcpServer.available();
        bool added = false;

        for (int i = 0; i < 5; i++)
        {
            if (!tcpClients[i] || !tcpClients[i].connected())
            {
                if (tcpClients[i])
                    tcpClients[i].stop();
                tcpClients[i] = newClient;

                // **YENİ: Client aktivitesini başlat**
                clientActivity[i].lastRequest = currentTime;
                clientActivity[i].active = true;

                Serial.print("[TCP] Client ");
                Serial.print(i);
                Serial.print(" baglandi: ");
                Serial.println(newClient.remoteIP());
                added = true;
                break;
            }
        }

        if (!added)
        {
            Serial.println("[TCP] Dolu, client reddedildi");
            newClient.stop();
        }
    }

    for (int i = 0; i < 5; i++)
    {
        if (tcpClients[i] && tcpClients[i].connected())
        {
            while (tcpClients[i].available() > 0)
            {
                // **YENİ: Client'tan veri alındığında zamanı güncelle**
                clientActivity[i].lastRequest = currentTime;
                clientActivity[i].active = true;

                String cmd = tcpClients[i].readStringUntil('\n');
                cmd.trim();
                cmd.toUpperCase();

                Serial.print("[TCP] Komut: ");
                Serial.println(cmd);

                DynamicJsonDocument doc(8192);
                doc["device_id"] = DEVICE_ID;

                if (cmd.startsWith("GET"))
                {
                    doc["command"] = "GET";
                    doc["wifi"] = wifiConnected;
                    doc["ethernet"] = ethernetConnected;
                    doc["buzzer_enabled"] = buzzerEnabled;
                    doc["buzzer_duration"] = buzzerDuration;
                    doc["uptime"] = millis();
                    doc["connected_clients"] = getActiveClients();

                    JsonObject lora = doc.createNestedObject("lora_config");
                    lora["frequency"] = LORA_FREQUENCY;
                    lora["bandwidth"] = LORA_BANDWIDTH;
                    lora["spreading_factor"] = LORA_SPREADING_FACTOR;
                    lora["coding_rate"] = LORA_CODING_RATE;
                    lora["sync_word"] = String(LORA_SYNC_WORD, HEX);
                    lora["tx_power"] = LORA_TX_POWER;
                    lora["preamble_length"] = LORA_PREAMBLE_LENGTH;

                    JsonObject devices = doc.createNestedObject("devices");
                    devices["count"] = deviceCount;
                    JsonArray devList = devices.createNestedArray("list");
                    for (int j = 0; j < deviceCount; j++)
                    {
                        JsonObject d = devList.createNestedObject();
                        d["id"] = deviceList[j].deviceId;
                        d["alert_id"] = deviceList[j].alertId;
                        d["rssi"] = deviceList[j].rssi;
                        d["last_seen"] = deviceList[j].lastSeen;
                    }

                    JsonObject alerts = doc.createNestedObject("alerts");
                    alerts["count"] = alertCount;
                    JsonArray alertArr = alerts.createNestedArray("list");
                     for (int j = alertCount - 1; j >= 0; j--)

                    {
                        JsonObject a = alertArr.createNestedObject();
                        a["id"] = alertList[j].alertId;
                        a["type"] = alertList[j].type;
                        a["device"] = alertList[j].deviceId;
                        a["lat"] = alertList[j].latitude;
                        a["lng"] = alertList[j].longitude;
                        a["rssi"] = alertList[j].rssi;
                        a["snr"] = alertList[j].snr;
                        a["gps_valid"] = alertList[j].gpsValid;
 
                        a["year"] = alertList[j].year;
                        a["month"] = alertList[j].month;
                        a["day"] = alertList[j].day;
                        a["hour"] = alertList[j].hour;
                        a["minute"] = alertList[j].minute;
                    }
                }
                else if (cmd.startsWith("SET BUZZER OFF"))
                {
                    buzzerEnabled = false;
                    saveBuzzerSettings();
                    doc["command"] = "SET";
                    doc["result"] = "OK";
                    doc["buzzer_enabled"] = false;
                    Serial.println("[TCP] Buzzer KAPATILDI");
                }
                else if (cmd.startsWith("SET BUZZER ON"))
                {
                    buzzerEnabled = true;
                    saveBuzzerSettings();
                    doc["command"] = "SET";
                    doc["result"] = "OK";
                    doc["buzzer_enabled"] = true;
                    Serial.println("[TCP] Buzzer ACILDI");
                }
                else if (cmd.startsWith("SET BUZZER DURATION"))
                {
                    int dur = cmd.substring(20).toInt();
                    if (dur >= 1 && dur <= 60)
                    {
                        buzzerDuration = dur;
                        saveBuzzerSettings();
                        doc["command"] = "SET";
                        doc["result"] = "OK";
                        doc["buzzer_duration"] = dur;
                    }
                    else
                    {
                        doc["command"] = "SET";
                        doc["result"] = "ERROR";
                        doc["error"] = "Duration 1-60";
                    }
                }
                else if (cmd.startsWith("DELETE ALERT "))
                {
                    String alertId = cmd.substring(13);
                    alertId.trim();

                    bool found = false;
                    for (int j = 0; j < alertCount; j++)
                    {
                        if (String(alertList[j].alertId) == alertId)
                        {
                            for (int k = j; k < alertCount - 1; k++)
                            {
                                alertList[k] = alertList[k + 1];
                            }
                            alertCount--;
                            found = true;
                            break;
                        }
                    }

                    doc["command"] = "DELETE";
                    doc["result"] = found ? "OK" : "NOT_FOUND";
                    doc["alert_id"] = alertId;
                }
                else if (cmd.startsWith("DELETE ALERTS ALL"))
                {
                    alertCount = 0;
                    doc["command"] = "DELETE";
                    doc["result"] = "OK";
                    doc["deleted"] = "ALL_ALERTS";
                }
                else if (cmd.startsWith("DELETE DEVICE "))
                {
                    String devId = cmd.substring(14);
                    devId.trim();

                    bool found = false;
                    for (int j = 0; j < deviceCount; j++)
                    {
                        if (String(deviceList[j].deviceId) == devId)
                        {
                            for (int k = j; k < deviceCount - 1; k++)
                            {
                                deviceList[k] = deviceList[k + 1];
                            }
                            deviceCount--;
                            found = true;
                            break;
                        }
                    }

                    doc["command"] = "DELETE";
                    doc["result"] = found ? "OK" : "NOT_FOUND";
                    doc["device_id"] = devId;
                }
                else if (cmd.startsWith("DELETE DEVICES ALL"))
                {
                    deviceCount = 0;
                    doc["command"] = "DELETE";
                    doc["result"] = "OK";
                    doc["deleted"] = "ALL_DEVICES";
                }
                else
                {
                    doc["command"] = "UNKNOWN";
                    doc["error"] = "Invalid command";
                    JsonArray cmds = doc.createNestedArray("valid_commands");
                    cmds.add("GET");
                    cmds.add("SET BUZZER ON");
                    cmds.add("SET BUZZER OFF");
                    cmds.add("SET BUZZER DURATION <1-60>");
                    cmds.add("DELETE ALERT <id>");
                    cmds.add("DELETE ALERTS ALL");
                    cmds.add("DELETE DEVICE <id>");
                    cmds.add("DELETE DEVICES ALL");
                }

                String resp;
                serializeJson(doc, resp);
                tcpClients[i].println(resp);
                tcpClients[i].flush();
            }
        }
        else if (tcpClients[i])
        {
            // **YENİ: Bağlantı koptuğunda aktiflikten çıkar**
            if (clientActivity[i].active)
            {
                clientActivity[i].active = false;
                Serial.print("[TCP] Client ");
                Serial.print(i);
                Serial.println(" baglanti koptu");
            }
        }
    }
}

bool initNetwork()
{
    bool success = true;

    if (!Serial)
    {
        Serial.begin(115200);
        delay(100);
    }

    Serial.println("[Network] Baslatiliyor...");
    loadBuzzerSettings();

    // **YENİ: Client aktivitesini sıfırla**
    for (int i = 0; i < 5; i++)
    {
        clientActivity[i].lastRequest = 0;
        clientActivity[i].active = false;
    }
    activeClientCount = 0;

    WiFi.onEvent(WiFiEvent);
    WiFi.softAPConfig(WIFI_IP, WIFI_IP, WIFI_SUBNET);
    WiFi.softAP(AP_SSID, AP_PASS, 1, 0, 4);
    delay(500);
    wifiConnected = true;
    Serial.println("[WiFi AP] 192.168.1.123");

    pinMode(27, OUTPUT);
    digitalWrite(27, LOW);
    delay(100);
    digitalWrite(27, HIGH);
    delay(500);

    bool ethOK = ETH.begin(1, -1, 23, 18, ETH_PHY_LAN8720, ETH_CLOCK_GPIO17_OUT);
    if (!ethOK)
    {
        ethOK = ETH.begin(0, -1, 23, 18, ETH_PHY_LAN8720, ETH_CLOCK_GPIO17_OUT);
    }

    if (!ethOK)
    {
        Serial.println("[Ethernet] Basarisiz");
        success = false;
    }
    else
    {
        Serial.println("[Ethernet] Basarili");
        delay(3000);
    }

    tcpServer.begin();
    Serial.print("[TCP] Port ");
    Serial.println(TCP_PORT);

    return success;
}

void updateNetworkStatus()
{
    // Gerekirse buraya eklemeler yapılabilir
}

bool isWiFiConnected()
{
    return wifiConnected;
}

bool isEthernetConnected()
{
    return ethernetConnected;
}