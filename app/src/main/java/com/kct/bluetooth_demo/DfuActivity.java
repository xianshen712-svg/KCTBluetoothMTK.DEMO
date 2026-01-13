package com.kct.bluetooth_demo;

import android.bluetooth.BluetoothDevice;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.collection.SparseArrayCompat;

import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import com.cqkct.fundo.dfu.DfuController;
import com.cqkct.fundo.dfu.DfuProgressListenerAdapter;
import com.cqkct.fundo.dfu.DfuServiceInitiator;
import com.cqkct.fundo.dfu.DfuServiceListenerHelper;
import com.cqkct.jl.WatchManager;
import com.jieli.jl_rcsp.interfaces.watch.OnWatchOpCallback;
import com.jieli.jl_rcsp.model.base.BaseError;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.bluetooth.bean.BluetoothLeDevice;
import com.kct.bluetooth.bean.FirmwareVersion;
import com.kct.command.BLEBluetoothManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.File;
import java.util.List;
import java.util.Locale;

public class DfuActivity extends AppCompatActivity {
    private static final String TAG = "DfuActivity";

    private static final SparseArrayCompat<String> platDfuModeBtNameMap = new SparseArrayCompat<>();
    static {
        platDfuModeBtNameMap.put(0, "DfuTarg");
        platDfuModeBtNameMap.put(7, "Huntersun-BLE");
        platDfuModeBtNameMap.put(8, "Goodix_DFU");
    }

    public static final String ACTIVITY_PARAM_KEY_continueDfu = "continueDfu";

    public static final int ACTIVITY_REQ_CODE_selectDfuFile = 1;

    private Toast mToast;

    private TextView currentVersionView, serverVersionView, statusMessageView, percentView;
    private Button upgradeButton, selectFileToUpgradeButton;
    private ProgressBar progressbar;

    private String currentVersion, serverVersion;
    private FirmwareVersion firmwareVersion;
    private int braceletType, platformCode;


    private BluetoothDevice mDevice;
    private String mDeviceName;
    private DfuController mDfuController;
    private String dfuModeAddress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dfu);

        currentVersionView = findViewById(R.id.device_current_version);
        serverVersionView = findViewById(R.id.server_version);
        statusMessageView = findViewById(R.id.status_message);
        upgradeButton = findViewById(R.id.upgrade);
        selectFileToUpgradeButton = findViewById(R.id.select_file_to_upgrade);
        percentView = findViewById(R.id.percent);
        progressbar = findViewById(R.id.firmware_progressbar);

        Intent intent = getIntent();
        boolean continueDfu = intent.getBooleanExtra(ACTIVITY_PARAM_KEY_continueDfu, false);

        EventBus.getDefault().register(this);
        DfuServiceListenerHelper.registerProgressListener(this, mDfuProgressListener);

        if (continueDfu) {
            // continue DFU
            mDevice = PreferencesUtils.getDevice(getApplicationContext());
            mDeviceName = PreferencesUtils.getName(getApplicationContext());
            currentVersion = PreferencesUtils.getDeviceVersion(getApplicationContext());
            currentVersionView.setText(currentVersion);
            serverVersion = PreferencesUtils.getDfuVersionOnServer(getApplicationContext());
            serverVersionView.setText(serverVersion);
            braceletType = PreferencesUtils.getBraceletTypeInt(getApplicationContext());
            platformCode = PreferencesUtils.getPlatformCodeInt(getApplicationContext());
            dfuModeAddress = PreferencesUtils.getDfuModeAddress(getApplicationContext());

            Uri otaFileUri = PreferencesUtils.getDfuOtaFileUri(getApplicationContext());
            String otaFileSha1 = PreferencesUtils.getDfuOtaFileSha1(getApplicationContext());
            if (otaFileUri != null && otaFileSha1 != null && otaFileSha1.equals(Utils.calcSha1(this, otaFileUri))) { // FIXME: calcSha1 should put in background
                upgradeButton.setVisibility(View.GONE);
                selectFileToUpgradeButton.setVisibility(View.GONE);
                percentView.setVisibility(View.VISIBLE);
                progressbar.setVisibility(View.VISIBLE);
                doUpgrade(otaFileUri);
            } else {
                // should download/choose ota file.
                showMessage(R.string.query_newer_version_from_server);
                // getNewestFirmwareVersion should access network, so put it to Thread
                EventBus.getDefault().post(new CheckDFUUpgradeEvent(new MessageEvent.FirmwareInfo(currentVersion, braceletType, platformCode)));

                upgradeButton.setVisibility(View.VISIBLE);
                upgradeButton.setEnabled(false);
                selectFileToUpgradeButton.setVisibility(View.VISIBLE);
                percentView.setVisibility(View.GONE);
                progressbar.setVisibility(View.GONE);
            }
        } else {
            upgradeButton.setVisibility(View.VISIBLE);
            selectFileToUpgradeButton.setVisibility(View.VISIBLE);
            percentView.setVisibility(View.GONE);
            progressbar.setVisibility(View.GONE);
            upgradeButton.setEnabled(false);

            // refresh DFU
            if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
                showMessage(R.string.device_not_connect);
                return;
            }
            BluetoothLeDevice leDevice = KCTBluetoothManager.getInstance().getConnectLeDevice();
            mDevice = leDevice.getDevice();
            mDeviceName = leDevice.getName();

            showMessage(R.string.reading_current_version_from_device);
            if (leDevice.getDeviceType() == BluetoothLeDevice.DEVICE_TYPE_JL) {
                WatchManager.getInstance().getSeriesNumber(new OnWatchOpCallback<Integer>() {
                    @Override
                    public void onSuccess(Integer seriesNumber) {
                        WatchManager.getInstance().getVersion(new OnWatchOpCallback<String>() {
                            @Override
                            public void onSuccess(String version) {
                                MessageEvent.FirmwareInfo firmwareInfo = new MessageEvent.FirmwareInfo(version, 11, seriesNumber);
                                EventBus.getDefault().post(firmwareInfo);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                    }

                    @Override
                    public void onFailed(BaseError baseError) {

                    }
                });
            } else {
                // get device current version:
                // send BLE_COMMAND_a2d_getFirmwareData_pack, then wait MessageEvent.FirmwareInfo Event.
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_getFirmwareData_pack());
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case ACTIVITY_REQ_CODE_selectDfuFile:
                if (resultCode == RESULT_OK) {
                    Uri selectedFileUri = data.getData();
                    if (selectedFileUri != null) {
                        startDfu(selectedFileUri);
                    } else {
                        toast("no file select");
                    }
                }
                break;
        }
    }

    @Override
    protected void onDestroy() {
//        if (mDfuController != null) {
//            mDfuController.abort();
//        }
        EventBus.getDefault().unregister(this);
        DfuServiceListenerHelper.unregisterProgressListener(this, mDfuProgressListener);
        super.onDestroy();
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.upgrade:
                startDfu(null);
                break;
            case R.id.select_file_to_upgrade:
                selectDfuFile();
                break;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMessageEventFirmwareData(MessageEvent.FirmwareInfo firmwareInfo) {
        currentVersion = firmwareInfo.version;
        braceletType = firmwareInfo.braceletType;
        platformCode = firmwareInfo.platformCode;
        currentVersionView.setText(currentVersion);
        showMessage(R.string.query_newer_version_from_server);
        // getNewestFirmwareVersion should access network, so put it to Thread
        EventBus.getDefault().post(new CheckDFUUpgradeEvent(firmwareInfo));
    }

    public static class CheckDFUUpgradeEvent {
        public final MessageEvent.FirmwareInfo firmwareInfo;
        public CheckDFUUpgradeEvent(MessageEvent.FirmwareInfo firmwareInfo) {
            this.firmwareInfo = firmwareInfo;
        }
    }
    public static class CheckDFUUpgradeDoneEvent {
        public final FirmwareVersion firmwareVersion;
        CheckDFUUpgradeDoneEvent(FirmwareVersion firmwareVersion) {
            this.firmwareVersion = firmwareVersion;
        }
    }
    public static class DownloadFirmwareFileEvent {
        public final FirmwareVersion firmwareVersion;
        public DownloadFirmwareFileEvent(FirmwareVersion firmwareVersion) {
            this.firmwareVersion = firmwareVersion;
        }
    }
    public static class DownloadFirmwareFileDoneEvent {
        public final File file;
        DownloadFirmwareFileDoneEvent(File file) {
            this.file = file;
        }
    }

    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    public void onCheckDFUUpgradeEvent(CheckDFUUpgradeEvent ev) {
        try {
            FirmwareVersion firmwareVersion = KCTBluetoothManager.getInstance().getNewestFirmwareVersion(ev.firmwareInfo.platformCode, ev.firmwareInfo.version);
            Log.i(TAG, "getNewestFirmwareVersion: " + firmwareVersion);
            // this in background, should to Main thread
            EventBus.getDefault().post(new CheckDFUUpgradeDoneEvent(firmwareVersion));
        } catch (Exception e) {
            Log.e(TAG, "getNewestFirmwareVersion: " + e, e);
            showMessage("getNewestFirmwareVersion Exception: " + e.getMessage());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onCheckDFUUpgradeDoneEvent(CheckDFUUpgradeDoneEvent ev) {
        this.firmwareVersion = ev.firmwareVersion;
        if (TextUtils.isEmpty(ev.firmwareVersion.newestVersion)) {
            showMessage("is up to date. (or no firmware file on server?)");
            return;
        }

        serverVersion = ev.firmwareVersion.newestVersion;
        serverVersionView.setText(serverVersion);

        // compare currentVersion and serverVersion
        if (true || Utils.versionCompare(currentVersion, serverVersion)) {
            // should upgrade
            showMessage("can upgrade");
            upgradeButton.setEnabled(true);
        } else {
            // no need to upgrade
            showMessage("It is up to date");
        }
    }

    @Subscribe(threadMode = ThreadMode.BACKGROUND)
    public void onDownloadFirmwareFileEvent(DownloadFirmwareFileEvent ev) {
        try {
            File file = KCTBluetoothManager.getInstance().downloadFirmware(ev.firmwareVersion);
            Log.i(TAG, "downloadFirmware: " + file);
            // this in background, should to Main thread
            EventBus.getDefault().post(new DownloadFirmwareFileDoneEvent(file));
        } catch (Exception e) {
            Log.e(TAG, "downloadFirmware: " + e, new Exception(e));
            showMessage("downloadFirmware Exception: " + e.getMessage());
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onDownloadFirmwareFileDoneEvent(DownloadFirmwareFileDoneEvent ev) {
        doUpgrade(Uri.fromFile(ev.file));
    }

    private void selectDfuFile() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        PackageManager packageManager = getPackageManager();
        List<ResolveInfo> activities = packageManager.queryIntentActivities(intent, 0);
        boolean isIntentSafe = activities.size() > 0;
        if(isIntentSafe) {
            startActivityForResult(intent, ACTIVITY_REQ_CODE_selectDfuFile);
        } else {
            toast("install a file manager app first");
        }
    }

    private void startDfu(Uri fwFileUri) {
        if (fwFileUri == null) {
            // post this event to background to download.
            EventBus.getDefault().post(new DownloadFirmwareFileEvent(firmwareVersion));
        } else {
            doUpgrade(fwFileUri);
        }
    }

    private void doUpgrade(Uri fwFileUri) {
        String toDfuAddress = dfuModeAddress != null ? dfuModeAddress : mDevice.getAddress();
        String otaFileSha1 = Utils.calcSha1(this, fwFileUri);
        PreferencesUtils.putNormalModeAddress(this, mDevice.getAddress());
        PreferencesUtils.putDfuModeAddress(this, toDfuAddress);
        PreferencesUtils.putDfuVersionOnServer(this, serverVersion);
        PreferencesUtils.putDfuOtaFileUri(this, fwFileUri);
        PreferencesUtils.putDfuOtaFileSha1(this, otaFileSha1);
        PreferencesUtils.putDfuing(this, true);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            DfuServiceInitiator.createDfuNotificationChannel(this);
        }

        Log.i(TAG, "doUpgrade for " + toDfuAddress + " with " + fwFileUri);
        mDfuController = new DfuServiceInitiator(toDfuAddress)
                .setDeviceName(mDeviceName)
                .execKctDfuCmd(toDfuAddress.equals(mDevice.getAddress()))
                .setForeground(true)
                .setZip(fwFileUri)
                .start(this, DfuService.class);

        EventBus.getDefault().postSticky(new MessageEvent.InDFUProgress());

        upgradeButton.setVisibility(View.GONE);
        selectFileToUpgradeButton.setVisibility(View.GONE);
        progressbar.setVisibility(View.VISIBLE);
        percentView.setVisibility(View.VISIBLE);
    }

    private void onUpgradeCompleted() {
        PreferencesUtils.putDfuing(getApplicationContext(), false);
        EventBus.getDefault().removeStickyEvent(MessageEvent.InDFUProgress.class);
        EventBus.getDefault().post(new MessageEvent.AutoReconnect(true));
    }

    private void onUpgradeAborted() {
        EventBus.getDefault().removeStickyEvent(MessageEvent.InDFUProgress.class);
        EventBus.getDefault().post(new MessageEvent.AutoReconnect(true));
    }

    private void onUpgradeError(boolean retryable) {
        // TODO: retry
//        if (retryable && ++retry < RETRY_MAX && BluetoothAdapter.isEnabled()) {
//            // TODO: do retry
//            return;
//        }

        // TODO: pop failure dialog

        EventBus.getDefault().removeStickyEvent(MessageEvent.InDFUProgress.class);
        EventBus.getDefault().post(new MessageEvent.AutoReconnect(true));
    }


    private final DfuProgressListenerAdapter mDfuProgressListener = new DfuProgressListenerAdapter() {
        @Override
        public void onDeviceConnecting(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDeviceConnecting");
            showMessage(deviceAddress + ": connecting");
        }

        @Override
        public void onDeviceConnected(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDeviceConnected");
            showMessage(deviceAddress + ": connected");
        }

        @Override
        public void onDfuProcessStarting(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDfuProcessStarting");
            showMessage(deviceAddress + ": DFU process starting");
        }

        @Override
        public void onDfuProcessStarted(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDfuProcessStarted");
            showMessage(deviceAddress + ": DFU process started");
        }

        @Override
        public void onDfuModeAddress(@NonNull String deviceAddress, @NonNull String dfuModeAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDfuModeAddress: " + dfuModeAddress);
            DfuActivity.this.dfuModeAddress = dfuModeAddress;
            PreferencesUtils.putDfuModeAddress(getApplicationContext(), dfuModeAddress);
            showMessage(deviceAddress + ": onDfuModeAddress: " + deviceAddress + " -> " + dfuModeAddress);
        }

        @Override
        public void onEnablingDfuMode(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onEnablingDfuMode");
            showMessage(deviceAddress + ": enabling DFU mode");
        }

        @Override
        public void onProgressChanged(@NonNull String deviceAddress, int percent, float percentFloat, float speed, float avgSpeed, int currentPart, int partsTotal) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onProgressChanged percent=" + percent + " percentFloat=" + percentFloat + " speed=" + speed + " avgSpeed=" + avgSpeed + " currentPart=" + currentPart + " partsTotal=" + partsTotal);
            String msg = String.format(Locale.getDefault(), "%s: on progress: %d%%(%.2f%%), speed: %.2f, avgSpeed: %.2f, currentPart: %d, partsTotal: %d", deviceAddress, percent, percentFloat, speed, avgSpeed, currentPart, partsTotal);
            showMessage(msg);
            if (currentPart < partsTotal) {
                progressbar.setSecondaryProgress(currentPart * 100 / partsTotal);
            } else {
                progressbar.setSecondaryProgress((currentPart - 1) * 100 / partsTotal);
            }
            int progress = ((currentPart - 1) * 100 + percent) / partsTotal;
            progressbar.setProgress(progress);
            percentView.setText(String.format(Locale.getDefault(), "%d%%", progress));
        }

        @Override
        public void onFirmwareValidating(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onFirmwareValidating");
            showMessage(deviceAddress + ": firmware validating");
        }

        @Override
        public void onDeviceDisconnecting(String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDeviceDisconnecting");
            showMessage(deviceAddress + ": disconnecting");
        }

        @Override
        public void onDeviceDisconnected(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDeviceDisconnected");
            showMessage(deviceAddress + ": disconnected");
        }

        @Override
        public void onDfuCompleted(@NonNull String deviceAddress) {
            Log.i(TAG, deviceAddress + " DfuProgressListener: onDfuCompleted");
            mDfuController = null;
            showMessage("DFU completed");
            onUpgradeCompleted();
        }

        @Override
        public void onDfuAborted(@NonNull String deviceAddress) {
            Log.w(TAG, deviceAddress + " DfuProgressListener: onDfuAborted");
            mDfuController = null;
            showMessage("DFU aborted");
            onUpgradeAborted();
        }

        @Override
        public void onError(@NonNull String deviceAddress, int error, int errorType, String message) {
            Log.w(TAG, deviceAddress + " DfuProgressListener: onError error=" + error + " errorType=" + errorType + " message=" + message);
            mDfuController = null;
            showMessage(deviceAddress + ": DFU error: error=" + error + ", errorType=" + error + ", message=" + message);
            boolean retryable = true;
            if (error == DfuService.ERROR_FILE_NOT_FOUND || error == DfuService.ERROR_FILE_ERROR || error == DfuService.ERROR_FILE_INVALID) {
                retryable = false;
                // TODO: delete invalid firmware file
            } else if (error == DfuService.ERROR_ENABLE_DFU_MODE
                    || (error == 133 && errorType == DfuService.ERROR_TYPE_COMMUNICATION_STATE)) {
                // 连接错误，不用再重试（升级库已经尝试了3次了）
                retryable = false;
                if (error == DfuService.ERROR_ENABLE_DFU_MODE) {
                    // 如果设备的升级模式和正常模式蓝牙地址一样，
                    // app连接了设备，而且是上一次升级失败（即从恢复固件升级的路径进来），
                    // 这次又失败了，而且失败原因是无法进入升级模式，
                    // 那么app还保持着这次连接，而且认为还是处于DFU模式，
                    // 需要断开让app重连。
                    KCTBluetoothManager.getInstance().disConnect_a2d();
                }
            }
            onUpgradeError(retryable);
        }
    };

    private void toast(CharSequence text) {
        if (mToast == null) {
            mToast = Toast.makeText(this, text, Toast.LENGTH_SHORT);
        } else {
            mToast.setText(text);
        }
        mToast.show();
    }

    private void showMessage(final CharSequence text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusMessageView.setText(text);
            }
        });
    }

    private void showMessage(@StringRes final int strResId) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                statusMessageView.setText(strResId);
            }
        });
    }
}
