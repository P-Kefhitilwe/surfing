cmake_minimum_required(VERSION 3.25)
project(surfing_node LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_WINDOWS_EXPORT_ALL_SYMBOLS ON)

include(FetchContent)
include(CTest)

# libtorrent source (cloned locally with submodules)
set(LIBTORRENT_SOURCE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/third_party/libtorrent" CACHE PATH "Path to libtorrent source")

option(BUILD_TESTING "Build unit tests" OFF)
option(LIBTORRENT_SHARED "Build libtorrent as shared library" OFF)

# Directories
set(ENGINE_SRC "${CMAKE_CURRENT_SOURCE_DIR}/src")
set(ENGINE_INC "${CMAKE_CURRENT_SOURCE_DIR}/include")

# Executable
add_executable(surfing_node
    ${ENGINE_SRC}/main.cpp
    ${ENGINE_SRC}/ipc_server.cpp
    ${ENGINE_SRC}/session.cpp
    ${ENGINE_SRC}/transfer.cpp
    ${ENGINE_SRC}/json.cpp
)

target_include_directories(surfing_node PRIVATE ${ENGINE_INC})

# Add libtorrent as subdirectory (it handles its own Boost dependency)
add_subdirectory(${LIBTORRENT_SOURCE_DIR} ${CMAKE_CURRENT_BINARY_DIR}/libtorrent-build)

# Link libtorrent statically
target_link_libraries(surfing_node PRIVATE torrent-rasterbar)

target_compile_definitions(surfing_node PRIVATE
    TORRENT_USE_OPENSSL
    TORRENT_DISABLE_EXTENSIONS
    TORRENT_DISABLE_DHT
    TORRENT_NO_DEPRECATE
    BOOST_ALL_NO_LIB
    BOOST_ASIO_STANDALONE
)

if(MSVC)
    target_compile_options(surfing_node PRIVATE /W4 /EHsc /FI"malloc.h")
    target_compile_definitions(surfing_node PRIVATE
        _WIN32_WINNT=0x0601
        _CRT_SECURE_NO_WARNINGS
        _CRT_NONSTDC_NO_DEPRECATE
        BOOST_USE_WINDOWS_H
        BOOST_ALL_NO_LIB
    )
else()
    target_compile_options(surfing_node PRIVATE -Wall -Wextra -Werror -pedantic)
endif()

# Tests
if(BUILD_TESTING)
    enable_testing()
    add_subdirectory(tests)
endif()

install(TARGETS surfing_node RUNTIME DESTINATION bin)

