#pragma once

#include <string>
#include <memory>
#include <unordered_map>

#include <libtorrent/torrent_handle.hpp>
#include <libtorrent/session.hpp>

#include "types.h"

namespace surfing {

class Transfer {
public:
    Transfer(lt::torrent_handle handle, std::string id);
    ~Transfer();

    lt::torrent_handle& handle() { return handle_; }
    const std::string& id() const { return id_; }

    void selectFiles(const std::vector<int>& indices);
    void start();
    void pause();
    void resume();
    void cancel();
    void remove();

    TransferStats getStats() const;
    TorrentMetadata getMetadata() const;
    std::vector<FileInfo> getFiles() const;

    bool isValid() const;

private:
    lt::torrent_handle handle_;
    std::string id_;
    bool started_ = false;
};

} // namespace surfing
