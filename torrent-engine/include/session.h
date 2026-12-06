#pragma once

#include <string>
#include <memory>
#include <functional>

#include <libtorrent/session.hpp>
#include <libtorrent/torrent_handle.hpp>
#include <libtorrent/add_torrent_params.hpp>

#include "types.h"

namespace surfing {

class EngineSession {
public:
    EngineSession();
    ~EngineSession();

    void start();
    void stop();

    lt::session& session() { return session_; }

    lt::add_torrent_params parseMagnet(const std::string& magnetUri);
    lt::add_torrent_params parseTorrentFile(const std::string& filePath);

    lt::torrent_handle addTorrent(lt::add_torrent_params params);

private:
    lt::session session_;
    bool running_ = false;
};

} // namespace surfing
