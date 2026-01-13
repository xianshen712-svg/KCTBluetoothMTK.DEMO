package com.kct.bluetooth_demo;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import androidx.annotation.Nullable;
import android.text.TextUtils;

public class PreferencesUtils {
    private static final String FILE_NAME = "bluetooth";
    private static final String ADDRESS = "address";
    private static final String NAME = "addressName";
    private static final String DEVICE_TYPE = "deviceType";
    private static final String shouldPairBeforeConnectGatt = "shouldPairBeforeConnectGatt";
    private static final String encryptIfSupported = "encryptIfSupported";
    private static final String boundAuthIfSupported = "boundAuthIfSupported";
    private static final String reconnect = "reconnect";
    private static final String deviceVersion = "version";
    private static final String deviceBraceletType = "braceletType";
    private static final String devicePlatformCode = "platformCode";
    private static final String DFU_ING = "DFU_ING";
    private static final String DFU_NORMAL_MODE_ADDRESS = "DFU_NORMAL_MODE_ADDRESS";
    private static final String DFU_DFU_MODE_ADDRESS = "DFU_DFU_MODE_ADDRESS";
    private static final String DFU_serverVersion = "DFU_serverVersion";
    private static final String DFU_OTA_FILE_URI = "DFU_OTA_FILE_URI";
    private static final String DFU_OTA_FILE_SHA1 = "DFU_OTA_FILE_SHA1";

    private static SharedPreferences getSharedPreferences(Context context) {
        return context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE);
    }

    public static void putAddress(Context context, String address) {
        getSharedPreferences(context)
                .edit()
                .putString(ADDRESS, address)
                .apply();
    }

    @Nullable
    public static String getAddress(Context context) {
        return getSharedPreferences(context).getString(ADDRESS, null);
    }

    @Nullable
    public static BluetoothDevice getDevice(Context context) {
        String address = getAddress(context);
        if (!TextUtils.isEmpty(address)) {
            try {
                return BluetoothAdapter.getDefaultAdapter().getRemoteDevice(address);
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static void putName(Context context, String name) {
        getSharedPreferences(context)
                .edit()
                .putString(NAME, name)
                .apply();
    }

    public static String getName(Context context) {
        return getSharedPreferences(context).getString(NAME, "");
    }

    public static void putDeviceType(Context context, int deviceType) {
        getSharedPreferences(context)
                .edit()
                .putInt(DEVICE_TYPE, deviceType)
                .apply();
    }

    public static int getDeviceType(Context context) {
        return getSharedPreferences(context).getInt(DEVICE_TYPE, 0);
    }

    public static void putShouldPairBeforeConnectGatt(Context context, boolean should) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(shouldPairBeforeConnectGatt, should)
                .apply();
    }

    public static boolean shouldPairBeforeConnectGatt(Context context) {
        return getSharedPreferences(context).getBoolean(shouldPairBeforeConnectGatt, false);
    }

    public static void putEncryptIfSupported(Context context, boolean encrypt) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(encryptIfSupported, encrypt)
                .apply();
    }

    public static boolean encryptIfSupported(Context context) {
        return getSharedPreferences(context).getBoolean(encryptIfSupported, false);
    }

    public static void putBoundAuthIfSupported(Context context, boolean boundAuth) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(boundAuthIfSupported, boundAuth)
                .apply();
    }

    public static boolean boundAuthIfSupported(Context context) {
        return getSharedPreferences(context).getBoolean(boundAuthIfSupported, false);
    }

    public static void putReconnectable(Context context, boolean reconnectable) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(reconnect, reconnectable)
                .apply();
    }

    public static boolean reconnectable(Context context) {
        return getSharedPreferences(context).getBoolean(reconnect, false);
    }

    public static void putDeviceVersion(Context context, String version) {
        getSharedPreferences(context)
                .edit()
                .putString(deviceVersion, version)
                .apply();
    }

    public static String getDeviceVersion(Context context) {
        return getSharedPreferences(context).getString(deviceVersion, "");
    }

    public static void putBraceletType(Context context, String braceletType) {
        getSharedPreferences(context)
                .edit()
                .putString(deviceBraceletType, braceletType)
                .apply();
    }

    public static String getBraceletType(Context context) {
        return getSharedPreferences(context).getString(deviceBraceletType, "");
    }

    public static int getBraceletTypeInt(Context context) {
        try {
            return Integer.parseInt(getBraceletType(context));
        } catch (Throwable ignored) {}
        return -1;
    }

    public static void putPlatformCode(Context context, String platformCode) {
        getSharedPreferences(context)
                .edit()
                .putString(devicePlatformCode, platformCode)
                .apply();
    }

    public static String getPlatformCode(Context context) {
        return getSharedPreferences(context).getString(devicePlatformCode, "");
    }

    public static int getPlatformCodeInt(Context context) {
        try {
            return Integer.parseInt(getPlatformCode(context));
        } catch (Throwable ignored) {}
        return -1;
    }

    public static void putDfuing(Context context, boolean dfuing) {
        getSharedPreferences(context)
                .edit()
                .putBoolean(DFU_ING, dfuing)
                .apply();
    }

    public static boolean isDfuing(Context context) {
        return getSharedPreferences(context).getBoolean(DFU_ING, false);
    }

    public static void putNormalModeAddress(Context context, String address) {
        getSharedPreferences(context)
                .edit()
                .putString(DFU_NORMAL_MODE_ADDRESS, address)
                .apply();
    }

    @Nullable
    public static String getNormalModeAddress(Context context) {
        return getSharedPreferences(context).getString(DFU_NORMAL_MODE_ADDRESS, null);
    }

    public static void putDfuModeAddress(Context context, String address) {
        getSharedPreferences(context)
                .edit()
                .putString(DFU_DFU_MODE_ADDRESS, address)
                .apply();
    }

    @Nullable
    public static String getDfuModeAddress(Context context) {
        return getSharedPreferences(context).getString(DFU_DFU_MODE_ADDRESS, null);
    }

    public static void putDfuVersionOnServer(Context context, String version) {
        getSharedPreferences(context)
                .edit()
                .putString(DFU_serverVersion, version)
                .apply();
    }

    @Nullable
    public static String getDfuVersionOnServer(Context context) {
        return getSharedPreferences(context).getString(DFU_serverVersion, null);
    }

    public static void putDfuOtaFileUri(Context context, Uri uri) {
        getSharedPreferences(context)
                .edit()
                .putString(DFU_OTA_FILE_URI, uri.toString())
                .apply();
    }

    @Nullable
    public static Uri getDfuOtaFileUri(Context context) {
        String uriStr = getSharedPreferences(context).getString(DFU_OTA_FILE_URI, null);
        if (TextUtils.isEmpty(uriStr)) {
            return null;
        }
        try {
            return Uri.parse(uriStr);
        } catch (Throwable ignored) {
        }
        return null;
    }

    public static void putDfuOtaFileSha1(Context context, String version) {
        getSharedPreferences(context)
                .edit()
                .putString(DFU_OTA_FILE_SHA1, version)
                .apply();
    }

    @Nullable
    public static String getDfuOtaFileSha1(Context context) {
        return getSharedPreferences(context).getString(DFU_OTA_FILE_SHA1, null);
    }

}
