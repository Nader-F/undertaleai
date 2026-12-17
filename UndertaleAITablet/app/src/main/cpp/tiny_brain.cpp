// Stub: tiny_brain.cpp
// Implementación mínima para permitir compilación con CMake.
// El código real del motor de juegos Undertale no está incluido en el ZIP del proyecto.

#include <jni.h>
#include <android/log.h>

#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, "TinyBrain", __VA_ARGS__)

extern "C" JNIEXPORT jint JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeInit(JNIEnv* env, jobject thiz) {
    LOGI("tiny_brain nativeInit (stub)");
    return 0;
}

extern "C" JNIEXPORT void JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeShutdown(JNIEnv* env, jobject thiz) {
    LOGI("tiny_brain nativeShutdown (stub)");
}
