#ifndef PAGES_H
#define PAGES_H

#include <U8g2lib.h>
#include <ETH.h>
#include "network.h"   
#include "lora.h" 
int getActiveClients();  
void drawFrame(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawIPPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawWiFiPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawAlertPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2, AlertData &alert);
void drawLoRaPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawNetworkStatusPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawCreditsPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawAdvisorPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawProjectDatePage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawUniversityPage(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawBootScreen(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2);
void drawSystemErrorScreen(U8G2_SH1106_128X64_NONAME_F_HW_I2C &u8g2, const char* errorMessage);

#endif