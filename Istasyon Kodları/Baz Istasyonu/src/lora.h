#ifndef LORA_H
#define LORA_H

#include <RadioLib.h>

// LoRa SX1262 Pin Tanımlamaları
#define LORA_SCK  14
#define LORA_MISO 12
#define LORA_MOSI 13
#define LORA_NSS  5
#define LORA_DIO1 2
#define LORA_NRST 4
#define LORA_BUSY 39
#define LORA_LED  15 

// LoRa Ayarları
#define LORA_FREQUENCY 868.0
#define LORA_BANDWIDTH 125.0
#define LORA_SPREADING_FACTOR 12
#define LORA_CODING_RATE 7
#define LORA_SYNC_WORD 0xAB
#define LORA_TX_POWER 22
#define LORA_PREAMBLE_LENGTH 16

// Afet Türleri
enum EventType : uint8_t {
    DEPREM  = 0x01,
    YANGIN  = 0x02,
    SEL     = 0x03,
    HEYELAN = 0x04
};


struct SensorPacketOptimized {
    uint8_t eventType;      // 1 byte - Afet türü
    uint32_t deviceId;      // 4 byte - Base36 encoded cihaz ID
    int32_t latitude;       // 4 byte - Enlem × 10^7
    int32_t longitude;      // 4 byte - Boylam × 10^7
    uint32_t datetime;      // 4 byte - Kodlanmış tarih/saat (YY/MM/DD HH:MM)
    uint8_t gpsValid;       // 1 byte - GPS fix durumu (0=yok, 1=var)
} __attribute__((packed));  // TOPLAM: 18 byte


struct AlertData {
    char alertId[10];       // Uyarı ID'si
    char type[10];          // Afet türü (string)
    char deviceId[10];      // Cihaz ID (Base36)
    float latitude;         // Enlem
    float longitude;        // Boylam
    int rssi;               // Sinyal gücü
    float snr;              // Sinyal/Gürültü oranı
    uint8_t gpsValid;       // GPS durumu
    uint16_t year;          // Yıl
    uint8_t month;          // Ay
    uint8_t day;            // Gün
    uint8_t hour;           // Saat
    uint8_t minute;         // Dakika
};

// Global LoRa nesnesi
extern SX1262 radio;

// Fonksiyonlar
bool initLoRa();
bool checkLoRaData();
AlertData getLastAlert();

// Yardımcı fonksiyonlar
uint32_t base36ToUint32(const String& str);
String uint32ToBase36(uint32_t num);
String eventTypeToString(uint8_t eventType);

// Tarih/saat çözümleme fonksiyonu
void decodeDateTimeCompact(uint32_t dt, uint16_t &year, uint8_t &month, 
                           uint8_t &day, uint8_t &hour, uint8_t &minute);

#endif