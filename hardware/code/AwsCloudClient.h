#pragma once

#include <Arduino.h>
#include <PubSubClient.h>
#include <WiFi.h>
#include <WiFiClientSecure.h>
#include <string>
#include <vector>
#include "Clock.h"
#include "CloudClient.h"
#include "CloudJson.h"
#include "Config.h"
#include "TopicDispatcher.h"
#include "Types.h"

struct ShadowInbox {
  bool answered = false;
  CloudUpdate fetched{false, {}, false, 0};
  CloudUpdate delta{false, {}, false, 0};
};

class ShadowAcceptedHandler : public TopicHandler {
 public:
  explicit ShadowAcceptedHandler(ShadowInbox& inbox) : inbox_(inbox) {}

  void handle(const char* payload, size_t length) override {
    inbox_.answered = true;
    if (!CloudJson::parseShadowDocument(payload, length, inbox_.fetched)) {
      inbox_.fetched = CloudUpdate{false, {}, false, 0};
      LOG("Shadow document unreadable\n");
    }
  }

 private:
  ShadowInbox& inbox_;
};

class ShadowRejectedHandler : public TopicHandler {
 public:
  explicit ShadowRejectedHandler(ShadowInbox& inbox) : inbox_(inbox) {}

  void handle(const char* payload, size_t length) override {
    inbox_.answered = true;
    LOG("Shadow get rejected: %.*s\n", static_cast<int>(length), payload);
  }

 private:
  ShadowInbox& inbox_;
};

class ShadowDeltaHandler : public TopicHandler {
 public:
  explicit ShadowDeltaHandler(ShadowInbox& inbox) : inbox_(inbox) {}

  void handle(const char* payload, size_t length) override {
    CloudUpdate change{false, {}, false, 0};
    if (!CloudJson::parseDelta(payload, length, change)) {
      LOG("Shadow delta unreadable\n");
      return;
    }
    if (change.hasSchedules) {
      inbox_.delta.hasSchedules = true;
      inbox_.delta.schedules = change.schedules;
    }
    if (change.hasSkipToken) {
      inbox_.delta.hasSkipToken = true;
      inbox_.delta.skipToken = change.skipToken;
    }
    LOG("Shadow delta received\n");
  }

 private:
  ShadowInbox& inbox_;
};

class AwsCloudClient : public CloudClient {
 public:
  AwsCloudClient(const char* thingName, const char* endpoint, const char* rootCa, const char* certificate,
                 const char* privateKey, Clock& clock)
      : thingName_(thingName),
        endpoint_(endpoint),
        rootCa_(rootCa),
        certificate_(certificate),
        privateKey_(privateKey),
        clock_(clock),
        telemetryTopic_(std::string("sipy/") + thingName + "/telemetry"),
        shadowTopic_(std::string("$aws/things/") + thingName + "/shadow"),
        acceptedHandler_(inbox_),
        rejectedHandler_(inbox_),
        deltaHandler_(inbox_),
        mqtt_(net_) {
    dispatcher_.subscribe(shadowTopic_ + "/get/accepted", acceptedHandler_);
    dispatcher_.subscribe(shadowTopic_ + "/get/rejected", rejectedHandler_);
    dispatcher_.subscribe(shadowTopic_ + "/update/delta", deltaHandler_);
  }

  bool publishReading(const ClimateReading& r) override {
    return publish(telemetryTopic_, CloudJson::reading(r, clock_.isSynced() ? clock_.now() : CloudJson::UNKNOWN_TIME));
  }

  CloudUpdate syncShadow() override {
    if (!ensureConnected()) {
      return CloudUpdate{false, {}, false, 0};
    }
    inbox_.answered = false;
    inbox_.fetched = CloudUpdate{false, {}, false, 0};
    if (!publish(shadowTopic_ + "/get", "")) {
      return CloudUpdate{false, {}, false, 0};
    }
    uint32_t start = millis();
    while (!inbox_.answered && mqtt_.connected() && millis() - start < config::SHADOW_TIMEOUT_MS) {
      mqtt_.loop();
      delay(10);
    }
    if (!inbox_.answered) {
      LOG("Shadow get timed out\n");
    }
    return inbox_.fetched;
  }

  bool publishWatering(const WateringEvent& e) override { return publish(telemetryTopic_, CloudJson::watering(e)); }

  CloudUpdate takeDelta() override {
    uint32_t start = millis();
    while (mqtt_.connected() && millis() - start < config::MQTT_DRAIN_MS) {
      mqtt_.loop();
      delay(10);
    }
    CloudUpdate delta = inbox_.delta;
    inbox_.delta = CloudUpdate{false, {}, false, 0};
    return delta;
  }

  bool reportState(const std::vector<Schedule>& schedules, uint64_t skipToken) override {
    return publish(shadowTopic_ + "/update", CloudJson::reported(schedules, skipToken));
  }

  void disconnect() override {
    if (mqtt_.connected()) {
      mqtt_.loop();
      mqtt_.disconnect();
      LOG("MQTT disconnected\n");
    }
    net_.stop();
  }

 private:
  bool ensureConnected() {
    if (mqtt_.connected()) {
      return true;
    }
    if (connectFailed_ || WiFi.status() != WL_CONNECTED || !clock_.isSynced()) {
      return false;
    }
    net_.setCACert(rootCa_);
    net_.setCertificate(certificate_);
    net_.setPrivateKey(privateKey_);
    net_.setConnectionTimeout(config::MQTT_CONNECT_TIMEOUT_S * 1000UL);
    net_.setHandshakeTimeout(config::MQTT_CONNECT_TIMEOUT_S);
    mqtt_.setServer(endpoint_, config::MQTT_PORT);
    mqtt_.setBufferSize(config::MQTT_BUFFER_SIZE);
    mqtt_.setKeepAlive(config::MQTT_KEEP_ALIVE_S);
    mqtt_.setSocketTimeout(config::MQTT_CONNECT_TIMEOUT_S);
    mqtt_.setCallback([this](char* topic, uint8_t* payload, unsigned int length) {
      dispatcher_.dispatch(topic, reinterpret_cast<const char*>(payload), length);
    });
    if (!mqtt_.connect(thingName_)) {
      connectFailed_ = true;
      LOG("MQTT connect failed, state %d\n", mqtt_.state());
      net_.stop();
      return false;
    }
    for (const std::string& topic : dispatcher_.topics()) {
      mqtt_.subscribe(topic.c_str());
    }
    LOG("MQTT connected\n");
    return true;
  }

  bool publish(const std::string& topic, const std::string& payload) {
    if (!ensureConnected()) {
      return false;
    }
    bool sent = mqtt_.publish(topic.c_str(), payload.c_str());
    mqtt_.loop();
    LOG("MQTT %s %s %s\n", sent ? "sent" : "failed", topic.c_str(), payload.c_str());
    return sent;
  }

  const char* thingName_;
  const char* endpoint_;
  const char* rootCa_;
  const char* certificate_;
  const char* privateKey_;
  Clock& clock_;
  const std::string telemetryTopic_;
  const std::string shadowTopic_;
  ShadowInbox inbox_;
  ShadowAcceptedHandler acceptedHandler_;
  ShadowRejectedHandler rejectedHandler_;
  ShadowDeltaHandler deltaHandler_;
  TopicDispatcher dispatcher_;
  WiFiClientSecure net_;
  PubSubClient mqtt_;
  bool connectFailed_ = false;
};
