#include "ipc_server.h"

#include <windows.h>
#include <sstream>
#include <iostream>
#include <algorithm>

#include <libtorrent/torrent_handle.hpp>
#include <libtorrent/torrent_status.hpp>
#include <libtorrent/file_storage.hpp>
#include <libtorrent/torrent_info.hpp>
#include <libtorrent/bdecode.hpp>

namespace surfing {

namespace {

std::string generateId() {
    static std::atomic<int64_t> counter{0};
    return "req-" + std::to_string(++counter);
}

JsonValue makeResult(JsonValue v) {
    JsonValue obj = JsonValue::makeObject();
    obj["success"] = JsonValue(true);
    obj["result"] = std::move(v);
    return obj;
}

JsonValue makeError(std::string code, std::string message) {
    JsonValue err = JsonValue::makeObject();
    err["code"] = JsonValue(std::move(code));
    err["message"] = JsonValue(std::move(message));
    JsonValue obj = JsonValue::makeObject();
    obj["success"] = JsonValue(false);
    obj["error"] = std::move(err);
    return obj;
}

std::string statusToString(lt::torrent_status::state_t state) {
    switch (state) {
        case lt::torrent_status::checking_files: return "VERIFYING";
        case lt::torrent_status::downloading: return "DOWNLOADING";
        case lt::torrent_status::finished: return "COMPLETED";
        case lt::torrent_status::seeding: return "COMPLETED";
        case lt::torrent_status::checking_resume_data: return "FETCHING_METADATA";
        default: return "QUEUED";
    }
}

} // namespace

IpcServer::IpcServer(std::string pipeName, EngineSession& engine)
    : pipeName_(std::move(pipeName)), engine_(engine) {}

IpcServer::~IpcServer() {
    stop();
}

void IpcServer::registerHandler(std::string operation, Handler handler) {
    handlers_[std::move(operation)] = std::move(handler);
}

JsonValue IpcServer::dispatch(const JsonValue& request) {
    std::string op = request["operation"].asString();
    const JsonValue& payload = request["payload"];

    auto it = handlers_.find(op);
    if (it == handlers_.end()) {
        return makeError("UNKNOWN_OPERATION", "unknown operation: " + op);
    }

    try {
        JsonValue result = it->second(payload);
        return makeResult(std::move(result));
    } catch (const std::exception& e) {
        return makeError("OPERATION_ERROR", e.what());
    } catch (...) {
        return makeError("OPERATION_ERROR", "unknown error");
    }
}

void IpcServer::start() {
    if (running_) return;
    running_ = true;
    serverThread_ = std::thread(&IpcServer::run, this);
}

void IpcServer::stop() {
    if (!running_) return;
    running_ = false;
    if (pipeHandle_ != INVALID_HANDLE_VALUE) {
        DisconnectNamedPipe(pipeHandle_);
        CloseHandle(pipeHandle_);
        pipeHandle_ = INVALID_HANDLE_VALUE;
    }
    if (serverThread_.joinable()) {
        serverThread_.join();
    }
}

void IpcServer::run() {
    while (running_) {
        pipeHandle_ = CreateNamedPipeA(
            pipeName_.c_str(),
            PIPE_ACCESS_DUPLEX,
            PIPE_TYPE_MESSAGE | PIPE_READMODE_MESSAGE | PIPE_WAIT,
            PIPE_UNLIMITED_INSTANCES,
            4096, 4096, 0, nullptr);

        if (pipeHandle_ == INVALID_HANDLE_VALUE) {
            std::cerr << "Failed to create named pipe: " << GetLastError() << std::endl;
            std::this_thread::sleep_for(std::chrono::milliseconds(1000));
            continue;
        }

        if (!ConnectNamedPipe(pipeHandle_, nullptr)) {
            DWORD err = GetLastError();
            if (err != ERROR_PIPE_CONNECTED) {
                DisconnectNamedPipe(pipeHandle_);
                CloseHandle(pipeHandle_);
                pipeHandle_ = INVALID_HANDLE_VALUE;
                continue;
            }
        }

        handleConnection(pipeHandle_);

        DisconnectNamedPipe(pipeHandle_);
        CloseHandle(pipeHandle_);
        pipeHandle_ = INVALID_HANDLE_VALUE;
    }
}

void IpcServer::handleConnection(HANDLE pipe) {
    char buffer[4096];
    std::string accumulated;

    while (running_) {
        DWORD bytesRead = 0;
        if (!ReadFile(pipe, buffer, sizeof(buffer) - 1, &bytesRead, nullptr)) {
            break;
        }
        buffer[bytesRead] = '\0';
        accumulated += buffer;

        // Process complete messages (newline-delimited)
        size_t newlinePos;
        while ((newlinePos = accumulated.find('\n')) != std::string::npos) {
            std::string line = accumulated.substr(0, newlinePos);
            accumulated = accumulated.substr(newlinePos + 1);

            if (line.empty()) continue;

            try {
                JsonValue request = jsonParse(line);
                JsonValue response = dispatch(request);
                std::string responseStr = jsonSerialize(response) + "\n";

                DWORD bytesWritten = 0;
                WriteFile(pipe, responseStr.c_str(), static_cast<DWORD>(responseStr.size()), &bytesWritten, nullptr);
            } catch (const std::exception& e) {
                JsonValue errorResp = makeError("PARSE_ERROR", e.what());
                std::string errorStr = jsonSerialize(errorResp) + "\n";
                DWORD bytesWritten = 0;
                WriteFile(pipe, errorStr.c_str(), static_cast<DWORD>(errorStr.size()), &bytesWritten, nullptr);
            }
        }
    }
}

} // namespace surfing
