# 🛰️ LoRa Tabanlı Afet İzleme Sistemi

Deprem, sel ve yangın gibi afet durumlarını **LoRa (Long Range)** kablosuz haberleşme teknolojisi ile tespit edip, merkezi bir baz istasyonu üzerinden Android mobil uygulamaya gerçek zamanlı bildirim gönderen düşük maliyetli, geniş kapsama alanlı erken uyarı sistemi.

![Sistem Genel Görünüm](assets/image1.jpeg)

> İnönü Üniversitesi Malatya OSB Meslek Yüksekokulu bünyesinde geliştirilmiş bir akademik projedir.

---

## 📌 Proje Hakkında

Sistem üç bileşenden oluşur: afet tespiti yapan **sensör istasyonları**, verileri toplayıp ileten **baz istasyonu**, ve kullanıcıyı bilgilendiren **Android uygulaması**. LoRa'nın uzun menzil ve düşük güç tüketimi avantajı sayesinde geniş alanlarda, düşük maliyetle çalışır.

**Öne çıkanlar:** çoklu afet tespiti (deprem/sel/yangın) · geniş kapsama alanı · TCP/IP ile gerçek zamanlı iletim · WiFi + Ethernet çift bağlantı desteği · sesli/görsel/titreşimli çok katmanlı uyarı · merkezi izleme ve uyarı geçmişi

---

## 🏗️ Sistem Mimarisi

| Bileşen | Donanım | Görev |
|---|---|---|
| 📡 **Sensör İstasyonu** | ESP32 · LoRa modül · GPS · deprem/sel/yangın sensörleri | Afeti tespit eder, konum + zaman ile paketler, LoRa ile iletir |
| 🖥️ **Baz İstasyonu** | ESP32 · LoRa alıcı · Ethernet · OLED ekran · buzzer/LED | Verileri toplar, TCP/IP üzerinden Android'e aktarır, uzaktan kontrol edilir |
| 📱 **Android Uygulaması** | TCP istemci | Uyarıları haritada gösterir, geçmişi listeler, bildirim verir |

**Bağlantı şemaları:**

<p align="center">
  <img src="assets/image15.png" height="280" alt="Baz İstasyonu Bağlantı Şeması" hspace="15" />
  <img src="assets/image16.png" height="280" alt="Sensör İstasyonu Bağlantı Şeması" hspace="15" />
</p>

---

## 📱 Uygulama Ekranları

Dört ana sekme: **Harita** (renkli işaretleyicili afet konumları) · **Uyarılar** (kronolojik geçmiş + LoRa parametreleri) · **Cihazlar** (canlı durum, RSSI) · **Ayarlar** (bağlantı ve bildirim tercihleri).

<p align="center">
  <img src="assets/image8.png" width="23%" alt="Harita Görünümü" />
  <img src="assets/image9.png" width="23%" alt="Uyarılar Listesi" />
  <img src="assets/image10.png" width="23%" alt="Cihazlar" />
  <img src="assets/image11.png" width="23%" alt="Ayarlar" />
</p>

Her uyarı ve cihaz için ayrı bir detay sayfası bulunur: konum, sinyal gücü, LoRa parametreleri (frekans, bant genişliği, yayılma faktörü, kodlama oranı, iletim gücü).

<p align="center">
  <img src="assets/image12.png" width="23%" alt="Uyarı Detayı" />
  <img src="assets/image13.png" width="23%" alt="Cihaz Detayı" />
  <img src="assets/image14.png" width="23%" alt="Baz İstasyonu Detayı" />
</p>

---

## ⚙️ Kullanılan Teknolojiler

![ESP32](https://img.shields.io/badge/MCU-ESP32%20WROOM%2032U-blue)
![LoRa](https://img.shields.io/badge/RF-LoRa%20868MHz-orange)
![Ethernet](https://img.shields.io/badge/Network-WiFi%20%2B%20Ethernet-green)
![Android](https://img.shields.io/badge/App-Android-brightgreen)
![TCP/IP](https://img.shields.io/badge/Protocol-TCP%2FIP-lightgrey)
![GPS](https://img.shields.io/badge/Positioning-GPS%20(U--blox%20M8N)-yellow)

- **Sensör ↔ Baz İstasyonu:** LoRa (868 MHz)
- **Baz İstasyonu ↔ Android:** TCP/IP (WiFi ve Ethernet, çift IP desteği)
- Ana bileşenler: ESP32 WROOM 32U, Ai-Thinker RA-01SCH-P LoRa modülü, LAN8720 Ethernet modülü, U-blox M8N GPS, 1.3" OLED ekran, 18650 Li-ion pil

<details>
<summary><b>📦 Detaylı malzeme listesi</b></summary>

**Baz İstasyonu:** ESP32 WROOM 32U · LoRa RA-01SCH-P (868 MHz) · LAN8720 Ethernet modülü · 1.3" OLED · 18650 Li-ion pil + MH-CD42 voltaj yükseltici + Type-C şarj · buzzer, mavi/yeşil LED · 868 MHz LoRa anteni + SMA/IPEX konnektörler · M3 montaj malzemeleri, delikli epoksi PCB

**Sensör İstasyonu:** ESP32 WROOM 32U · LoRa RA-01SCH-P (868 MHz) · U-blox M8N GPS + seramik anten · yangın/su/titreşim sensörleri · 18650 Li-ion pil + MH-CD42 voltaj yükseltici + Type-C şarj · mavi/sarı/kırmızı LED göstergeler · 868 MHz LoRa anteni + SMA/IPEX konnektörler · M3 montaj malzemeleri, delikli epoksi PCB

</details>

---

## 🔋 Kurulum Özeti

- **Güç:** Type-C üzerinden 5V/2A şarj; ön paneldeki butona tek basış açar, çift basış kapatır
- **Sensör istasyonu:** GPS cold-start ~30–40 sn sürer, fix alındığında ve sistem hazır olduğunda LED'ler yanar; anten dik konumlandırılmalı
- **Baz istasyonu:** OLED ekranda WiFi SSID/şifre görünür; WiFi veya Ethernet üzerinden IP girilerek Android uygulamasından bağlanılır

---

## 📄 Lisans

Bu proje akademik/eğitim amaçlı geliştirilmiştir. Kullanım koşulları için repo sahibiyle iletişime geçiniz.
