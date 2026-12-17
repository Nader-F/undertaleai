#pragma once

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT jint JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeInit(JNIEnv* env, jobject thiz);

JNIEXPORT void JNICALL
Java_com_companyname_empty_RunnerJNILib_nativeShutdown(JNIEnv* env, jobject thiz);

#ifdef __cplusplus
}
#endif
