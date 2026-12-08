cmake_minimum_required(VERSION 3.22)
project(flow_native_ai LANGUAGES C CXX)

if(NOT DEFINED LLAMA_CPP_DIR)
    message(FATAL_ERROR "LLAMA_CPP_DIR must point to the llama.cpp checkout")
endif()

set(BUILD_SHARED_LIBS ON CACHE BOOL "Build llama.cpp shared libraries" FORCE)
set(LLAMA_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_TOOLS OFF CACHE BOOL "" FORCE)
set(LLAMA_BUILD_SERVER OFF CACHE BOOL "" FORCE)
set(GGML_NATIVE OFF CACHE BOOL "" FORCE)
set(GGML_OPENMP OFF CACHE BOOL "" FORCE)
set(GGML_LLAMAFILE OFF CACHE BOOL "" FORCE)
set(LLAMA_OPENSSL OFF CACHE BOOL "" FORCE)
set(GGML_CPU_KLEIDIAI ON CACHE BOOL "" FORCE)

add_subdirectory(${LLAMA_CPP_DIR} llama.cpp)

add_library(flowllama SHARED flow_jni.cpp)
target_compile_features(flowllama PRIVATE cxx_std_17)
target_include_directories(flowllama PRIVATE ${LLAMA_CPP_DIR}/include)
target_link_libraries(flowllama PRIVATE llama log android)

set_target_properties(flowllama PROPERTIES
    LIBRARY_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/jniLibs/arm64-v8a")
