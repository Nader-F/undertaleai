cmake_minimum_required(VERSION 3.22.1)
project(undertale_ai LANGUAGES CXX)

add_library(
    undertale_ai
    SHARED
    tiny_brain.cpp
    undertale_telemetry.cpp
    jni_bridge.cpp
)

target_compile_options(
    undertale_ai
    PRIVATE
    -O3
    -ffast-math
    -fno-exceptions
    -fno-rtti
    -Wall
)

find_library(log-lib log)

target_link_libraries(
    undertale_ai
    ${log-lib}
    dl
)
