#include "ipc_server.h"
#include "session.h"
#include "transfer.h"
#include "types.h"

#include <windows.h>
#include <iostream>
#include <string>
#include <unordered_map>
#include <sstream>

#include <libtorrent/torrent_handle.hpp>
#include <libtorrent/torrent_status.hpp>
#include <libtorrent/file_storage.hpp>
#include <libtorrent/torrent_info.hpp>
#include <libtorrent/alert.hpp>
#include <libtorrent/alert_types.hpp>

using namespace surfing;

namespace {

std::string generateUuid() {
    static std::atomic<int64_t> counter{0};
    std::ostringstream oss;
    oss << "engine-" << ++counter << "-" << GetCurrentProcessId();
    return oss.str();
}

} // namespace

int main() {
    std::cout << "SURFING Torrent Engine starting..." << std::endl;

    EngineSession engine;
    engine.start();

    IpcServer ipc("\\\\.\\pipe\\surfing-ipc", engine);

    std::string savePath = ".";
    std::unordered_map<std::string, std::shared_ptr<Transfer>> transfers;

    ipc.registerHandler("ENGINE_HEALTH", [&](const JsonValue&) {
        JsonValue obj = JsonValue::makeObject();
        obj["status"] = JsonValue("ok");
        obj["version"] = JsonValue("1.0.0");
        return obj;
    });

    ipc.registerHandler("ADD_MAGNET", [&](const JsonValue& payload) {
        std::string magnetUri = payload["magnetUri"].asString();
        lt::add_torrent_params params = engine.parseMagnet(magnetUri);
        params.save_path = savePath;

        std::string jobId = payload.has("jobId") ? payload["jobId"].asString() : generateUuid();
        lt::torrent_handle handle = engine.addTorrent(params);

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);

        transfers[jobId] = std::make_shared<Transfer>(handle, jobId);

        return result;
    });

    ipc.registerHandler("ADD_TORRENT_FILE", [&](const JsonValue& payload) {
        std::string filePath = payload["filePath"].asString();
        lt::add_torrent_params params = engine.parseTorrentFile(filePath);
        params.save_path = savePath;

        std::string jobId = payload.has("jobId") ? payload["jobId"].asString() : generateUuid();
        lt::torrent_handle handle = engine.addTorrent(params);

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);

        transfers[jobId] = std::make_shared<Transfer>(handle, jobId);

        return result;
    });

    ipc.registerHandler("GET_METADATA", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }

        TorrentMetadata meta = it->second->getMetadata();

        JsonValue result = JsonValue::makeObject();
        result["name"] = JsonValue(meta.name);
        result["infohash"] = JsonValue(meta.infohash);
        result["totalSize"] = JsonValue(meta.totalSize);
        result["fileCount"] = JsonValue(static_cast<int64_t>(meta.fileCount));

        JsonValue filesObj = JsonValue::makeObject();
        for (const auto& f : meta.files) {
            JsonValue fo = JsonValue::makeObject();
            fo["index"] = JsonValue(static_cast<int64_t>(f.index));
            fo["path"] = JsonValue(f.path);
            fo["size"] = JsonValue(static_cast<double>(f.size));
            filesObj["file_" + std::to_string(f.index)] = fo;
        }
        result["files"] = filesObj;

        return result;
    });

    ipc.registerHandler("GET_FILES", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }

        std::vector<FileInfo> files = it->second->getFiles();
        JsonValue result = JsonValue::makeObject();
        JsonValue filesObj = JsonValue::makeObject();
        for (const auto& f : files) {
            JsonValue fo = JsonValue::makeObject();
            fo["index"] = JsonValue(static_cast<int64_t>(f.index));
            fo["path"] = JsonValue(f.path);
            fo["size"] = JsonValue(static_cast<double>(f.size));
            fo["downloaded"] = JsonValue(static_cast<double>(f.downloaded));
            fo["selected"] = JsonValue(f.selected);
            fo["completionStatus"] = JsonValue(f.completionStatus);
            filesObj["file_" + std::to_string(f.index)] = fo;
        }
        result["files"] = filesObj;
        return result;
    });

    ipc.registerHandler("SELECT_FILES", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }

        std::vector<int> indices;
        const JsonValue& idxArr = payload["fileIndices"];
        if (idxArr.isArray()) {
            for (const auto& v : idxArr.asArray()) {
                indices.push_back(static_cast<int>(v.asNumber()));
            }
        }

        it->second->selectFiles(indices);

        auto ti = it->second->handle().torrent_file();
        int64_t selectedTotal = 0;
        if (ti) {
            for (int idx : indices) {
                if (idx >= 0 && idx < ti->files().num_files()) {
                    selectedTotal += ti->files().file_size(lt::file_index_t(idx));
                }
            }
        }

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["selectedTotalSize"] = JsonValue(static_cast<double>(selectedTotal));
        return result;
    });

    ipc.registerHandler("START_TRANSFER", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }
        it->second->start();

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["status"] = JsonValue("DOWNLOADING");
        return result;
    });

    ipc.registerHandler("PAUSE_TRANSFER", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }
        it->second->pause();

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["status"] = JsonValue("PAUSED");
        return result;
    });

    ipc.registerHandler("RESUME_TRANSFER", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }
        it->second->resume();

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["status"] = JsonValue("DOWNLOADING");
        return result;
    });

    ipc.registerHandler("CANCEL_TRANSFER", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }
        it->second->cancel();

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["status"] = JsonValue("CANCELLED");
        return result;
    });

    ipc.registerHandler("REMOVE_TRANSFER", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }
        it->second->remove();
        transfers.erase(it);

        JsonValue result = JsonValue::makeObject();
        result["jobId"] = JsonValue(jobId);
        result["status"] = JsonValue("REMOVED");
        return result;
    });

    ipc.registerHandler("GET_TRANSFER_STATUS", [&](const JsonValue& payload) {
        std::string jobId = payload["jobId"].asString();
        auto it = transfers.find(jobId);
        if (it == transfers.end()) {
            throw std::runtime_error("unknown job: " + jobId);
        }

        TransferStats stats = it->second->getStats();

        JsonValue result = JsonValue::makeObject();
        result["status"] = JsonValue(stats.status);
        result["progress"] = JsonValue(stats.progress);
        result["downloadedBytes"] = JsonValue(static_cast<double>(stats.downloadedBytes));
        result["totalBytes"] = JsonValue(static_cast<double>(stats.totalBytes));
        result["downloadSpeed"] = JsonValue(static_cast<double>(stats.downloadSpeed));
        result["uploadSpeed"] = JsonValue(static_cast<double>(stats.uploadSpeed));
        if (!stats.errorMessage.empty()) {
            result["errorMessage"] = JsonValue(stats.errorMessage);
        }
        return result;
    });

    ipc.registerHandler("SET_SETTINGS", [&](const JsonValue& payload) {
        lt::settings_pack sp;
        bool hasSp = false;
        if (payload.has("downloadDirectory")) {
            std::string dir = payload["downloadDirectory"].asString();
            if (!dir.empty()) savePath = dir;
        }
        if (payload.has("maxConnectionsPerTorrent")) {
            sp.set_int(lt::settings_pack::connections_limit, static_cast<int>(payload["maxConnectionsPerTorrent"].asNumber()));
            hasSp = true;
        }
        if (payload.has("downloadBandwidthLimit")) {
            int kb = static_cast<int>(payload["downloadBandwidthLimit"].asNumber());
            sp.set_int(lt::settings_pack::download_rate_limit, kb > 0 ? kb * 1024 : 0);
            hasSp = true;
        }
        if (payload.has("uploadBandwidthLimit")) {
            int kb = static_cast<int>(payload["uploadBandwidthLimit"].asNumber());
            sp.set_int(lt::settings_pack::upload_rate_limit, kb > 0 ? kb * 1024 : 0);
            hasSp = true;
        }
        if (payload.has("maxActiveTorrents")) {
            int n = static_cast<int>(payload["maxActiveTorrents"].asNumber());
            if (n > 0) {
                sp.set_int(lt::settings_pack::active_downloads, n);
                sp.set_int(lt::settings_pack::active_seeds, n);
                hasSp = true;
            }
        }
        if (hasSp) engine.session().apply_settings(sp);
        JsonValue result = JsonValue::makeObject();
        result["status"] = JsonValue("ok");
        result["savePath"] = JsonValue(savePath);
        return result;
    });

    ipc.registerHandler("GET_ENGINE_VERSION", [&](const JsonValue&) {
        JsonValue result = JsonValue::makeObject();
        result["version"] = JsonValue("1.0.0");
        result["libtorrent"] = JsonValue(std::string(LIBTORRENT_VERSION));
        return result;
    });

    ipc.registerHandler("SHUTDOWN", [&](const JsonValue&) {
        ipc.stop();
        engine.stop();
        JsonValue result = JsonValue::makeObject();
        result["status"] = JsonValue("shutting_down");
        return result;
    });

    ipc.start();

    std::cout << "SURFING Torrent Engine running. Pipe: \\\\.\\pipe\\surfing-ipc" << std::endl;

    // Wait for shutdown
    while (true) {
        std::this_thread::sleep_for(std::chrono::seconds(1));
    }

    return 0;
}
