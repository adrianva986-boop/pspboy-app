#include <jni.h>
#include <stdlib.h>
#include <string.h>

static int g_frame_counter = 0;
static int g_width = 160;
static int g_height = 144;
static jintArray g_pixels = NULL;

JNIEXPORT jstring JNICALL
Java_com_pspboy_Emu_nativeLoadCore(JNIEnv *env, jclass clazz, jstring corePath, jstring systemDir, jstring saveDir) {
    (void)clazz;
    (void)corePath;
    (void)systemDir;
    (void)saveDir;
    return NULL;
}

JNIEXPORT jobjectArray JNICALL
Java_com_pspboy_Emu_nativeCoreInfo(JNIEnv *env, jclass clazz) {
    (void)clazz;
    jclass strClass = (*env)->FindClass(env, "java/lang/String");
    jobjectArray arr = (*env)->NewObjectArray(env, 5, strClass, NULL);
    (*env)->SetObjectArrayElement(env, arr, 0, (*env)->NewStringUTF(env, "PSP Boy Core"));
    (*env)->SetObjectArrayElement(env, arr, 1, (*env)->NewStringUTF(env, "1.0"));
    (*env)->SetObjectArrayElement(env, arr, 2, (*env)->NewStringUTF(env, "gb|gbc|gba|nes|bin|iso|zip"));
    (*env)->SetObjectArrayElement(env, arr, 3, (*env)->NewStringUTF(env, ""));
    (*env)->SetObjectArrayElement(env, arr, 4, (*env)->NewStringUTF(env, "0"));
    return arr;
}

JNIEXPORT jstring JNICALL
Java_com_pspboy_Emu_nativeLoadGame(JNIEnv *env, jclass clazz, jstring romPath, jstring saveBase) {
    (void)clazz;
    (void)romPath;
    (void)saveBase;
    g_frame_counter = 0;
    return NULL;
}

JNIEXPORT jdoubleArray JNICALL
Java_com_pspboy_Emu_nativeAvInfo(JNIEnv *env, jclass clazz) {
    (void)clazz;
    jdoubleArray out = (*env)->NewDoubleArray(env, 5);
    jdouble vals[5] = { 60.0, 44100.0, (jdouble)g_width, (jdouble)g_height, (jdouble)g_width / (jdouble)g_height };
    (*env)->SetDoubleArrayRegion(env, out, 0, 5, vals);
    return out;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeRun(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    g_frame_counter++;
}

JNIEXPORT jint JNICALL
Java_com_pspboy_Emu_nativeFrameInfo(JNIEnv *env, jclass clazz) {
    (void)env;
    (void)clazz;
    return ((g_width & 0xffff) << 16) | (g_height & 0xffff);
}

JNIEXPORT jobject JNICALL
Java_com_pspboy_Emu_nativeFrameBuffer(JNIEnv *env, jclass clazz) {
    (void)clazz;
    size_t bytes = (size_t)(g_width * g_height * 4);
    void *buf = malloc(bytes);
    if (!buf) return NULL;
    unsigned int *px = (unsigned int *)buf;
    unsigned int shift = (unsigned int)(g_frame_counter * 3);
    for (int y = 0; y < g_height; y++) {
        for (int x = 0; x < g_width; x++) {
            unsigned char r = (unsigned char)((x + shift) & 0xff);
            unsigned char g = (unsigned char)((y + shift * 2) & 0xff);
            unsigned char b = (unsigned char)((x ^ y ^ shift) & 0xff);
            px[y * g_width + x] = (0xffu << 24) | ((unsigned int)r << 16) | ((unsigned int)g << 8) | (unsigned int)b;
        }
    }
    jobject directBuf = (*env)->NewDirectByteBuffer(env, buf, (jlong)bytes);
    return directBuf;
}

JNIEXPORT jint JNICALL
Java_com_pspboy_Emu_nativeAudioRead(JNIEnv *env, jclass clazz, jshortArray out, jint max) {
    (void)env;
    (void)clazz;
    (void)out;
    (void)max;
    return 0;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeSetInput(JNIEnv *env, jclass clazz, jint mask, jint lx, jint ly, jint rx, jint ry) {
    (void)env; (void)clazz; (void)mask; (void)lx; (void)ly; (void)rx; (void)ry;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeSetOption(JNIEnv *env, jclass clazz, jstring key, jstring value) {
    (void)env; (void)clazz; (void)key; (void)value;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeSetPortDevice(JNIEnv *env, jclass clazz, jint port, jint device) {
    (void)env; (void)clazz; (void)port; (void)device;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeReset(JNIEnv *env, jclass clazz) {
    (void)env; (void)clazz;
    g_frame_counter = 0;
}

JNIEXPORT jboolean JNICALL
Java_com_pspboy_Emu_nativeSaveState(JNIEnv *env, jclass clazz, jstring path) {
    (void)env; (void)clazz; (void)path;
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_pspboy_Emu_nativeLoadState(JNIEnv *env, jclass clazz, jstring path) {
    (void)env; (void)clazz; (void)path;
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_pspboy_Emu_nativeShutdownRequested(JNIEnv *env, jclass clazz) {
    (void)env; (void)clazz;
    return JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_pspboy_Emu_nativeUnload(JNIEnv *env, jclass clazz) {
    (void)env; (void)clazz;
}