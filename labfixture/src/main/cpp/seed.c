#include <jni.h>
JNIEXPORT jint JNICALL Java_br_com_virtuallab_fixture_NativeSeed_value(JNIEnv *env, jclass type) {
    (void)env; (void)type;
    return 42;
}
