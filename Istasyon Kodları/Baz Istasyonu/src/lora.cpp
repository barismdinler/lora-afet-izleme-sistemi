#include "lora.h"
#include <SPI.h>

SX1262 radio = new Module(LORA_NSS, LORA_DIO1, LORA_NRST, LORA_BUSY);

AlertData lastAlert;
bool newDataAvailable = false;
volatile bool receivedFlag = false;

void IRAM_ATTR setRxFlag(void)
{
    receivedFlag = true;
}

// Tarih/Saat Çözümleme Fonksiyonu
void decodeDateTimeCompact(uint32_t dt, uint16_t &year, uint8_t &month, 
                           uint8_t &day, uint8_t &hour, uint8_t &minute)
{
    // Bit dağılımı: [7 bit yıl][4 bit ay][5 bit gün][5 bit saat][6 bit dakika]
    year = ((dt >> 20) & 0x7F) + 2000;  // 2000-2127
    month = (dt >> 16) & 0x0F;           // 1-12
    day = (dt >> 11) & 0x1F;             // 1-31
    hour = (dt >> 6) & 0x1F;             // 0-23
    minute = dt & 0x3F;                  // 0-59
}

bool initLoRa()
{
    Serial.println("\n[LoRa] Baslatiliyor...");

    pinMode(LORA_NRST, OUTPUT);
    digitalWrite(LORA_NRST, HIGH);

    SPI.begin(LORA_SCK, LORA_MISO, LORA_MOSI, LORA_NSS);
    Serial.println("[LoRa] SPI baslatildi");
    delay(500);

    int state = radio.begin(
        LORA_FREQUENCY,
        LORA_BANDWIDTH,
        LORA_SPREADING_FACTOR,
        LORA_CODING_RATE,
        LORA_SYNC_WORD,
        LORA_TX_POWER,
        LORA_PREAMBLE_LENGTH,
        0
    );

    if (state == RADIOLIB_ERR_NONE)
    {
        Serial.println("[LoRa] Basarili!");
        radio.setDio1Action(setRxFlag);
        state = radio.startReceive();
        if (state == RADIOLIB_ERR_NONE)
        {
            Serial.println("[LoRa] RX aktif");
            return true;
        }
        else
        {
            Serial.print("[LoRa] RX hata: ");
            Serial.println(state);
            return false;
        }
    }
    else
    {
        Serial.print("[LoRa] HATA! Kod: ");
        Serial.println(state);
        return false;
    }
}

bool checkLoRaData()
{
    if (receivedFlag)
    {
        receivedFlag = false;
        Serial.println("\n[LoRa] Veri alindi!");
        digitalWrite(LORA_LED, HIGH);

        SensorPacketOptimized packet;
        int state = radio.readData((uint8_t *)&packet, sizeof(packet));

        if (state == RADIOLIB_ERR_NONE)
        {
            lastAlert.rssi = radio.getRSSI();
            lastAlert.snr = radio.getSNR();

            // Event type'ı string'e çevir
            String typeStr = eventTypeToString(packet.eventType);
            typeStr.toCharArray(lastAlert.type, 10);

            // Konum bilgisi
            lastAlert.latitude = packet.latitude / 10000000.0;
            lastAlert.longitude = packet.longitude / 10000000.0;

            // Device ID'yi Base36'dan çevir
            String deviceStr = uint32ToBase36(packet.deviceId);
            deviceStr.toCharArray(lastAlert.deviceId, 10);

            // GPS durumu
            lastAlert.gpsValid = packet.gpsValid;

            // Tarih/Saat Çözümle
            if (packet.gpsValid && packet.datetime != 0) {
                decodeDateTimeCompact(packet.datetime, 
                                     lastAlert.year, 
                                     lastAlert.month, 
                                     lastAlert.day, 
                                     lastAlert.hour, 
                                     lastAlert.minute);
            } else {
                // GPS yoksa sıfırla
                lastAlert.year = 0;
                lastAlert.month = 0;
                lastAlert.day = 0;
                lastAlert.hour = 0;
                lastAlert.minute = 0;
            }

            // ===== HAM VERİ DEBUG =====
            Serial.println("===== HAM VERİ =====");
            Serial.print("eventType: 0x");
            Serial.println(packet.eventType, HEX);
            Serial.print("deviceId (raw): 0x");
            Serial.println(packet.deviceId, HEX);
            Serial.print("latitude (raw): ");
            Serial.println(packet.latitude);
            Serial.print("longitude (raw): ");
            Serial.println(packet.longitude);
            Serial.print("datetime (raw): 0x");
            Serial.println(packet.datetime, HEX);
            Serial.print("gpsValid: ");
            Serial.println(packet.gpsValid);
            Serial.println("====================");

            // ===== OKUNMUŞ VERİ =====
            Serial.println("===== AFET UYARISI =====");
            Serial.print("Tur       : ");
            Serial.println(lastAlert.type);
            Serial.print("Cihaz     : ");
            Serial.println(lastAlert.deviceId);
            Serial.print("Konum     : ");
            Serial.print(lastAlert.latitude, 7);
            Serial.print(", ");
            Serial.println(lastAlert.longitude, 7);
            
            if (lastAlert.gpsValid) {
                // Tarih/Saat göster
                Serial.print("Tarih/Saat: ");
                if (lastAlert.day < 10) Serial.print("0");
                Serial.print(lastAlert.day);
                Serial.print("/");
                if (lastAlert.month < 10) Serial.print("0");
                Serial.print(lastAlert.month);
                Serial.print("/");
                Serial.print(lastAlert.year);
                Serial.print(" ");
                if (lastAlert.hour < 10) Serial.print("0");
                Serial.print(lastAlert.hour);
                Serial.print(":");
                if (lastAlert.minute < 10) Serial.print("0");
                Serial.println(lastAlert.minute);
                
                Serial.println("GPS       : VAR");
            } else {
                Serial.println("GPS       : YOK - Konum/saat bilgisi gecersiz");
            }
            
            Serial.print("RSSI      : ");
            Serial.print(lastAlert.rssi);
            Serial.print(" dBm | SNR: ");
            Serial.print(lastAlert.snr);
            Serial.println(" dB");
            Serial.println("========================\n");

            newDataAvailable = true;
            radio.standby();
            delay(50);
            while (digitalRead(LORA_BUSY)) delay(1);
            radio.startReceive();

            delay(1000);
            digitalWrite(LORA_LED, LOW);
            return true;
        }
        else
        {
            Serial.print("[LoRa] Okuma hatasi: ");
            Serial.println(state);
        }

        radio.standby();
        delay(50);
        while (digitalRead(LORA_BUSY)) delay(1);
        radio.startReceive();
        delay(1000);
        digitalWrite(LORA_LED, LOW);
    }

    return false;
}

AlertData getLastAlert()
{
    newDataAvailable = false;
    return lastAlert;
}

// ===== Base36 Fonksiyonları =====
const char BASE36_CHARS[] = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

uint32_t base36ToUint32(const String &str)
{
    uint32_t result = 0;
    String upperStr = str;
    upperStr.toUpperCase();

    for (int i = 0; i < upperStr.length() && i < 6; i++)
    {
        char c = upperStr[i];
        int value;

        if (c >= '0' && c <= '9')
        {
            value = c - '0';
        }
        else if (c >= 'A' && c <= 'Z')
        {
            value = c - 'A' + 10;
        }
        else
        {
            continue;
        }

        result = result * 36 + value;
    }

    return result;
}

String uint32ToBase36(uint32_t num)
{
    if (num == 0) return "0";

    String result = "";

    while (num > 0)
    {
        result = String(BASE36_CHARS[num % 36]) + result;
        num /= 36;
    }

    while (result.length() < 6)
    {
        result = "0" + result;
    }

    return result;
}

String eventTypeToString(uint8_t eventType)
{
    switch (eventType)
    {
    case DEPREM: return "DEPREM";
    case YANGIN: return "YANGIN";
    case SEL: return "SEL";
    case HEYELAN: return "HEYELAN";
    default: return "BILINMEYEN";
    }
}