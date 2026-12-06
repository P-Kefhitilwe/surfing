#include "transfer.h"

#include <libtorrent/alert_types.hpp>
#include <libtorrent/torrent_status.hpp>
#include <libtorrent/file_storage.hpp>
#include <libtorrent/torrent_info.hpp>
#include <libtorrent/read_resume_data.hpp>
#include <libtorrent/write_resume_data.hpp>
#include <libtorrent/hex.hpp>

#include <iostream>

namespace surfing {

Transfer::Transfer(lt::torrent_handle handle, std::string id)
    : handle_(std::move(handle)), id_(std::move(id)) {}

Transfer::~Transfer() {
    if (started_) {
        handle_.pause();
    }
}

void Transfer::selectFiles(const std::vector<int>& indices) {
    auto ti = handle_.torrent_file();
    if (!ti) return;

    lt::file_storage const& fs = ti->files();

    // First, unselect all files
    for (int i = 0; i < fs.num_files(); ++i) {
        handle_.file_priority(lt::file_index_t(i), lt::download_priority_t(0));
    }

    // Then select requested files
    for (int idx : indices) {
        if (idx >= 0 && idx < fs.num_files()) {
            handle_.file_priority(lt::file_index_t(idx), lt::download_priority_t(1));
        }
    }
}

void Transfer::start() {
    if (!started_) {
        handle_.resume();
        started_ = true;
    }
}

void Transfer::pause() {
    handle_.pause();
}

void Transfer::resume() {
    handle_.resume();
}

void Transfer::cancel() {
    handle_.pause();
}

void Transfer::remove() {
    // Removal is handled by session; here just pause
    handle_.pause();
}

TransferStats Transfer::getStats() const {
    TransferStats stats;
    if (!handle_.is_valid()) {
        stats.status = "INVALID";
        return stats;
    }

    lt::torrent_status st = handle_.status();

    switch (st.state) {
        case lt::torrent_status::checking_files: stats.status = "VERIFYING"; break;
        case lt::torrent_status::downloading: stats.status = "DOWNLOADING"; break;
        case lt::torrent_status::finished: stats.status = "COMPLETED"; break;
        case lt::torrent_status::seeding: stats.status = "COMPLETED"; break;
        case lt::torrent_status::checking_resume_data: stats.status = "FETCHING_METADATA"; break;
        default: stats.status = "QUEUED"; break;
    }

    stats.progress = st.progress * 100.0;
    stats.downloadedBytes = st.total_done;
    stats.totalBytes = st.total;
    stats.downloadSpeed = st.download_rate;
    stats.uploadSpeed = st.upload_rate;

    return stats;
}

TorrentMetadata Transfer::getMetadata() const {
    TorrentMetadata meta;
    auto ti = handle_.torrent_file();
    if (!ti) return meta;

    meta.name = ti->name();
    auto best = handle_.info_hashes().get_best();
    meta.infohash = lt::aux::to_hex({reinterpret_cast<char const*>(best.data()), static_cast<int>(best.size())});

    meta.totalSize = ti->total_size();
    meta.fileCount = ti->files().num_files();

    for (int i = 0; i < ti->files().num_files(); ++i) {
        FileInfo fi;
        fi.index = i;
        fi.path = ti->files().file_path(lt::file_index_t(i));
        fi.size = ti->files().file_size(lt::file_index_t(i));
        fi.downloaded = 0;
        fi.selected = false;
        fi.completionStatus = "NOT_STARTED";
        meta.files.push_back(fi);
    }

    return meta;
}

std::vector<FileInfo> Transfer::getFiles() const {
    std::vector<FileInfo> files;
    auto ti = handle_.torrent_file();
    if (!ti) return files;

    for (int i = 0; i < ti->files().num_files(); ++i) {
        FileInfo fi;
        fi.index = i;
        fi.path = ti->files().file_path(lt::file_index_t(i));
        fi.size = ti->files().file_size(lt::file_index_t(i));
        fi.downloaded = 0;
        fi.selected = (handle_.file_priority(lt::file_index_t(i)) > lt::download_priority_t(0));
        fi.completionStatus = "NOT_STARTED";
        files.push_back(fi);
    }

    return files;
}

bool Transfer::isValid() const {
    return handle_.is_valid();
}

} // namespace surfing