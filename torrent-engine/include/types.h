#pragma once

#include <string>
#include <cstdint>

namespace surfing {

struct TransferStats {
    std::string status;
    double progress = 0.0;
    int64_t downloadedBytes = 0;
    int64_t totalBytes = 0;
    int64_t downloadSpeed = 0;
    int64_t uploadSpeed = 0;
    std::string errorMessage;
};

struct FileInfo {
    int index = 0;
    std::string path;
    int64_t size = 0;
    int64_t downloaded = 0;
    bool selected = false;
    std::string completionStatus; // NOT_STARTED, PARTIAL, COMPLETE
};

struct TorrentMetadata {
    std::string name;
    std::string infohash;
    int64_t totalSize = 0;
    int fileCount = 0;
    std::vector<FileInfo> files;
};

} // namespace surfing
