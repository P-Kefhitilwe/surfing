#pragma once

#include <string>
#include <functional>
#include <memory>
#include <thread>
#include <atomic>

#include "json.h"
#include "session.h"
#include "transfer.h"

namespace surfing {

class IpcServer {
public:
    using Handler = std::function<JsonValue(const JsonValue& payload)>;

    IpcServer(std::string pipeName, EngineSession& engine);
    ~IpcServer();

    void start();
    void stop();

    void registerHandler(std::string operation, Handler handler);

private:
    void run();
    void handleConnection(HANDLE pipe);
    JsonValue dispatch(const JsonValue& request);

    std::string pipeName_;
    EngineSession& engine_;
    std::atomic<bool> running_{false};
    std::thread serverThread_;
    HANDLE pipeHandle_ = INVALID_HANDLE_VALUE;

    std::unordered_map<std::string, Handler> handlers_;
};

} // namespace surfing
