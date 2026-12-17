package br.com.virtuallab;

final class NativeProbe {
    static { System.loadLibrary("vlprobe"); }
    private NativeProbe() { }
    static native long prepare(long value);
    static native int dumpable();
    static native int setDumpable(int mode);
    static native long pageSize();
    static native long[] readFixture(int pid, long address, int method);
}
