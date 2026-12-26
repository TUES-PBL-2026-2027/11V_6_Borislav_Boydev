#pragma once

#include <Arduino.h>
#include <WiFi.h>
#include <WiFiManager.h>
#include "Config.h"

RTC_DATA_ATTR static uint8_t wifiFailedWakes = 0;

class WifiProvisioner {
 public:
  WifiProvisioner(const char* apName, const char* apPassword) : apName_(apName), apPassword_(apPassword) {}

  void begin() {
    WiFi.mode(WIFI_STA);
    manager_.setDebugOutput(false);
    manager_.setTitle(config::PORTAL_TITLE);
  }

  bool hasCredentials() { return manager_.getWiFiIsSaved(); }

  bool needsPortal() { return !hasCredentials() || wifiFailedWakes >= config::MAX_WIFI_FAILURES; }

  bool connect() {
    WiFi.begin();
    uint32_t start = millis();
    while (WiFi.status() != WL_CONNECTED && millis() - start < config::WIFI_CONNECT_TIMEOUT_S * 1000UL) {
      delay(100);
    }
    bool connected = WiFi.status() == WL_CONNECTED;
    if (connected) {
      wifiFailedWakes = 0;
    } else if (wifiFailedWakes < UINT8_MAX) {
      ++wifiFailedWakes;
    }
    LOG("Wi-Fi %s (failed wakes: %u)\n", connected ? "connected" : "not connected", wifiFailedWakes);
    return connected;
  }

  bool runPortal(uint32_t timeoutS) {
    wifiFailedWakes = 0;
    manager_.setConfigPortalTimeout(timeoutS);
    LOG("Setup portal \"%s\" open for %lu s\n", apName_, static_cast<unsigned long>(timeoutS));
    bool connected = manager_.startConfigPortal(apName_, apPassword_);
    LOG("Setup portal %s\n", connected ? "saved Wi-Fi" : "timed out");
    return connected;
  }

  void forgetCredentials() {
    manager_.resetSettings();
    LOG("Wi-Fi credentials erased\n");
  }

  bool isConnected() const { return WiFi.status() == WL_CONNECTED; }

 private:
  const char* apName_;
  const char* apPassword_;
  WiFiManager manager_;
};
