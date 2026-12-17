package br.com.virtuallab.fixture;

public final class NativeSeed {
    static { System.loadLibrary("labseed"); }
    private NativeSeed() { }
    public static native int value();
}
