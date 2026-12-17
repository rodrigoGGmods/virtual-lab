#define _GNU_SOURCE
#include <jni.h>
#include <stdint.h>
#include <unistd.h>
#include <sys/prctl.h>
#include <sys/uio.h>
#include <fcntl.h>
#include <errno.h>
#include <stdio.h>

/* Test fixture owned by this app. No scanning, writes or arbitrary target selection. */
static volatile uint64_t fixture_value;

JNIEXPORT jlong JNICALL Java_br_com_virtuallab_NativeProbe_prepare(JNIEnv *env, jclass cls, jlong value) {
    (void)env; (void)cls;
    fixture_value = (uint64_t)value;
    return (jlong)(uintptr_t)&fixture_value;
}
JNIEXPORT jint JNICALL Java_br_com_virtuallab_NativeProbe_dumpable(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    return prctl(PR_GET_DUMPABLE, 0, 0, 0, 0);
}
JNIEXPORT jint JNICALL Java_br_com_virtuallab_NativeProbe_setDumpable(JNIEnv *env, jclass cls, jint mode) {
    (void)env; (void)cls;
    if (mode != 0 && mode != 1) return EINVAL;
    return prctl(PR_SET_DUMPABLE, (unsigned long)mode, 0, 0, 0) == 0 ? 0 : errno;
}
JNIEXPORT jlong JNICALL Java_br_com_virtuallab_NativeProbe_pageSize(JNIEnv *env, jclass cls) {
    (void)env; (void)cls;
    return sysconf(_SC_PAGESIZE);
}
JNIEXPORT jlongArray JNICALL Java_br_com_virtuallab_NativeProbe_readFixture(JNIEnv *env, jclass cls,
        jint target_pid, jlong address, jint method) {
    (void)cls;
    uint64_t value = 0;
    ssize_t bytes = -1;
    int error = 0;
    if (target_pid <= 0 || address == 0 || (method != 0 && method != 1)) {
        error = EINVAL;
    } else if (method == 0) {
        char path[64];
        snprintf(path, sizeof(path), "/proc/%d/mem", target_pid);
        int fd = open(path, O_RDONLY | O_CLOEXEC);
        if (fd == -1) error = errno;
        else {
            bytes = pread64(fd, &value, sizeof(value), (off64_t)address);
            if (bytes == -1) error = errno;
            close(fd);
        }
    } else {
        struct iovec local = { .iov_base = &value, .iov_len = sizeof(value) };
        struct iovec remote = { .iov_base = (void *)(uintptr_t)address, .iov_len = sizeof(value) };
        bytes = process_vm_readv(target_pid, &local, 1, &remote, 1, 0);
        if (bytes == -1) error = errno;
    }
    jlong result[] = { (jlong)bytes, (jlong)error, (jlong)value, (jlong)geteuid(), (jlong)getpid() };
    jlongArray array = (*env)->NewLongArray(env, 5);
    if (array != NULL) (*env)->SetLongArrayRegion(env, array, 0, 5, result);
    return array;
}
