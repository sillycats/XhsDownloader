package com.xhs.downloader;

import android.app.Application;

/** 应用启动时恢复保存的主题模式。 */
public class XhsApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ThemeManager.applySaved(this);
    }
}
