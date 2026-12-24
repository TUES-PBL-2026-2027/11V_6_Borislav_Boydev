#include "Config.h"
#include "secrets.h"

void setup() {
  pinMode(config::PUMP_PIN, OUTPUT);
  digitalWrite(config::PUMP_PIN, LOW);

#if SIPY_DEBUG
  Serial.begin(config::SERIAL_BAUD);
#endif
  LOG("Sipy %s booting\n", config::DEVICE_ID);
}

void loop() {}
