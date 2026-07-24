#ifndef NETWORK_H
#define NETWORK_H

#include <WiFi.h>
#include <ETH.h>
#include <Preferences.h>
#include <ArduinoJson.h>

extern bool buzzerEnabled;
extern int buzzerDuration;
extern Preferences preferences;

#define AP_SSID "Afet_Izleme"
#define AP_PASS "12345678"

#define ETH_PHY_TYPE ETH_PHY_LAN8720
#define ETH_PHY_MDC 23
#define ETH_PHY_MDIO 18
#define ETH_PHY_POWER -1
#define ETH_CLK_MODE ETH_CLOCK_GPIO17_OUT

#define WIFI_IP IPAddress(192, 168, 1, 123)
#define WIFI_GATEWAY IPAddress(192, 168, 1, 123)
#define WIFI_SUBNET IPAddress(255, 255, 255, 0)

#define ETH_IP IPAddress(192, 168, 1, 124)
#define ETH_GATEWAY IPAddress(192, 168, 1, 1)
#define ETH_SUBNET IPAddress(255, 255, 255, 0)
#define ETH_DNS IPAddress(8, 8, 8, 8)

extern bool wifiConnected;
extern bool ethernetConnected;

#define TCP_PORT 8888
#define DEVICE_ID "89b7t8"
extern WiFiServer tcpServer;
extern WiFiClient tcpClients[5];

struct DeviceInfo {
    char deviceId[10];
    char alertId[10];
    int rssi;
    unsigned long lastSeen;
};

// **YENİ: TCP Client izleme**
struct TCPClientInfo {
    unsigned long lastRequest;  // Son veri alma zamanı
    bool active;                // Aktif mi
};

extern DeviceInfo deviceList[50];
extern int deviceCount;
extern TCPClientInfo clientActivity[5];  // Her client için aktivite takibi
extern int activeClientCount;             // Aktif client sayısı

bool initNetwork();
void WiFiEvent(WiFiEvent_t event);
void updateNetworkStatus();
bool isWiFiConnected();
bool isEthernetConnected();
void saveBuzzerSettings();
void loadBuzzerSettings();
void handleTCPClients();
void addDevice(const char* deviceId, const char* alertId, int rssi);
int getActiveClients();  // **YENİ: Aktif client sayısını döndürür**

#endif