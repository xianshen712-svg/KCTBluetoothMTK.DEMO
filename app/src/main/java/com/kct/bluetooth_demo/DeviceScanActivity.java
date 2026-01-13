package com.kct.bluetooth_demo;

import android.Manifest;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothClass;
import android.bluetooth.BluetoothDevice;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;

import com.cqkct.fundo.FunDo;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.bluetooth.bean.BluetoothLeDevice;
import com.kct.bluetooth.callback.IConnectListener;
import com.kct.bluetooth.callback.ScanCallback;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class DeviceScanActivity extends AppCompatActivity implements View.OnClickListener{

    private static final boolean encryptIfSupported = false;
    private static final boolean boundAuthIfSupported = false;

    private static final int ACTIVITY_REQUEST_ENABLE_LOCATION_SERVICE = 1;

    private static final int PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION_FOR_scan = 1;
    private static final int PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_scan = 2;
    private static final int PERMISSIONS_REQUEST_BLUETOOTH_CONNECT_FOR_connect = 3;
    private static final int PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_discovery = 4;

    private ListView deviceLv;
    private BluetoothAdapter bluetoothAdapter;

    private Button scanLeButton;
    private Button scanClassicButton;
    private Button stopScanButton;

    private final Handler handler = new Handler();

    private final List<BluetoothLeDevice> bluetoothLeDeviceList = new ArrayList<>();
    private DeviceAdapter adapter;

    private BluetoothLeDevice mClickLeDevice;

    private final IConnectListener iConnectListener = new IConnectListener() {
        private int mState;
        @Override
        public void onConnectState(int status, int newState) {
            if (mClickLeDevice == null) {
                return;
            }
            mState = newState;
            Log.e("[DeviceScanActivity]","state = " + newState);
            switch (newState) {
                case KCTBluetoothManager.STATE_CONNECTING:
                    break;
                case KCTBluetoothManager.STATE_PAIRING:
                    showProgressDialog("paring...");
                    break;
                case KCTBluetoothManager.STATE_PAIRING_REQUEST:
                    showProgressDialog("paring...");
                    deviceLv.postDelayed(() -> {
                        if (mState == KCTBluetoothManager.STATE_PAIRING_REQUEST
                                && getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.RESUMED)) {
                            Toast.makeText(DeviceScanActivity.this, "Please open the Bluetooth pairing request in the notification", Toast.LENGTH_SHORT).show();
                        }
                    }, 1000);
                    break;
                case KCTBluetoothManager.STATE_PAIR_SUCCESS:
                    showProgressDialog("connecting...");
                    break;
                case KCTBluetoothManager.STATE_PAIR_FAIL:
                    Toast.makeText(DeviceScanActivity.this, "pair failure", Toast.LENGTH_SHORT).show();
                    break;
                case KCTBluetoothManager.STATE_CONNECTED:
                    PreferencesUtils.putAddress(getApplicationContext(), mClickLeDevice.getAddress());
                    PreferencesUtils.putName(getApplicationContext(), mClickLeDevice.getName());
                    PreferencesUtils.putDeviceType(getApplicationContext(), mClickLeDevice.getDeviceType());
                    PreferencesUtils.putShouldPairBeforeConnectGatt(getApplicationContext(), mClickLeDevice.shouldPairBeforeConnectGatt());
                    PreferencesUtils.putEncryptIfSupported(getApplicationContext(), encryptIfSupported);
                    PreferencesUtils.putBoundAuthIfSupported(getApplicationContext(), boundAuthIfSupported);
                    PreferencesUtils.putReconnectable(getApplicationContext(), true);
                    dismissProgressDialog();
                    Intent intent = new Intent();
                    intent.putExtra("leDevice", mClickLeDevice);
                    setResult(RESULT_OK, intent);
                    finish();
                    break;
                case KCTBluetoothManager.STATE_BOND_AUTH_IN_PROGRESS:
                    showProgressDialog("waiting device accept...");
                    break;
                case KCTBluetoothManager.STATE_BOND_AUTH_REJECTED:
                    dismissProgressDialog();
                    Toast.makeText(DeviceScanActivity.this, "device rejected", Toast.LENGTH_SHORT).show();
                    break;
                case KCTBluetoothManager.STATE_CONNECT_FAIL:
                    dismissProgressDialog();
                    Toast.makeText(DeviceScanActivity.this, "connect failure", Toast.LENGTH_SHORT).show();
                    break;
            }
        }

        @Override
        public void onConnectDevice(BluetoothDevice device) {
        }

        @Override
        public void onScanDevice(final BluetoothLeDevice device) {
            final BluetoothDevice bluetoothDevice = device.getDevice();
            if(null != bluetoothDevice.getName()) {
                runOnUiThread(() -> {
                    if (notFondAnyDeviceTimer != null) {
                        handler.removeCallbacks(notFondAnyDeviceTimer);
                        notFondAnyDeviceTimer = null;
                    }
                    if (locationServiceTipDialog != null) {
                        locationServiceTipDialog.dismiss();
                        locationServiceTipDialog = null;
                    }

                    if (!bluetoothLeDeviceList.contains(device)) {
                        bluetoothLeDeviceList.add(device);
                        adapter.setDeviceList(bluetoothLeDeviceList);
                    }
                });
            }
        }

        @Override
        public void onCommand_d2a(byte[] bytes) {

        }
    };


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_device_scan);
        init();

        KCTBluetoothManager.getInstance().registerListener(iConnectListener);
    }

    private void init() {
        deviceLv = findViewById(android.R.id.list);

        scanLeButton = findViewById(R.id.scan_le_btn);
        scanClassicButton = findViewById(R.id.scan_classic_btn);
        stopScanButton = findViewById(R.id.stop_scan_btn);

        stopScanButton.setOnClickListener(this);
        scanClassicButton.setOnClickListener(this);
        scanLeButton.setOnClickListener(this);

        adapter = new DeviceAdapter(this);
        deviceLv.setAdapter(adapter);

        if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_BLUETOOTH_LE)) {
            Toast.makeText(this, R.string.ble_not_supported, Toast.LENGTH_SHORT).show();
            finish();
        }

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();

        // Checks if Bluetooth is supported on the device.
        if (bluetoothAdapter == null) {
            Toast.makeText(this, R.string.error_bluetooth_not_supported, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (!bluetoothAdapter.isEnabled()) {
            Toast.makeText(this, R.string.pls_switch_bt_on, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        deviceLv.setOnItemClickListener((adapterView, view, position, l) -> {
            BluetoothLeDevice device = (BluetoothLeDevice) adapter.getItem(position);
            if (device == null)
                return;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED) {
                    if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.BLUETOOTH_CONNECT)) {
                        // TODO: show rationale for BLUETOOTH_CONNECT
                    }
                    ActivityCompat.requestPermissions(this, new String[] {Manifest.permission.BLUETOOTH_CONNECT}, PERMISSIONS_REQUEST_BLUETOOTH_CONNECT_FOR_connect);
                    return;
                }
            }
            stopScan();
            mClickLeDevice = device;
            showProgressDialog("connecting...");
            KCTBluetoothManager.getInstance().connect(device.getDevice(), device.getDeviceType(), device.shouldPairBeforeConnectGatt(),
                    encryptIfSupported, boundAuthIfSupported);
        });

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION_FOR_scan:
                if (grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "No permissions!", Toast.LENGTH_SHORT).show();
                }
                // TODO: start scan device
                break;
            case PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_scan:
                if (grantResults[1] == PackageManager.PERMISSION_GRANTED) {
                    KCTBluetoothManager.getInstance().init(this);
                }
                if (grantResults[0] != PackageManager.PERMISSION_GRANTED || grantResults[2] != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "No permissions!", Toast.LENGTH_SHORT).show();
                }
                // TODO: start scan device
                break;
            case PERMISSIONS_REQUEST_BLUETOOTH_CONNECT_FOR_connect:
                if (grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    KCTBluetoothManager.getInstance().init(this);
                    // TODO: connect device
                } else {
                    Toast.makeText(this, "No permissions!", Toast.LENGTH_SHORT).show();
                }
                break;
            case PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_discovery:
                if (grantResults[0] != PackageManager.PERMISSION_GRANTED
                        || grantResults[1] != PackageManager.PERMISSION_GRANTED
                        || grantResults[2] != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "No permissions!", Toast.LENGTH_SHORT).show();
                }
                // TODO: start discovery device
                break;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopScan();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        KCTBluetoothManager.getInstance().unregisterListener(iConnectListener);
    }

    // LE device scan {{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{
    ScanCallback mScanCallback = new ScanCallback() {
        @Override
        public void onScanResult(int type, @NonNull BluetoothLeDevice leDevice) {
            iConnectListener.onScanDevice(leDevice);
        }

        @Override
        public void onBatchScanResults(@NonNull List<BluetoothLeDevice> list) {

        }

        @Override
        public void onScanFailed(int err) {
        }
    };

    private void startScan(){
        KCTBluetoothManager.getInstance().scanDevice(true);
//        ScanSettings scanSettings = new ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build();
//        KCTBluetoothManager.getInstance().startScan(scanSettings, mScanCallback);
        notFondAnyDeviceTimer = new NotFondAnyDeviceTimer();
        handler.postDelayed(notFondAnyDeviceTimer, 5000);
    }

    private NotFondAnyDeviceTimer notFondAnyDeviceTimer;
    private class NotFondAnyDeviceTimer implements Runnable {
        @Override
        public void run() {
            if (this != notFondAnyDeviceTimer) {
                return;
            }
            notFondAnyDeviceTimer = null;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !isLocationServiceEnable()) {
                showLocationServiceTipDialog();
            } else {
                Toast.makeText(DeviceScanActivity.this, "Make sure it is turned on and nearby. then you can disable and reenable bluetooth to retry", Toast.LENGTH_LONG).show();
            }
        }
    }

    private boolean isLocationServiceEnable() {
        int locationMode = Settings.Secure.LOCATION_MODE_OFF;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
            try {
                locationMode = Settings.Secure.getInt(getContentResolver(), Settings.Secure.LOCATION_MODE);
            } catch (Throwable tr) {
                Log.w("isLocationServiceEnable", "Settings.Secure.getInt(context.getContentResolver(), Settings.Secure.LOCATION_MODE): " + tr, tr);
            }
        } else {
            String locationProviders = Settings.Secure.getString(getContentResolver(), Settings.Secure.LOCATION_PROVIDERS_ALLOWED);
            if (TextUtils.isEmpty(locationProviders)) {
                locationMode = Settings.Secure.LOCATION_MODE_OFF;
            } else if (locationProviders.contains(LocationManager.GPS_PROVIDER) && locationProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                locationMode = Settings.Secure.LOCATION_MODE_HIGH_ACCURACY;
            } else if (locationProviders.contains(LocationManager.GPS_PROVIDER)) {
                locationMode = Settings.Secure.LOCATION_MODE_SENSORS_ONLY;
            } else if (locationProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                locationMode = Settings.Secure.LOCATION_MODE_BATTERY_SAVING;
            }
        }
        return locationMode != Settings.Secure.LOCATION_MODE_OFF;
    }

    private AlertDialog locationServiceTipDialog;
    private void showLocationServiceTipDialog() {
        if (locationServiceTipDialog == null) {
            locationServiceTipDialog = new AlertDialog.Builder(this)
                    .setTitle("Enable Location")
                    .setMessage("Not seen any devices? Searching for available devices should enable Location(Location services), go Settings -> Location to enable.")
                    .setCancelable(false)
                    .setNegativeButton("cancel", (dialog, which) -> locationServiceTipDialog = null)
                    .setPositiveButton("ok", (dialog, which) -> {
                        locationServiceTipDialog = null;
                        stopScan();
                        Intent intent = new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS);
                        startActivityForResult(intent, ACTIVITY_REQUEST_ENABLE_LOCATION_SERVICE);
                    })
                    .show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == ACTIVITY_REQUEST_ENABLE_LOCATION_SERVICE) {
            if (isLocationServiceEnable()) {
                startScan();
            }
        }
    }

    private void stopScan(){
        KCTBluetoothManager.getInstance().scanDevice(false);
//        KCTBluetoothManager.getInstance().stopScan(mScanCallback);
        if (notFondAnyDeviceTimer != null) {
            handler.removeCallbacks(notFondAnyDeviceTimer);
            notFondAnyDeviceTimer = null;
        }
    }
    // LE device scan }}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}

    // classic device discovering {{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{{
    private void startDiscoveryClassicDevice() {
        if (discoveryClassicReceiver == null) {
            IntentFilter intentFilter = new IntentFilter();
            intentFilter.addAction(BluetoothDevice.ACTION_FOUND);
            intentFilter.addAction(BluetoothAdapter.ACTION_DISCOVERY_STARTED);
            intentFilter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);

            discoveryClassicReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    if (discoveryClassicReceiver == null) {
                        return;
                    }
                    String action = intent.getAction();
                    if (BluetoothAdapter.ACTION_DISCOVERY_STARTED.equals(action)) {
                        Log.i("classicReceiver", "ACTION_DISCOVERY_STARTED");
                    } else if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                        BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                        BluetoothClass bluetoothClass = intent.getParcelableExtra(BluetoothDevice.EXTRA_CLASS);
                        String name = intent.getStringExtra(BluetoothDevice.EXTRA_NAME);
                        int rssi = intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, (short) -127);
                        Log.v("classicReceiver", "ACTION_FOUND: " + device + " name=" + name + " rssi=" + rssi + " BT_class=" + bluetoothClass);
                        if (device.getType() != BluetoothDevice.DEVICE_TYPE_LE) {
                            BluetoothLeDevice leDevice = new BluetoothLeDevice(device, name, rssi, KCTBluetoothManager.DEVICE_MTK_SPP);
                            iConnectListener.onScanDevice(leDevice);
                        }
                    } else if (BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(action)) {
                        Log.i("classicReceiver", "ACTION_DISCOVERY_FINISHED");
                        cancelDiscoveryClassicDevice();
                    }
                }
            };

            // show the bonded devices
            Set<BluetoothDevice> pairedDevices = bluetoothAdapter.getBondedDevices();
            if (pairedDevices != null) {
                for (BluetoothDevice device : pairedDevices) {
                    if (device.getType() != BluetoothDevice.DEVICE_TYPE_LE) {
                        BluetoothLeDevice leDevice = new BluetoothLeDevice(device, KCTBluetoothManager.DEVICE_MTK_SPP);
                        iConnectListener.onScanDevice(leDevice);
                    }
                }
            }

            ContextCompat.registerReceiver(this, discoveryClassicReceiver, intentFilter, ContextCompat.RECEIVER_EXPORTED);
            if (!bluetoothAdapter.isDiscovering()) {
                bluetoothAdapter.startDiscovery();
            }
        }
    }

    private BroadcastReceiver discoveryClassicReceiver;

    private void cancelDiscoveryClassicDevice() {
        if (discoveryClassicReceiver != null) {
            unregisterReceiver(discoveryClassicReceiver);
            discoveryClassicReceiver = null;
            if (bluetoothAdapter.isDiscovering()) {
                bluetoothAdapter.cancelDiscovery();
            }
            onScanStop();
        }
    }
    // classic device discovering }}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}}

    @Override
    public void onClick(View v) {
        switch (v.getId()){
            case R.id.stop_scan_btn:
                stopScan();
                cancelDiscoveryClassicDevice();
                onScanStop();
                break;
            case R.id.scan_le_btn:
                // check the bt enabled
                if (!bluetoothAdapter.isEnabled()) {
                    Toast.makeText(this, R.string.pls_switch_bt_on, Toast.LENGTH_SHORT).show();
                    return;
                }
                // check the permission for scan
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    // Android 12 开始，需要 BLUETOOTH_SCAN 权限，部分手机还需要定位权限（比如三星）
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.BLUETOOTH_SCAN)) {
                            // TODO: show rationale for BLUETOOTH_SCAN
                        }
                        ActivityCompat.requestPermissions(this, new String[] {
                                Manifest.permission.ACCESS_FINE_LOCATION, // for Samsung
                                Manifest.permission.BLUETOOTH_CONNECT,
                                Manifest.permission.BLUETOOTH_SCAN
                        }, PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_scan);
                        return;
                    }
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
                            // TODO: show rationale for ACCESS_FINE_LOCATION
                        }
                        ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSIONS_REQUEST_ACCESS_FINE_LOCATION_FOR_scan);
                        return;
                    }
                    // maybe need check the location services whether enable
//                    if (!isLocationServiceEnable()) {
//                        ...
//                    }
                }
                bluetoothLeDeviceList.clear();
                adapter.notifyDataSetChanged();
                startScan();
                stopScanButton.setVisibility(View.VISIBLE);
                scanLeButton.setVisibility(View.GONE);
                scanClassicButton.setVisibility(View.GONE);
                break;
            case R.id.scan_classic_btn:
                // check the bt enabled
                if (!bluetoothAdapter.isEnabled()) {
                    Toast.makeText(this, R.string.pls_switch_bt_on, Toast.LENGTH_SHORT).show();
                    return;
                }
                // check the permission for getBondedDevices
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_SCAN) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
                            || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.BLUETOOTH_SCAN)
                                || ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.BLUETOOTH_CONNECT)) {
                            // TODO: show rationale for BLUETOOTH_SCAN and BLUETOOTH_CONNECT
                        }
                        ActivityCompat.requestPermissions(this, new String[] {
                                Manifest.permission.ACCESS_FINE_LOCATION, // for Samsung
                                Manifest.permission.BLUETOOTH_SCAN,
                                Manifest.permission.BLUETOOTH_CONNECT
                        }, PERMISSIONS_REQUEST_BLUETOOTH_SCAN_FOR_discovery);
                        return;
                    }
                }
                bluetoothLeDeviceList.clear();
                adapter.notifyDataSetChanged();
                startDiscoveryClassicDevice();
                stopScanButton.setVisibility(View.VISIBLE);
                scanLeButton.setVisibility(View.GONE);
                scanClassicButton.setVisibility(View.GONE);
                break;
        }
    }

    private void onScanStop() {
        stopScanButton.setVisibility(View.GONE);
        scanLeButton.setVisibility(View.VISIBLE);
        scanClassicButton.setVisibility(View.VISIBLE);
    }



    private ProgressDialog progressDialog;

    private synchronized void showProgressDialog(CharSequence text) {
        if (progressDialog == null) {
            progressDialog = new ProgressDialog(this);
            progressDialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
            progressDialog.setCancelable(false);
        }
        progressDialog.setMessage(text);
        progressDialog.show();
    }


    private boolean progressDialogIsShowing() {
        return progressDialog != null && progressDialog.isShowing();
    }

    private synchronized void dismissProgressDialog() {
        if (progressDialogIsShowing()) {
            progressDialog.dismiss();
        }
    }
}
