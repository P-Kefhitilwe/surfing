#include "session.h"

#include <libtorrent/bdecode.hpp>
#include <libtorrent/file_storage.hpp>
#include <libtorrent/torrent_info.hpp>
#include <libtorrent/alert.hpp>
#include <libtorrent/alert_types.hpp>
#include <libtorrent/magnet_uri.hpp>
#include <libtorrent/read_resume_data.hpp>
#include <libtorrent/write_resume_data.hpp>

#include <fstream>
#include <sstream>
#include <iostream>

namespace surfing {

EngineSession::EngineSession()
    : session_(lt::session_params{}) {
    running_ = false;
}

EngineSession::~EngineSession() {
    stop();
}

void EngineSession::start() {
    if (running_) return;
    running_ = true;
}

void EngineSession::stop() {
    if (!running_) return;
    session_.abort();
    running_ = false;
}

lt::add_torrent_params EngineSession::parseMagnet(const std::string& magnetUri) {
    lt::error_code ec;
    lt::add_torrent_params params = lt::parse_magnet_uri(magnetUri, ec);
    if (ec) {
        throw std::runtime_error("failed to parse magnet URI: " + ec.message());
    }
    params.save_path = ".";
    params.flags &= ~lt::torrent_flags::auto_managed;
    return params;
}

lt::add_torrent_params EngineSession::parseTorrentFile(const std::string& filePath) {
    std::ifstream file(filePath, std::ios::binary);
    if (!file.is_open()) {
        throw std::runtime_error("cannot open torrent file: " + filePath);
    }
    std::stringstream buffer;
    buffer << file.rdbuf();
    std::string contents = buffer.str();

    lt::error_code ec;
    lt::bdecode_node node = lt::bdecode(contents, ec);
    if (ec) {
        throw std::runtime_error("failed to bdecode torrent file: " + ec.message());
    }

    lt::add_torrent_params params;
    params.ti = std::make_shared<lt::torrent_info>(node, ec);
    if (ec) {
        throw std::runtime_error("failed to create torrent_info: " + ec.message());
    }
    params.save_path = ".";
    params.flags &= ~lt::torrent_flags::auto_managed;
    return params;
}

lt::torrent_handle EngineSession::addTorrent(lt::add_torrent_params params) {
    lt::error_code ec;
    return session_.add_torrent(params, ec);
}

} // namespace surfing