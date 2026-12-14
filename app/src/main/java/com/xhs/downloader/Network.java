package com.xhs.downloader;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;

/** 轻量网络状态判断，用于在发起请求前给出明确提示。 */
final class Network {

    private Network() {
    }

    static boolean isOnline(Context context) {
        ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
        if (manager == null) {
            return true;
        }
        NetworkCapabilities capabilities =
                manager.getNetworkCapabilities(manager.getActiveNetwork());
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }
}
