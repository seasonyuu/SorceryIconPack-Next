package com.sorcererxw.sorcery.icons.packtools;

public final class Config {
    private Config() {}

    public static final String PROJECT_MAIN_PATH = System.getenv("SORCERY_MAIN_PATH");
    public static final String ICON_SOURCE_PATH = System.getenv("SORCERY_ICON_SOURCE");
    public static final String LEANCLOUD_ID = System.getenv("LEANCLOUD_ID");
    public static final String LEANCLOUD_KEY = System.getenv("LEANCLOUD_KEY");
}
