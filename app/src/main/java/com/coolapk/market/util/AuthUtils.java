package com.coolapk.market.util;

import android.support.annotation.Keep;

@Keep
public class AuthUtils {
    @Keep
    public static native String getAS(String str);

    public static final boolean AVAILABLE = loadLibrary();

    private static boolean loadLibrary() {
        try {
            System.loadLibrary("a");
            return true;
        } catch (UnsatisfiedLinkError unavailable) {
            // The original APK only shipped an armeabi build.
            return false;
        }
    }
}
