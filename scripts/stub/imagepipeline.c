#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <stdint.h>
#define F(n) JNIEXPORT
JNIEXPORT jint JNI_OnLoad(JavaVM* vm, void* r) { return JNI_VERSION_1_6; }
JNIEXPORT jlong JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeAllocate(JNIEnv* e, jclass c, jint n) { return (jlong)(intptr_t)malloc(n > 0 ? n : 1); }
JNIEXPORT void JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeFree(JNIEnv* e, jclass c, jlong p) { free((void*)(intptr_t)p); }
JNIEXPORT void JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeCopyToByteArray(JNIEnv* e, jclass c, jlong p, jbyteArray a, jint off, jint n) { (*e)->SetByteArrayRegion(e, a, off, n, (const jbyte*)(intptr_t)p); }
JNIEXPORT void JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeCopyFromByteArray(JNIEnv* e, jclass c, jlong p, jbyteArray a, jint off, jint n) { (*e)->GetByteArrayRegion(e, a, off, n, (jbyte*)(intptr_t)p); }
JNIEXPORT void JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeMemcpy(JNIEnv* e, jclass c, jlong d, jlong s, jint n) { memcpy((void*)(intptr_t)d, (void*)(intptr_t)s, n); }
JNIEXPORT jbyte JNICALL Java_com_facebook_imagepipeline_memory_NativeMemoryChunk_nativeReadByte(JNIEnv* e, jclass c, jlong p) { return *(jbyte*)(intptr_t)p; }
