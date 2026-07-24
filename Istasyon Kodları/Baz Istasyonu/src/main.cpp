#include <U8g2lib.h>
#include <Wire.h>
#include "pages.h"
#include "network.h"
#include "lora.h"
 
bool buzzerEnabled = true;
int buzzerDuration = 5;

#define OLED_SCL 33
#define OLED_SDA 32
#define LEFT_BUTTON 35
#define RIGHT_BUTTON 34
#define BUZZER 16
#define LORA_LED 15

int currentPage = 0;
const int totalPages = 9;
unsigned long lastButtonPress = 0;
const unsigned long debounceDelay = 200;
unsigned long lastDisplayUpdate = 0;
const unsigned long displayUpdateInterval = 1000;

bool showAlert = false;
unsigned long alertDisplayStart = 0;
AlertData currentDisplayAlert;

unsigned long buzzerStartTime = 0;
bool buzzerActive = false;

AlertData alertList[100];
int alertCount = 0;

U8G2_SH1106_128X64_NONAME_F_HW_I2C u8g2(U8G2_R0, U8X8_PIN_NONE, OLED_SCL, OLED_SDA);

bool leftButtonPressed = false;
bool rightButtonPressed = false;

static int alertIdCounter = 0;

String generateAlertId()
{
    String id = "A";
    id += String(alertIdCounter++, HEX);
    id.toUpperCase();
    return id;
}

void updateDisplay()
{
    if (showAlert)
    {
        drawAlertPage(u8g2, currentDisplayAlert);
        return;
    }

    switch (currentPage)
    {
    case 0: drawFrame(u8g2); break;
    case 2: drawWiFiPage(u8g2); break;
    case 3: drawNetworkStatusPage(u8g2); break;
    case 1: drawIPPage(u8g2); break;
    case 4: drawLoRaPage(u8g2); break;
    case 5: drawCreditsPage(u8g2); break;
    case 6: drawAdvisorPage(u8g2); break;
    case 7: drawProjectDatePage(u8g2); break;
    case 8: drawUniversityPage(u8g2); break;
    }
}

void addAlert(AlertData alert)
{
    // Alert ID oluştur
    String alertId = generateAlertId();
    alertId.toCharArray(alert.alertId, 10);
    
    // Listeyi kaydır
    if (alertCount >= 100)
    {
        for (int i = 0; i < 99; i++)
        {
            alertList[i] = alertList[i + 1];
        }
        alertCount = 99;
    }

    // Yeni uyarıyı ekle
    alertList[alertCount] = alert;
    alertCount++;

    // Cihazı listeye ekle
    addDevice(alert.deviceId, alert.alertId, alert.rssi);

    // Uyarıyı ekranda göster
    currentDisplayAlert = alert;
    showAlert = true;
    alertDisplayStart = millis();

    updateDisplay();
 
    if (buzzerEnabled) {
        ledcWriteTone(0, 2000);
        buzzerStartTime = millis();
        buzzerActive = true;
    }

    Serial.print("[Sistem] Yeni uyari: ");
    Serial.print(alert.alertId);
    Serial.print(" | Cihaz: ");
    Serial.println(alert.deviceId);
}

void setup()
{ 
    #ifdef DEBUG_MODE
        Serial.begin(115200);
        delay(1000);
    #endif
  
    delay(1000);

    pinMode(BUZZER, OUTPUT);
    pinMode(LORA_LED, OUTPUT);
    pinMode(LEFT_BUTTON, INPUT_PULLUP);
    pinMode(RIGHT_BUTTON, INPUT_PULLUP);

    digitalWrite(BUZZER, LOW);
    digitalWrite(LORA_LED, LOW);

    ledcSetup(0, 2000, 8);
    ledcAttachPin(BUZZER, 0);
    ledcWrite(0, 0);

    Wire.begin(OLED_SDA, OLED_SCL);
    u8g2.begin();

    drawBootScreen(u8g2);
    Serial.println("[Boot] OLED basladi");

    bool loraOK = initLoRa();
    if (!loraOK)
    {
        Serial.println("[Boot] LoRa HATA!");
        drawSystemErrorScreen(u8g2, "LoRa Baslatilamadi!");
        while (1) delay(1000);
    }  

    bool networkOK = initNetwork();  
    if (!networkOK)
    {
        Serial.println("[Boot] Network HATA");
        drawSystemErrorScreen(u8g2, "Ethernet Baglanti Yok!");
        delay(3000);
    }

    if (isEthernetConnected())
    {
        Serial.println("[Boot] Ethernet OK");
        drawFrame(u8g2);
        delay(2000);
    }

    updateDisplay();
    Serial.println("[Boot] Sistem hazir!");
}

void loop()
{
    unsigned long currentMillis = millis();

    if (buzzerActive && (currentMillis - buzzerStartTime >= buzzerDuration * 1000))
    {
        ledcWriteTone(0, 0);
        buzzerActive = false;
    }

    if (showAlert && (currentMillis - alertDisplayStart >= 5000))
    {
        showAlert = false;
        updateDisplay();
    }

    updateNetworkStatus();
    handleTCPClients();

    if (checkLoRaData())
    {
        AlertData newAlert = getLastAlert();
        addAlert(newAlert);
    }

    if (currentMillis - lastDisplayUpdate > displayUpdateInterval)
    {
        if ((currentPage == 1 || currentPage == 3 || currentPage == 4) && !showAlert)
        {
            updateDisplay();
        }
        lastDisplayUpdate = currentMillis;
    }

    // SAĞ BUTON
    int rightButtonState = digitalRead(RIGHT_BUTTON);
    if (rightButtonState == LOW && !rightButtonPressed && (currentMillis - lastButtonPress > debounceDelay))
    {
        rightButtonPressed = true;
        currentPage++;
        if (currentPage >= totalPages) currentPage = 0;
        showAlert = false;
        updateDisplay();
        lastButtonPress = currentMillis;
        Serial.print("Sayfa: ");
        Serial.println(currentPage);
    }
    if (rightButtonState == HIGH) rightButtonPressed = false;

    // SOL BUTON
    int leftButtonState = digitalRead(LEFT_BUTTON);
    if (leftButtonState == LOW && !leftButtonPressed && (currentMillis - lastButtonPress > debounceDelay))
    {
        leftButtonPressed = true;
        currentPage--;
        if (currentPage < 0) currentPage = totalPages - 1;
        showAlert = false;
        updateDisplay();
        lastButtonPress = currentMillis;
        Serial.print("Sayfa: ");
        Serial.println(currentPage);
    }
    if (leftButtonState == HIGH) leftButtonPressed = false;
}