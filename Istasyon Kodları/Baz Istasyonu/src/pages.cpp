#include "pages.h"
#include "lora.h"

void drawBootScreen(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);

  u8g2.setFont(u8g2_font_7x13_tr);
  const char* text1 = "Sistem";
  const char* text2 = "Baslatiliyor...";
  
  int text1Width = u8g2.getStrWidth(text1);
  int text2Width = u8g2.getStrWidth(text2);
  
  u8g2.drawStr((128 - text1Width) / 2, 28, text1);
  u8g2.drawStr((128 - text2Width) / 2, 45, text2);
  u8g2.sendBuffer();
}

void drawSystemErrorScreen(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2, const char* errorMessage)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);

  u8g2.setFont(u8g2_font_7x13_tr);
  const char* title = "HATA!";
  int titleWidth = u8g2.getStrWidth(title);
  u8g2.drawStr((128 - titleWidth) / 2, 30, title);

  u8g2.setFont(u8g2_font_6x10_tr);
  int msgWidth = u8g2.getStrWidth(errorMessage);
  u8g2.drawStr((128 - msgWidth) / 2, 50, errorMessage);
  u8g2.sendBuffer();
}

void drawFrame(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);

  u8g2.setFont(u8g2_font_7x13_tr);
  u8g2.drawStr(19, 25, "Lo-Ra Tabanli");
  u8g2.drawStr(27, 42, "Afet Izleme");

  u8g2.sendBuffer();
}

void drawIPPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
    u8g2.clearBuffer();
    u8g2.drawFrame(0, 0, 128, 64);
    u8g2.setFont(u8g2_font_6x10_tr);
    
    IPAddress wifiIP = WiFi.softAPIP();
    String wifiStr = "WiFi: " + wifiIP.toString();
    u8g2.drawStr(6, 18, wifiStr.c_str());
    
    if (isEthernetConnected()) {
        IPAddress ethIP = ETH.localIP();
        String ethStr = "Eth: " + ethIP.toString();
        u8g2.drawStr(6, 32, ethStr.c_str());
    } else {
        u8g2.drawStr(6, 32, "Eth: -");
    }
    
    u8g2.drawStr(6, 52, "TCP: 8888");
    u8g2.sendBuffer();
}

void drawNetworkStatusPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
    extern int deviceCount;
    
    u8g2.clearBuffer();
    u8g2.drawFrame(0, 0, 128, 64);
    u8g2.setFont(u8g2_font_6x10_tr);

    bool wifiConnected = isWiFiConnected();
    bool ethConnected = isEthernetConnected();

    u8g2.drawStr(12, 14, "WiFi:");
    u8g2.drawStr(50, 14, wifiConnected ? "Aktif" : "Kapali");

    u8g2.drawStr(12, 26, "Eth:");
    u8g2.drawStr(50, 26, ethConnected ? "Baglandi" : "Yok");

    u8g2.drawLine(10, 32, 117, 32);

    u8g2.drawStr(12, 44, "TCP:");
    u8g2.setCursor(50, 44);
    u8g2.print(getActiveClients());

    u8g2.drawStr(12, 56, "Cihaz:");
    u8g2.setCursor(50, 56);
    u8g2.print(deviceCount);

    u8g2.sendBuffer();
}

void drawWiFiPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);
  u8g2.setFont(u8g2_font_6x10_tr);
  u8g2.drawStr(12, 26, "SSID: Afet_Izleme");
  u8g2.drawStr(12, 43, "Pass: 12345678");
  u8g2.sendBuffer();
}

void drawAlertPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2, AlertData &alert)
{
    u8g2.clearBuffer();
    u8g2.drawFrame(0, 0, 128, 64);
    u8g2.drawLine(46, 9, 46, 54);

    const unsigned char earthquake_icon[] PROGMEM = {
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x00, 0xc0, 0x00, 0x00, 0x00, 0xc0, 0x00, 0x00, 0x00, 0xc0, 0x00, 0x00,
        0x00, 0xc0, 0x00, 0x00, 0x00, 0xc0, 0x00, 0x00, 0x00, 0xe0, 0x01, 0x00, 0x00, 0xe0, 0x01, 0x00,
        0x00, 0xe0, 0x01, 0x00, 0x00, 0xa0, 0x01, 0x00, 0x00, 0xa0, 0x01, 0x00, 0x00, 0x32, 0x01, 0x00,
        0x00, 0x37, 0x01, 0x03, 0x80, 0x3f, 0x83, 0x07, 0xff, 0x19, 0xf3, 0xfc, 0xff, 0x10, 0x7b, 0xf8,
        0x00, 0x00, 0x0b, 0x00, 0x00, 0x00, 0x0f, 0x00, 0x00, 0x00, 0x0f, 0x00, 0x00, 0x00, 0x0e, 0x00,
        0x00, 0x00, 0x06, 0x00, 0x00, 0x00, 0x06, 0x00, 0x00, 0x00, 0x06, 0x00, 0x00, 0x00, 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
    };

    const unsigned char flame_icon[] PROGMEM = {
        0x00, 0x80, 0x00, 0x00, 0x00, 0xc0, 0x00, 0x00, 0x00, 0xe0, 0x00, 0x00, 0x00, 0xe0, 0x00, 0x00,
        0x00, 0xf0, 0x00, 0x00, 0x00, 0xf8, 0x00, 0x00, 0x00, 0xf8, 0x41, 0x00, 0x00, 0xf8, 0x63, 0x00,
        0x00, 0xfc, 0x33, 0x00, 0x00, 0xfc, 0x3f, 0x00, 0x00, 0xfc, 0x7f, 0x00, 0x00, 0xfc, 0x7f, 0x00,
        0x00, 0xfc, 0x7f, 0x00, 0xc0, 0xfc, 0xff, 0x00, 0xc0, 0xfc, 0xff, 0x01, 0xc0, 0xfc, 0xff, 0x01,
        0xc0, 0xfc, 0xfe, 0x03, 0xe0, 0xfd, 0xfc, 0x07, 0xe0, 0xff, 0xfc, 0x07, 0xe0, 0x7f, 0xf8, 0x07,
        0xe0, 0x7f, 0xf8, 0x07, 0xe0, 0x3f, 0xf8, 0x07, 0xe0, 0x1f, 0xf8, 0x07, 0xe0, 0x0f, 0xd8, 0x07,
        0xc0, 0x07, 0xd8, 0x07, 0xc0, 0x07, 0xc8, 0x07, 0xc0, 0x07, 0xc0, 0x03, 0x80, 0x03, 0xc0, 0x03,
        0x00, 0x07, 0xc0, 0x01, 0x00, 0x06, 0xc0, 0x00, 0x00, 0x04, 0x60, 0x00, 0x00, 0x00, 0x00, 0x00
    };

    const unsigned char wave_icon[] PROGMEM = {
        0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x7f, 0x00, 0x00, 0xc0, 0xff, 0x00,
        0x00, 0xe0, 0xc1, 0x01, 0x00, 0x70, 0x80, 0x03, 0x00, 0x38, 0x00, 0x03, 0x00, 0x1c, 0x78, 0x03,
        0x00, 0x0c, 0xfe, 0x03, 0x00, 0x06, 0xc6, 0x01, 0x00, 0x06, 0xc7, 0x00, 0x00, 0x03, 0x03, 0x00,
        0x80, 0x03, 0x03, 0x00, 0x80, 0x01, 0x03, 0x00, 0xc0, 0x00, 0x03, 0x00, 0xf0, 0x00, 0x06, 0x00,
        0x7e, 0x00, 0x0e, 0x78, 0x1e, 0x00, 0x1c, 0x7e, 0x00, 0x00, 0xf8, 0x0f, 0x00, 0x00, 0xe0, 0x03,
        0x00, 0x00, 0x00, 0x00, 0x1e, 0xe0, 0x07, 0x78, 0x7e, 0xf8, 0x1f, 0x7e, 0xf0, 0x3f, 0xfc, 0x0f,
        0xc0, 0x0f, 0xf0, 0x03, 0x00, 0x00, 0x00, 0x00, 0x1e, 0xe0, 0x07, 0x78, 0x7e, 0xf8, 0x1f, 0x7e,
        0xf0, 0x3f, 0xfc, 0x0f, 0xc0, 0x0f, 0xf0, 0x03, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00
    };

    String alertType = String(alert.type);
    
    if (alertType == "DEPREM") {
        u8g2.drawXBM(7, 8, 32, 32, earthquake_icon);
        u8g2.setFont(u8g2_font_6x10_tr);
        const char* text = "DEPREM!";
        int textWidth = u8g2.getStrWidth(text);
        u8g2.drawStr(((46 - textWidth) / 2) + 1, 54, text);
    } 
    else if (alertType == "YANGIN") {
        u8g2.drawXBM(7, 8, 32, 32, flame_icon);
        u8g2.setFont(u8g2_font_6x10_tr);
        const char* text = "YANGIN!";
        int textWidth = u8g2.getStrWidth(text);
        u8g2.drawStr(((46 - textWidth) / 2) + 1, 54, text);
    } 
    else if (alertType == "SEL") {
        u8g2.drawXBM(7, 8, 32, 32, wave_icon);
        u8g2.setFont(u8g2_font_6x10_tr);
        const char* text = "SEL!";
        int textWidth = u8g2.getStrWidth(text);
        u8g2.drawStr(((46 - textWidth) / 2) + 3, 54, text);
    }

    u8g2.setFont(u8g2_font_5x7_tr);
    
    String device = "Cihaz: " + String(alert.deviceId);
    u8g2.drawStr(52, 16, device.c_str());
    
    String lat;
    if (alert.latitude == 0.0 && alert.longitude == 0.0) {
        lat = "Lat: -";
    } else {
        lat = "Lat: " + String(alert.latitude, 5);
    }
    u8g2.drawStr(52, 28, lat.c_str());
    
    String lon;
    if (alert.latitude == 0.0 && alert.longitude == 0.0) {
        lon = "Lon: -";
    } else {
        lon = "Lon: " + String(alert.longitude, 5);
    }
    u8g2.drawStr(52, 41, lon.c_str());
    
    String rssi = "RSSI: " + String(alert.rssi) + "dBm";
    u8g2.drawStr(52, 54, rssi.c_str());

    u8g2.sendBuffer();
}

void drawLoRaPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
    u8g2.clearBuffer();
    u8g2.drawFrame(0, 0, 128, 64);
    u8g2.setFont(u8g2_font_5x7_tr);
    
    u8g2.drawStr(6, 10, "Frekans: 868.0 MHz");
    u8g2.drawStr(6, 22, "BW: 125.0 kHz");
    u8g2.drawStr(6, 34, "SF: 12");
    u8g2.drawStr(6, 46, "CR: 4/7");
    u8g2.drawStr(6, 58, "Sync: 0xAB");
     
    u8g2.sendBuffer();
}
 
void drawCreditsPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);
  u8g2.setFont(u8g2_font_6x10_tr);

  const char *title = "Proje Ekibi";
  int titleWidth = u8g2.getStrWidth(title);
  u8g2.drawStr((128 - titleWidth) / 2, 15, title);

  u8g2.drawLine(10, 20, 117, 20);

  const char *name1 = "Baris M. Dinler";
  int name1Width = u8g2.getStrWidth(name1);
  u8g2.drawStr((128 - name1Width) / 2, 35, name1);

  const char *name2 = "Abulkadir Asana";
  int name2Width = u8g2.getStrWidth(name2);
  u8g2.drawStr((128 - name2Width) / 2, 50, name2);

  u8g2.sendBuffer();
}

void drawAdvisorPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);
  u8g2.setFont(u8g2_font_6x10_tr);

  const char *title = "Ogretim Gorevlisi";
  int titleWidth = u8g2.getStrWidth(title);
  u8g2.drawStr((128 - titleWidth) / 2, 15, title);

  u8g2.drawLine(10, 20, 117, 20);

  u8g2.setFont(u8g2_font_7x13_tr);
  const char *name = "Mehmet Ozcan";
  int nameWidth = u8g2.getStrWidth(name);
  u8g2.drawStr((128 - nameWidth) / 2, 40, name);

  u8g2.sendBuffer();
}

void drawProjectDatePage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);
  u8g2.setFont(u8g2_font_6x10_tr);

  const char *title = "Proje Tarihi";
  int titleWidth = u8g2.getStrWidth(title);
  u8g2.drawStr((128 - titleWidth) / 2, 15, title);

  u8g2.drawLine(10, 20, 117, 20);

  const char *date = "18.01.2026";
  int dateWidth = u8g2.getStrWidth(date);
  u8g2.drawStr((128 - dateWidth) / 2, 40, date);

  u8g2.sendBuffer();
}

void drawUniversityPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2)
{
  u8g2.clearBuffer();
  u8g2.drawFrame(0, 0, 128, 64);

  const unsigned char university_logo[] PROGMEM = {
      0x00, 0xe0, 0x03, 0x00, 0x00, 0x3c, 0x3c, 0x00, 0x00, 0x03, 0xc0, 0x00, 0x80, 0x00, 0x00, 0x01,
      0x60, 0x00, 0x00, 0x02, 0x30, 0x00, 0x00, 0x04, 0x10, 0xc0, 0x03, 0x08, 0x08, 0xe6, 0x63, 0x10,
      0x04, 0xef, 0xf3, 0x20, 0x04, 0xcf, 0xfb, 0x20, 0x02, 0x0f, 0xf0, 0x20, 0x02, 0xee, 0x73, 0x40,
      0x02, 0xe0, 0x03, 0x40, 0x02, 0xef, 0xfb, 0x40, 0x03, 0xef, 0xfb, 0x40, 0x01, 0xef, 0xfb, 0x40,
      0x03, 0xef, 0xfb, 0x40, 0x03, 0xef, 0xfb, 0x40, 0x02, 0xef, 0xfb, 0x40, 0x02, 0xef, 0xfb, 0x40,
      0x02, 0xef, 0xfb, 0x40, 0x04, 0xef, 0xfb, 0x20, 0x04, 0xef, 0xfb, 0x20, 0x00, 0xef, 0xfb, 0x10,
      0x08, 0xee, 0x7b, 0x10, 0x10, 0xec, 0x3b, 0x08, 0x20, 0x00, 0x00, 0x04, 0x40, 0x00, 0x00, 0x02,
      0x80, 0x01, 0x80, 0x01, 0x00, 0x06, 0x60, 0x00, 0x00, 0xf0, 0x0f, 0x00, 0x00, 0x00, 0x00, 0x00};

  u8g2.drawXBM(8, 16, 32, 32, university_logo);
  u8g2.drawLine(46, 9, 46, 54);

  u8g2.setFont(u8g2_font_7x13_tr);
  u8g2.drawStr(55, 30, "Inonu Uni");
  u8g2.drawStr(76, 45, "MYO");

  u8g2.sendBuffer();
}