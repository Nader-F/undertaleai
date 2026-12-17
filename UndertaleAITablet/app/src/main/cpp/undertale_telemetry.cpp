// Stub: undertale_telemetry.cpp
// Implementación mínima para permitir compilación con CMake.

#include "undertale_telemetry.h"
#include <jni.h>
#include <android/log.h>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "Telemetry", __VA_ARGS__)

extern "C" JNIEXPORT jint JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeInit(JNIEnv* env, jobject thiz) {
    LOGI("undertale_telemetry nativeInit (stub)");
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeShutdown(JNIEnv* env, jobject thiz) {
    LOGI("undertale_telemetry nativeShutdown (stub)");
}
