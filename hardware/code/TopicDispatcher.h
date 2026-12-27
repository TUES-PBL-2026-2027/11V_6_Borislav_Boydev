#pragma once

#include <stddef.h>
#include <string>
#include <vector>

class TopicHandler {
 public:
  virtual ~TopicHandler() = default;
  virtual void handle(const char* payload, size_t length) = 0;
};

class TopicDispatcher {
 public:
  void subscribe(const std::string& topic, TopicHandler& handler) { routes_.push_back({topic, &handler}); }

  std::vector<std::string> topics() const {
    std::vector<std::string> list;
    for (const Route& route : routes_) {
      list.push_back(route.topic);
    }
    return list;
  }

  bool dispatch(const char* topic, const char* payload, size_t length) const {
    bool handled = false;
    for (const Route& route : routes_) {
      if (route.topic == topic) {
        route.handler->handle(payload, length);
        handled = true;
      }
    }
    return handled;
  }

 private:
  struct Route {
    std::string topic;
    TopicHandler* handler;
  };

  std::vector<Route> routes_;
};
