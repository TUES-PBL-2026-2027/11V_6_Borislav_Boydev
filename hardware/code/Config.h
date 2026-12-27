#pragma once

#include <stdint.h>
#include <time.h>

#define SIPY_DEBUG 1

#if SIPY_DEBUG
#define LOG(...) Serial.printf(__VA_ARGS__)
#else
#define LOG(...)
#endif

#define SIPY_MOCK_TEMPERATURE 0
#define SIPY_MOCK_TEMPERATURE_C 0.5f

namespace config {

constexpr const char* DEVICE_ID = "SIPY-47AC";
constexpr const char* SETUP_AP_NAME = "Sipy-47AC";

constexpr uint8_t PUMP_PIN = 25;
constexpr uint8_t BOOT_BUTTON_PIN = 0;
constexpr uint8_t DHT_PIN = 4;

constexpr uint32_t SERIAL_BAUD = 115200;

constexpr uint32_t WIFI_CONNECT_TIMEOUT_S = 15;
constexpr uint32_t PORTAL_TIMEOUT_S = 5 * 60;
constexpr uint32_t MIN_PORTAL_S = 60;
constexpr uint8_t MAX_WIFI_FAILURES = 3;
constexpr uint32_t BOOT_HOLD_MS = 5000;

constexpr const char* TIME_ZONE = "EET-2EEST,M3.5.0/3,M10.5.0/4";
constexpr const char* NTP_SERVER = "pool.ntp.org";
constexpr uint32_t NTP_TIMEOUT_MS = 10000;
constexpr uint32_t UNSYNCED_RETRY_S = 10 * 60;
constexpr time_t EARLIEST_VALID_TIME = 1767225600;

constexpr const char* PORTAL_TITLE = "Sipy";
constexpr const char* STORAGE_NAMESPACE = "sipy";

constexpr uint16_t MQTT_PORT = 8883;
constexpr uint16_t MQTT_BUFFER_SIZE = 8192;
constexpr uint16_t MQTT_KEEP_ALIVE_S = 1200;
constexpr uint16_t MQTT_CONNECT_TIMEOUT_S = 10;
constexpr uint32_t SHADOW_TIMEOUT_MS = 5000;
constexpr uint32_t MQTT_DRAIN_MS = 500;

constexpr uint32_t TELEMETRY_PERIOD_S = 30 * 60;
constexpr uint32_t WAKE_BEFORE_WATERING_S = 30;
constexpr uint32_t WATERING_WINDOW_S = 2 * 60;
constexpr uint32_t MIN_SLEEP_S = 5;

constexpr uint8_t MAX_DURATION_MIN = 60;
constexpr uint8_t MAX_SCHEDULES = 16;
constexpr float FROST_LIMIT_C = 1.0f;

}
