#include <Arduino.h>
#include <SPI.h>
#include <RadioLib.h>
#include <TinyGPS++.h>
#include <HardwareSerial.h>

// ==================== Pin Tanımlamaları ====================
// Sensör LED'leri
#define FIRE_SENSOR_LED 32
#define WATER_SENSOR_LED 27
#define VIBRATION_SENSOR_LED 26

// Sensörler
#define FIRE_SENSOR 15
#define WATER_SENSOR 18
#define VIBRATION_SENSOR 19

// LoRa ve GPS LED'leri
#define LORA_LED 33
#define GPS_LED 25

// GPS
#define GPS_RX 16
#define GPS_TX 17

// LoRa SX1262
#define LORA_SCK  14
#define LORA_MISO 12
#define LORA_MOSI 13
#define LORA_NSS  5
#define LORA_DIO1 2
#define LORA_NRST 4
#define LORA_BUSY 39

// ==================== LoRa Ayarları ====================
#define LORA_FREQUENCY 868.0
#define LORA_BANDWIDTH 125.0
#define LORA_SPREADING_FACTOR 12
#define LORA_CODING_RATE 7
#define LORA_SYNC_WORD 0xAB
#define LORA_TX_POWER 22
#define LORA_PREAMBLE_LENGTH 16

// ==================== Afet Türleri ====================
enum EventType : uint8_t {
    DEPREM  = 0x01,
    YANGIN  = 0x02,
    SEL     = 0x03,
    HEYELAN = 0x04
};

// ==================== Veri Paketi - 21 byte ====================
struct SensorPacketOptimized {
    uint8_t eventType;      // 1 byte
    uint32_t deviceId;      // 4 byte
    int32_t latitude;       // 4 byte
    int32_t longitude;      // 4 byte
    uint32_t datetime;      // 4 byte - Kodlanmış tarih/saat
    uint8_t gpsValid;       // 1 byte
} __attribute__((packed));

// ==================== Tarih/Saat Kodlama ====================
uint32_t encodeDateTimeCompact(int year, int month, int day, int hour, int minute) {
    // Format: [7 bit yıl][4 bit ay][5 bit gün][5 bit saat][6 bit dakika]
    uint32_t dt = 0;
    dt |= ((year - 2000) & 0x7F) << 20;  // Yıl: 2000-2127
    dt |= (month & 0x0F) << 16;           // Ay: 1-12
    dt |= (day & 0x1F) << 11;             // Gün: 1-31
    dt |= (hour & 0x1F) << 6;             // Saat: 0-23
    dt |= (minute & 0x3F);                // Dakika: 0-59
    return dt;
}

// ==================== Global Değişkenler ====================
SX1262 radio = new Module(LORA_NSS, LORA_DIO1, LORA_NRST, LORA_BUSY);
TinyGPSPlus gps;
HardwareSerial gpsSerial(2);

volatile bool transmitFlag = false;

const uint32_t DEVICE_ID = 0x12345678; // Base36: "7CLZI"

// Sensör durumları
int lastFireValue = 1;
int lastWaterValue = 1;
int lastVibrationValue = 0;

// Titreşim debounce
unsigned long lastVibrationChange = 0;
#define VIBRATION_DEBOUNCE 200  // 200ms debounce

// LED zamanlayıcıları
unsigned long fireAlarmTime = 0;
unsigned long waterAlarmTime = 0;
unsigned long vibrationAlarmTime = 0;
#define ALARM_DURATION 1000  // 1 saniye

// Mesaj gönderim kontrolü - Her sensör için ayrı
unsigned long lastFireSendTime = 0;
unsigned long lastWaterSendTime = 0;
unsigned long lastVibrationSendTime = 0;
#define MESSAGE_COOLDOWN 5000  // 5 saniye

// GPS fix durumu
bool lastGpsValid = false;
float lastValidLat = 0.0;
float lastValidLon = 0.0;
uint8_t lastValidHour = 0;
uint8_t lastValidMinute = 0;
uint8_t lastValidSecond = 0;
uint32_t lastValidTimestamp = 0;

// ==================== Base36 Dönüşüm ====================
const char BASE36_CHARS[] = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ";

String uint32ToBase36(uint32_t num) {
    if (num == 0) return "0";
    String result = "";
    while (num > 0) {
        result = String(BASE36_CHARS[num % 36]) + result;
        num /= 36;
    }
    while (result.length() < 6) {
        result = "0" + result;
    }
    return result;
}

String eventTypeToString(uint8_t eventType) {
    switch (eventType) {
        case DEPREM: return "DEPREM";
        case YANGIN: return "YANGIN";
        case SEL: return "SEL";
        case HEYELAN: return "HEYELAN";
        default: return "BILINMEYEN";
    }
}

// ==================== Interrupt Handler ====================
void IRAM_ATTR setTxFlag(void) {
    transmitFlag = true;
}

// ==================== GPS Güncelleme ====================
void updateGPS() {
    while (gpsSerial.available() > 0) {
        gps.encode(gpsSerial.read());
    }
    
    bool locationValid = gps.location.isValid();
    bool timeValid = gps.time.isValid();
    bool dateValid = gps.date.isValid();
    
    if (locationValid) {
        lastValidLat = gps.location.lat();
        lastValidLon = gps.location.lng();
        lastGpsValid = true;
        digitalWrite(GPS_LED, HIGH);
        
        if (timeValid && dateValid) {
            // UTC'den Türkiye saatine çevir
            int utcHour = gps.time.hour();
            int utcMinute = gps.time.minute();
            int utcDay = gps.date.day();
            int utcMonth = gps.date.month();
            int utcYear = gps.date.year();
            
            // UTC+3 hesapla (basit versiyon - gün değişimi kontrolsüz)
            lastValidHour = (utcHour + 3) % 24;
            lastValidMinute = utcMinute;
            
            // Gün değişimi varsa (saat 21:00 UTC = 00:00 TR)
            int trDay = utcDay;
            if (utcHour >= 21) trDay++;  // Sadece basit kontrol
            
            // Datetime kodla
            lastValidTimestamp = encodeDateTimeCompact(
                utcYear, utcMonth, trDay, lastValidHour, lastValidMinute
            );
            
        } else {
            lastValidHour = 0;
            lastValidMinute = 0;
            lastValidTimestamp = 0;
        }
        
    } else {
        digitalWrite(GPS_LED, LOW);
        if (lastGpsValid) {
            Serial.println("[GPS] FIX KAYBOLDU");
            lastValidLat = 0.0;
            lastValidLon = 0.0;
            lastValidHour = 0;
            lastValidMinute = 0;
            lastValidTimestamp = 0;
            lastGpsValid = false;
        }
    }
}
 
// ==================== LoRa Veri Gönderme ====================
bool sendLoRaData(uint8_t eventType) {
    SensorPacketOptimized packet;
    
    packet.eventType = eventType;
    packet.deviceId = DEVICE_ID;
    
    if (lastGpsValid) {
        packet.latitude = (int32_t)(lastValidLat * 10000000.0);
        packet.longitude = (int32_t)(lastValidLon * 10000000.0);
        packet.datetime = lastValidTimestamp;
        packet.gpsValid = 1;
    } else {
        packet.latitude = 0;
        packet.longitude = 0;
        packet.datetime = 0;
        packet.gpsValid = 0;
    }
    
    // Debug
    Serial.println("\n--- LoRa Veri Gönderiliyor ---");
    Serial.print("Olay Türü  : ");
    Serial.println(eventTypeToString(packet.eventType));
    Serial.print("Cihaz ID   : ");
    Serial.println(uint32ToBase36(packet.deviceId));
    
    if (packet.gpsValid) {
        Serial.print("GPS        : VAR | Konum: ");
        Serial.print(packet.latitude / 10000000.0, 6);
        Serial.print(", ");
        Serial.println(packet.longitude / 10000000.0, 6);
        Serial.print("Tarih/Saat : ");
        Serial.print(lastValidHour);
        Serial.print(":");
        if (lastValidMinute < 10) Serial.print("0");
        Serial.println(lastValidMinute);
    } else {
        Serial.println("GPS        : YOK");
    }
     
    radio.standby();
    delay(100);  // 10ms'den 100ms'ye çıkarıldı
     
    unsigned long busyTimeout = millis();
    while (digitalRead(LORA_BUSY) && (millis() - busyTimeout < 1000)) {
        delay(10);
    }
    
    if (digitalRead(LORA_BUSY)) {
        Serial.println("✗ Modul mesgul, iletim iptal!");
        return false;
    }
    
    radio.setDio1Action(setTxFlag);
    transmitFlag = false;
    
    int state = radio.startTransmit((uint8_t*)&packet, sizeof(packet));
    
    if (state == RADIOLIB_ERR_NONE) {
        unsigned long startTime = millis();
        while (!transmitFlag && (millis() - startTime) < 2000) {
            delay(1);
        }
        delay(200);
        
        Serial.println("✓ Veri başarıyla gönderildi!");
        Serial.println("-----------------------------\n");
        
        digitalWrite(LORA_LED, HIGH);
        delay(1000);
        digitalWrite(LORA_LED, LOW);
        
        return true;
    } else {
        Serial.print("✗ Gönderim hatası, kod: ");
        Serial.println(state);
        return false;
    }
}

// ==================== Setup ====================
void setup() {
    Serial.begin(115200);
    delay(1000);
    
    Serial.println("\n========================================");
    Serial.println("  AFET UYARI SİSTEMİ - SENSÖR VERİCİ");
    Serial.println("========================================");
    
        delay(3000);  // 3 saniye bekle

    // Sensör pinleri
    pinMode(FIRE_SENSOR, INPUT);
    pinMode(WATER_SENSOR, INPUT);
    pinMode(VIBRATION_SENSOR, INPUT);
    
    // LED pinleri
    pinMode(FIRE_SENSOR_LED, OUTPUT);
    pinMode(WATER_SENSOR_LED, OUTPUT);
    pinMode(VIBRATION_SENSOR_LED, OUTPUT);
    pinMode(LORA_LED, OUTPUT);
    pinMode(GPS_LED, OUTPUT);
    
    // LED'leri kapat
    digitalWrite(FIRE_SENSOR_LED, LOW);
    digitalWrite(WATER_SENSOR_LED, LOW);
    digitalWrite(VIBRATION_SENSOR_LED, LOW);
    digitalWrite(LORA_LED, LOW);
    digitalWrite(GPS_LED, LOW);
    
    // GPS başlat
    gpsSerial.begin(9600, SERIAL_8N1, GPS_RX, GPS_TX);
    Serial.println("✓ GPS başlatıldı (9600 baud)");
    
    // LoRa başlat
    pinMode(LORA_NRST, OUTPUT);
    digitalWrite(LORA_NRST, HIGH);
    
    SPI.begin(LORA_SCK, LORA_MISO, LORA_MOSI, LORA_NSS);
    Serial.println("✓ SPI başlatıldı");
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
    
    if (state == RADIOLIB_ERR_NONE) {
        Serial.println("✓ LoRa modülü başarıyla başlatıldı!");
        radio.setDio1Action(setTxFlag);
    } else {
        Serial.print("✗ LoRa hatası: ");
        Serial.println(state);
        while (true) delay(1000);
    }
    
    Serial.println("\n========================================");
    Serial.println("Sistem Hazır!");
    Serial.println("Sensörler izleniyor...");
    Serial.println("========================================\n");
}

// ==================== Loop ====================
void loop() {
    unsigned long currentTime = millis();
    
    // GPS'i güncelle
    updateGPS();
    
    // Sensörleri oku
    int fireValue = digitalRead(FIRE_SENSOR);
    int waterValue = digitalRead(WATER_SENSOR);
    int vibrationValue = digitalRead(VIBRATION_SENSOR);
    
    // ===== YANGIN SENSÖRÜ =====
    if (fireValue == 0 && lastFireValue == 1) {
        Serial.println(">>> YANGIN ALGILANDI! <<<");
        fireAlarmTime = currentTime;
        digitalWrite(FIRE_SENSOR_LED, HIGH);
        
        if (currentTime - lastFireSendTime >= MESSAGE_COOLDOWN) {
            delay(500);
            sendLoRaData(YANGIN);
            lastFireSendTime = currentTime;
        }
        lastFireValue = fireValue;
    } else if (fireValue != lastFireValue) {
        lastFireValue = fireValue;
    }
    
    // ===== SU SENSÖRÜ =====
    if (waterValue == 0 && lastWaterValue == 1) {
        Serial.println(">>> SU/SEL ALGILANDI! <<<");
        waterAlarmTime = currentTime;
        digitalWrite(WATER_SENSOR_LED, HIGH);
        
        if (currentTime - lastWaterSendTime >= MESSAGE_COOLDOWN) {
            delay(500);
            sendLoRaData(SEL);
            lastWaterSendTime = currentTime;
        }
        lastWaterValue = waterValue;
    } else if (waterValue != lastWaterValue) {
        lastWaterValue = waterValue;
    }
    
    // ===== TİTREŞİM SENSÖRÜ =====
    if (vibrationValue == 1 && lastVibrationValue == 0) {
        if (currentTime - lastVibrationChange >= VIBRATION_DEBOUNCE) {
            Serial.println(">>> TİTREŞİM/DEPREM ALGILANDI! <<<");
            vibrationAlarmTime = currentTime;
            digitalWrite(VIBRATION_SENSOR_LED, HIGH);
            
            if (currentTime - lastVibrationSendTime >= MESSAGE_COOLDOWN) {
                delay(500);
                sendLoRaData(DEPREM);
                lastVibrationSendTime = currentTime;
            }
            lastVibrationValue = vibrationValue;
            lastVibrationChange = currentTime;
        }
    } else if (vibrationValue != lastVibrationValue) {
        lastVibrationValue = vibrationValue;
        lastVibrationChange = currentTime;
    }
    
    // LED kontrolü - 1 saniye sonra söndür
    if (currentTime - fireAlarmTime >= ALARM_DURATION) {
        digitalWrite(FIRE_SENSOR_LED, LOW);
    }
    
    if (currentTime - waterAlarmTime >= ALARM_DURATION) {
        digitalWrite(WATER_SENSOR_LED, LOW);
    }
    
    if (currentTime - vibrationAlarmTime >= ALARM_DURATION) {
        digitalWrite(VIBRATION_SENSOR_LED, LOW);
    }
    
    delay(10);
}