#define _GNU_SOURCE
#include <jni.h>
#include <sched.h>
#include <stdint.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include "tinyasr.h"

static double monotonic_seconds(void) {
    struct timespec ts;
    if (clock_gettime(CLOCK_MONOTONIC, &ts) != 0) {
        return 0.0;
    }
    return (double)ts.tv_sec + (double)ts.tv_nsec * 1e-9;
}

static void throw_illegal_state(JNIEnv *env, const char *msg) {
    jclass cls = (*env)->FindClass(env, "java/lang/IllegalStateException");
    if (cls != NULL) {
        (*env)->ThrowNew(env, cls, (msg != NULL && msg[0] != '\0') ? msg : "tinyasr native error");
    }
}

static jbyteArray to_utf8_bytes(JNIEnv *env, const char *s) {
    const char *src = (s != NULL) ? s : "[]";
    jsize len = (jsize)strlen(src);
    jbyteArray arr = (*env)->NewByteArray(env, len);
    if (arr != NULL && len > 0) {
        (*env)->SetByteArrayRegion(env, arr, 0, len, (const jbyte *)src);
    }
    return arr;
}

JNIEXPORT jint JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativePinToBigCores(JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    int cap[CPU_SETSIZE];
    int n = 0;
    int max_cap = 0;
    int big = 0;
    for (; n < CPU_SETSIZE; n++) {
        char path[64];
        snprintf(path, sizeof(path), "/sys/devices/system/cpu/cpu%d/cpu_capacity", n);
        FILE *f = fopen(path, "r");
        if (f == NULL) {
            break;
        }
        if (fscanf(f, "%d", &cap[n]) != 1) {
            cap[n] = 0;
        }
        fclose(f);
        if (cap[n] > max_cap) {
            max_cap = cap[n];
        }
    }
    cpu_set_t set;
    CPU_ZERO(&set);
    for (int i = 0; i < n; i++) {
        if (max_cap > 0 && cap[i] * 10 >= max_cap * 9) {
            CPU_SET(i, &set);
            big++;
        }
    }
    if (big > 0) {
        sched_setaffinity(0, sizeof(set), &set);
    }
    return (jint)big;
}

JNIEXPORT jint JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeVersion(JNIEnv *env, jclass cls) {
    (void)env;
    (void)cls;
    return (jint)tinyasr_version();
}

JNIEXPORT jlong JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeLoadModels(
    JNIEnv *env,
    jclass cls,
    jstring asrPath,
    jstring vadPath,
    jint threads
) {
    (void)cls;
    if (asrPath == NULL || vadPath == NULL) {
        throw_illegal_state(env, "Model path is null");
        return 0;
    }
    const char *asr = (*env)->GetStringUTFChars(env, asrPath, NULL);
    const char *vad = (*env)->GetStringUTFChars(env, vadPath, NULL);
    if (asr == NULL || vad == NULL) {
        if (asr != NULL) (*env)->ReleaseStringUTFChars(env, asrPath, asr);
        if (vad != NULL) (*env)->ReleaseStringUTFChars(env, vadPath, vad);
        throw_illegal_state(env, "Failed to read model paths");
        return 0;
    }

    char err[512];
    err[0] = '\0';
    tinyasr_models *models = tinyasr_load_file(asr, vad, err, sizeof(err));

    (*env)->ReleaseStringUTFChars(env, asrPath, asr);
    (*env)->ReleaseStringUTFChars(env, vadPath, vad);

    if (models == NULL) {
        throw_illegal_state(env, err[0] != '\0' ? err : "Failed to load tinyasr models");
        return 0;
    }
    if (threads > 0) {
        tinyasr_set_threads(models, (uint32_t)threads);
    }
    return (jlong)(intptr_t)models;
}

JNIEXPORT void JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeFreeModels(JNIEnv *env, jclass cls, jlong modelsPtr) {
    (void)env;
    (void)cls;
    if (modelsPtr != 0) {
        tinyasr_free((tinyasr_models *)(intptr_t)modelsPtr);
    }
}

JNIEXPORT jlong JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeSessionNew(
    JNIEnv *env,
    jclass cls,
    jlong modelsPtr,
    jstring lang,
    jint beam,
    jboolean lowCpu
) {
    (void)cls;
    if (modelsPtr == 0 || lang == NULL) {
        throw_illegal_state(env, "Models not loaded or language missing");
        return 0;
    }
    const char *langStr = (*env)->GetStringUTFChars(env, lang, NULL);
    if (langStr == NULL) {
        throw_illegal_state(env, "Failed to read language code");
        return 0;
    }

    char err[512];
    err[0] = '\0';
    tinyasr_models *models = (tinyasr_models *)(intptr_t)modelsPtr;
    uint32_t beamWidth = (beam >= 0) ? (uint32_t)beam : 0u;
    tinyasr_session *session = tinyasr_session_new(
        models,
        langStr,
        monotonic_seconds,
        beamWidth,
        lowCpu == JNI_TRUE ? 1 : 0,
        err,
        sizeof(err)
    );
    (*env)->ReleaseStringUTFChars(env, lang, langStr);

    if (session == NULL) {
        throw_illegal_state(env, err[0] != '\0' ? err : "Failed to create tinyasr session");
        return 0;
    }
    return (jlong)(intptr_t)session;
}

JNIEXPORT jbyteArray JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeSessionPush(
    JNIEnv *env,
    jclass cls,
    jlong sessionPtr,
    jfloatArray pcm,
    jint count
) {
    (void)cls;
    if (sessionPtr == 0 || pcm == NULL || count <= 0) {
        return to_utf8_bytes(env, "[]");
    }
    jsize arrLen = (*env)->GetArrayLength(env, pcm);
    jsize n = (count < arrLen) ? count : arrLen;
    if (n <= 0) {
        return to_utf8_bytes(env, "[]");
    }
    float *buf = (float *)malloc((size_t)n * sizeof(float));
    if (buf == NULL) {
        throw_illegal_state(env, "Out of memory copying PCM samples");
        return NULL;
    }
    (*env)->GetFloatArrayRegion(env, pcm, 0, n, buf);
    tinyasr_session *session = (tinyasr_session *)(intptr_t)sessionPtr;
    const char *json = tinyasr_session_push(session, buf, (size_t)n);
    free(buf);
    return to_utf8_bytes(env, json);
}

JNIEXPORT jbyteArray JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeSessionFinish(
    JNIEnv *env,
    jclass cls,
    jlong sessionPtr
) {
    (void)cls;
    if (sessionPtr == 0) {
        return to_utf8_bytes(env, "[]");
    }
    tinyasr_session *session = (tinyasr_session *)(intptr_t)sessionPtr;
    const char *json = tinyasr_session_finish(session);
    return to_utf8_bytes(env, json);
}

JNIEXPORT void JNICALL
Java_cz_kuclab_hertzchat_asr_TinyAsrNative_nativeSessionFree(
    JNIEnv *env,
    jclass cls,
    jlong sessionPtr
) {
    (void)env;
    (void)cls;
    if (sessionPtr != 0) {
        tinyasr_session_free((tinyasr_session *)(intptr_t)sessionPtr);
    }
}
