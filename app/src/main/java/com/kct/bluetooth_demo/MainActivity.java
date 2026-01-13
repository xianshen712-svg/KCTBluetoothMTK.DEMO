package com.kct.bluetooth_demo;


import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.content.ContentResolver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.cqkct.jl.WatchManager;
import com.cqkct.jl.bean.CameraControl;
import com.cqkct.jl.bean.HeartRate;
import com.cqkct.jl.bean.Hourly7DayWeather;
import com.jieli.jl_rcsp.constant.AttrAndFunCode;
import com.jieli.jl_rcsp.impl.HealthOpImpl;
import com.jieli.jl_rcsp.impl.RTCOpImpl;
import com.jieli.jl_rcsp.interfaces.OnOperationCallback;
import com.jieli.jl_rcsp.interfaces.rcsp.OnRcspEventListener;
import com.jieli.jl_rcsp.interfaces.watch.OnWatchOpCallback;
import com.jieli.jl_rcsp.model.HealthDataQuery;
import com.jieli.jl_rcsp.model.NotificationMsg;
import com.jieli.jl_rcsp.model.base.BaseError;
import com.jieli.jl_rcsp.model.command.watch.PushInfoDataToDeviceCmd;
import com.jieli.jl_rcsp.model.device.AlarmBean;
import com.jieli.jl_rcsp.model.device.AlarmListInfo;
import com.jieli.jl_rcsp.model.device.health.HealthData;
import com.jieli.jl_rcsp.model.device.health.HealthSettingInfo;
import com.jieli.jl_rcsp.model.device.health.SportsSteps;
import com.jieli.jl_rcsp.model.device.health.UserInfo;
import com.jieli.jl_rcsp.task.SimpleTaskListener;
import com.jieli.jl_rcsp.task.contacts.DeviceContacts;
import com.jieli.jl_rcsp.task.contacts.UpdateContactsTask;
import com.jieli.jl_rcsp.tool.callback.RcspEventListenerManager;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.bluetooth.bean.BluetoothLeDevice;
import com.kct.bluetooth.bean.FavoriteContact;
import com.kct.bluetooth.utils.Utils;
import com.kct.bluetooth_demo.jl.SyncTask;
import com.kct.bluetooth_demo.jl.SyncTaskManager;
import com.kct.command.BLEBluetoothManager;
import com.mediatek.ctrl.notification.NotificationController;
import com.mediatek.ctrl.notification.NotificationData;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class MainActivity extends AppCompatActivity implements View.OnClickListener{

    private static final int ACTIVITY_REQUEST_CODE_DeviceScanActivity = 1;

    private Button button;
    private TextView textView_send,textView_receive,textView_device,textView_connectState;
    private static final String TAG = MainActivity.class.getSimpleName();
    private SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd-HH-mm-ss");

    private static final int PERMISSION_REQUEST_CODE = 1;

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onServiceEventMainThread(MessageEvent messageEvent){
        if(messageEvent != null && messageEvent.getMessage() != null){
            switch (messageEvent.getMessage()){
                case MessageEvent.RECEIVE_DATA:
                    textView_receive.setText(Arrays.toString((byte[])messageEvent.getObject()));
                    break;
                case MessageEvent.CONNECT_STATE:
                    textView_device.setText(PreferencesUtils.getName(this));
                    int connect_state = (int) messageEvent.getObject();
                    if(connect_state == KCTBluetoothManager.STATE_NONE){
                        textView_connectState.setText(getString(R.string.connect_none));
                    }else if(connect_state == KCTBluetoothManager.STATE_CONNECTING){
                        textView_connectState.setText(getString(R.string.connecting));
                    }else if(connect_state == KCTBluetoothManager.STATE_CONNECTED){
                        textView_connectState.setText(getString(R.string.connected));
                    }else if(connect_state == KCTBluetoothManager.STATE_CONNECT_FAIL){
                        textView_connectState.setText(getString(R.string.connect_fail));
                    }
                    break;

                case MessageEvent.RSP_INFO:
                    textView_receive.setText((String) messageEvent.getObject());
                    break;

                case MessageEvent.DEVICE_NOTI_INFO:
                    textView_receive.setText((String) messageEvent.getObject());
                    break;
            }

        }
    }


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        EventBus.getDefault().register(this);
        button = (Button) findViewById(R.id.connect);
        button.setOnClickListener(this);
        textView_send = (TextView) findViewById(R.id.textView_send_data);
        textView_receive = (TextView) findViewById(R.id.textView_receive_data);
        textView_device = (TextView) findViewById(R.id.textView_device);
        textView_connectState = (TextView) findViewById(R.id.textView_connectState);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String[] permissions;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                permissions = new String[]{
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                };
            } else {
                permissions = new String[]{
                        Manifest.permission.READ_PHONE_STATE,
                        Manifest.permission.ACCESS_FINE_LOCATION
                };
            }
            ActivityCompat.requestPermissions(this, permissions, PERMISSION_REQUEST_CODE);
        }

        findViewById(R.id.connect).setOnClickListener(this);
        findViewById(R.id.disConnect).setOnClickListener(this);
        findViewById(R.id.bondAuth).setOnClickListener(this);
        findViewById(R.id.syn_time).setOnClickListener(this);
        findViewById(R.id.syn_mtk_birthday).setOnClickListener(this);
        findViewById(R.id.syn_firmware).setOnClickListener(this);
        findViewById(R.id.find_device).setOnClickListener(this);
        findViewById(R.id.syn_brace).setOnClickListener(this);
        findViewById(R.id.syn_run).setOnClickListener(this);
        findViewById(R.id.syn_sleep).setOnClickListener(this);
        findViewById(R.id.syn_heart).setOnClickListener(this);
        findViewById(R.id.syn_blood).setOnClickListener(this);
        findViewById(R.id.syn_oxygen).setOnClickListener(this);
        findViewById(R.id.syn_sport).setOnClickListener(this);
        findViewById(R.id.syn_realRun).setOnClickListener(this);
        findViewById(R.id.syn_realHeart).setOnClickListener(this);
        findViewById(R.id.syn_userInfo).setOnClickListener(this);
        findViewById(R.id.syn_sysInfo).setOnClickListener(this);
        findViewById(R.id.syn_camera).setOnClickListener(this);
        findViewById(R.id.syn_unit).setOnClickListener(this);
        findViewById(R.id.syn_notification).setOnClickListener(this);
        findViewById(R.id.syn_call).setOnClickListener(this);
        findViewById(R.id.syn_sms).setOnClickListener(this);
        findViewById(R.id.syn_clock).setOnClickListener(this);
        findViewById(R.id.syn_water).setOnClickListener(this);
        findViewById(R.id.syn_longSit).setOnClickListener(this);
        findViewById(R.id.syn_noDir).setOnClickListener(this);
        findViewById(R.id.firmware_upgrade).setOnClickListener(this);
        findViewById(R.id.syn_motion_state_device).setOnClickListener(this);    //运动状态同步到设备
        findViewById(R.id.syn_sport_motion_setting).setOnClickListener(this);    //运动目标设置
        findViewById(R.id.gesture_control).setOnClickListener(this);    //手势智控设置
        findViewById(R.id.heart_rate_monitoring_setup).setOnClickListener(this); //心率监测设置
        findViewById(R.id.syn_bind_device).setOnClickListener(this);    //设备绑定请求
        findViewById(R.id.syn_unbind_device).setOnClickListener(this);    //解除绑定请求
        findViewById(R.id.device_reset).setOnClickListener(this);    //恢复出厂
        findViewById(R.id.syn_hid_connect).setOnClickListener(this);    //HID蓝牙连接
        findViewById(R.id.syn_hid_disConnect).setOnClickListener(this);    //HID断开连接
        findViewById(R.id.push_agps).setOnClickListener(this);
        findViewById(R.id.custom_clock_dial).setOnClickListener(this);
        findViewById(R.id.set_night_mode).setOnClickListener(this); // 设置夜间模式
        findViewById(R.id.syn_weather).setOnClickListener(this); // 同步天气
        findViewById(R.id.get_battery).setOnClickListener(this); // 获取电池状态
        findViewById(R.id.rename_device_bt_name).setOnClickListener(this); // 重命名设备蓝牙名称
        findViewById(R.id.additional_text).setOnClickListener(this);
        findViewById(R.id.get_device_sn).setOnClickListener(this);
        findViewById(R.id.syn_body_temperature_history).setOnClickListener(this);
        findViewById(R.id.body_temperature_monitoring_conf).setOnClickListener(this);
        findViewById(R.id.push_medicine_remind).setOnClickListener(this);
        findViewById(R.id.push_menstrual_cycle).setOnClickListener(this);
        findViewById(R.id.ect).setOnClickListener(this);
        findViewById(R.id.sync_ecg_history).setOnClickListener(this);
        findViewById(R.id.favoriteContacts).setOnClickListener(this);
        findViewById(R.id.real_ecg).setOnClickListener(this);

        if (PreferencesUtils.reconnectable(this)) {
            onServiceEventMainThread(new MessageEvent(MessageEvent.CONNECT_STATE, KCTBluetoothManager.getInstance().getConnectState()));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
            if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendAppEcgState_pack(1));
            } else {
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKAPKState_pack(1));
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKAppECGState_pack(1));
            }
        }

    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case PERMISSION_REQUEST_CODE:
                KCTBluetoothManager.getInstance().init(this);
                break;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case ACTIVITY_REQUEST_CODE_DeviceScanActivity:
                if (resultCode == RESULT_OK) {
                    BluetoothLeDevice leDevice = data.getParcelableExtra("leDevice");
                    Log.i(TAG, "connect device: " + leDevice);
                    textView_device.setText(PreferencesUtils.getName(this));
                }
                break;
            default:
                break;
        }
    }

    @Override
    public void onClick(View v) {
        switch (v.getId()){
            case R.id.connect:
                if(PreferencesUtils.reconnectable(this)){
                    Toast.makeText(this,getString(R.string.please_disconnect),Toast.LENGTH_SHORT).show();
                }else {
                    startActivityForResult(new Intent(this, DeviceScanActivity.class), ACTIVITY_REQUEST_CODE_DeviceScanActivity);
                }
                break;
            case R.id.disConnect: {
                String addr = PreferencesUtils.getAddress(this);
                if (!TextUtils.isEmpty(addr)) {
                    KCTBluetoothManager.getInstance().disconnect();
                }
                break;
            }
            case R.id.bondAuth: {
                String addr = PreferencesUtils.getAddress(this);
                if (!TextUtils.isEmpty(addr)) {
                    KCTBluetoothManager.getInstance().bondDevice(addr);
                }
                break;
            }
            case R.id.syn_time: {
                KCTBluetoothManager.getInstance().synTime();
                break;
            }
            case R.id.syn_mtk_birthday: {
                KCTBluetoothManager.getInstance().synMtkBirthday();
                break;
            }
            case R.id.syn_firmware: {
                KCTBluetoothManager.getInstance().synFirmware();
                break;
            }
            case R.id.find_device: {
                KCTBluetoothManager.getInstance().findDevice();
                break;
            }
            case R.id.syn_brace: {
                KCTBluetoothManager.getInstance().synBrace();
                break;
            }
            case R.id.syn_run: {
                KCTBluetoothManager.getInstance().synRun();
                break;
            }
            case R.id.syn_sleep: {
                KCTBluetoothManager.getInstance().synSleep();
                break;
            }
            case R.id.syn_heart: {
                KCTBluetoothManager.getInstance().synHeart();
                break;
            }
            case R.id.syn_blood: {
                KCTBluetoothManager.getInstance().synBlood();
                break;
            }
            case R.id.syn_oxygen: {
                KCTBluetoothManager.getInstance().synOxygen();
                break;
            }
            case R.id.syn_sport: {
                KCTBluetoothManager.getInstance().synSport();
                break;
            }
            case R.id.syn_realRun: {
                KCTBluetoothManager.getInstance().synRealRun();
                break;
            }
            case R.id.syn_realHeart: {
                KCTBluetoothManager.getInstance().synRealHeart();
                break;
            }
            case R.id.syn_userInfo: {
                KCTBluetoothManager.getInstance().synUserInfo();
                break;
            }
            case R.id.syn_sysInfo: {
                KCTBluetoothManager.getInstance().synSysInfo();
                break;
            }
            case R.id.syn_camera: {
                KCTBluetoothManager.getInstance().synCamera();
                break;
            }
            case R.id.syn_unit: {
                KCTBluetoothManager.getInstance().synUnit();
                break;
            }
            case R.id.syn_notification: {
                KCTBluetoothManager.getInstance().synNotification();
                break;
            }
            case R.id.syn_call: {
                KCTBluetoothManager.getInstance().synCall();
                break;
            }
            case R.id.syn_sms: {
                KCTBluetoothManager.getInstance().synSms();
                break;
            }
            case R.id.syn_clock: {
                KCTBluetoothManager.getInstance().synClock();
                break;
            }
            case R.id.syn_water: {
                KCTBluetoothManager.getInstance().synWater();
                break;
            }
            case R.id.syn_longSit: {
                KCTBluetoothManager.getInstance().synLongSit();
                break;
            }
            case R.id.syn_noDir: {
                KCTBluetoothManager.getInstance().synNoDir();
                break;
            }
            case R.id.firmware_upgrade: {
                KCTBluetoothManager.getInstance().firmwareUpgrade();
                break;
            }
            case R.id.syn_motion_state_device: {
                KCTBluetoothManager.getInstance().synMotionStateDevice();
                break;
            }
            case R.id.syn_sport_motion_setting: {
                KCTBluetoothManager.getInstance().synSportMotionSetting();
                break;
            }
            case R.id.gesture_control: {
                KCTBluetoothManager.getInstance().gestureControl();
                break;
            }
            case R.id.heart_rate_monitoring_setup: {
                KCTBluetoothManager.getInstance().heartRateMonitoringSetup();
                break;
            }
            case R.id.syn_bind_device: {
                KCTBluetoothManager.getInstance().synBindDevice();
                break;
            }
            case R.id.syn_unbind_device: {
                KCTBluetoothManager.getInstance().synUnbindDevice();
                break;
            }
            case R.id.device_reset: {
                KCTBluetoothManager.getInstance().deviceReset();
                break;
            }
            case R.id.syn_hid_connect: {
                KCTBluetoothManager.getInstance().synHidConnect();
                break;
            }
            case R.id.syn_hid_disConnect: {
                KCTBluetoothManager.getInstance().synHidDisConnect();
                break;
            }
            case R.id.push_agps: {
                KCTBluetoothManager.getInstance().pushAgps();
                break;
            }
            case R.id.custom_clock_dial: {
                KCTBluetoothManager.getInstance().customClockDial();
                break;
            }
            case R.id.set_night_mode: {
                KCTBluetoothManager.getInstance().setNightMode();
                break;
            }
            case R.id.syn_weather: {
                KCTBluetoothManager.getInstance().synWeather();
                break;
            }
            case R.id.get_battery: {
                KCTBluetoothManager.getInstance().getBattery();
                break;
            }
            case R.id.rename_device_bt_name: {
                KCTBluetoothManager.getInstance().renameDeviceBtName();
                break;
            }
            case R.id.additional_text: {
                KCTBluetoothManager.getInstance().additionalText();
                break;
            }
            case R.id.get_device_sn: {
                KCTBluetoothManager.getInstance().getDeviceSn();
                break;
            }
            case R.id.syn_body_temperature_history: {
                KCTBluetoothManager.getInstance().synBodyTemperatureHistory();
                break;
            }
            case R.id.body_temperature_monitoring_conf: {
                KCTBluetoothManager.getInstance().bodyTemperatureMonitoringConf();
                break;
            }
            case R.id.push_medicine_remind: {
                KCTBluetoothManager.getInstance().pushMedicineRemind();
                break;
            }
            case R.id.push_menstrual_cycle: {
                KCTBluetoothManager.getInstance().pushMenstrualCycle();
                break;
            }
            case R.id.ect: {
                KCTBluetoothManager.getInstance().ect();
                break;
            }
            case R.id.sync_ecg_history: {
                KCTBluetoothManager.getInstance().syncEcgHistory();
                break;
            }
            case R.id.favoriteContacts: {
                KCTBluetoothManager.getInstance().favoriteContacts();
                break;
            }
            case R.id.real_ecg: {
                KCTBluetoothManager.getInstance().realEcg();
                break;
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_main, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        // 将switch语句改为if-else语句以兼容新的AGP版本
        int itemId = item.getItemId();
        if (itemId == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (itemId == R.id.heart_rate_monitoring_setup) {
                    PreferencesUtils.putReconnectable(this, false);
                    KCTBluetoothManager.getInstance().close();
                    try {
                        BluetoothDevice device = BluetoothAdapter.getDefaultAdapter().getRemoteDevice(addr);
                        if (!BluetoothAdapter.getDefaultAdapter().isEnabled()) {
                            Toast.makeText(this, getString(R.string.pls_switch_bt_on), Toast.LENGTH_SHORT).show();
                        } else if (KCTBluetoothManager.getInstance().unPair(device)) {
                            PreferencesUtils.putAddress(this, null);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
                break;

            case R.id.bondAuth:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] setTime_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        setTime_pack = BLEBluetoothManager.BLE_COMMAND_a2d_bondAuth_pack();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        setTime_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKBondAuth_pack(true);
                    }
                    if (setTime_pack != null) {
                        textView_send.setText(Arrays.toString(setTime_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(setTime_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.syn_time:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] setTime_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        setTime_pack = BLEBluetoothManager.BLE_COMMAND_a2d_settime_pack(this);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        setTime_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKTime_pack(this);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("JL syncTime");
                        new RTCOpImpl(WatchManager.getInstance()).syncTime(KCTBluetoothManager.getInstance().getConnectDevice(), new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {
                                textView_receive.setText("JL syncTime: " + aBoolean);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText("JL syncTime: " + baseError);
                            }
                        });
                        ContentResolver cv = getContentResolver();
                        String strTimeFormat = android.provider.Settings.System.getString(cv, android.provider.Settings.System.TIME_12_24); // 获取当前系统时间格式
                        boolean is12 = "12".equals(strTimeFormat);
                        WatchManager.getInstance().setTimeFormat(is12, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {

                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                        return;
                    }
                    if (setTime_pack != null) {
                        textView_send.setText(Arrays.toString(setTime_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(setTime_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.syn_mtk_birthday:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] setTime_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                        return;
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        setTime_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKSynUserInfoBirthday_pack(this, new Date());
                    }
                    if (setTime_pack != null) {
                        textView_send.setText(Arrays.toString(setTime_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(setTime_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.syn_firmware:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] firmwareData_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        firmwareData_pack = BLEBluetoothManager.BLE_COMMAND_a2d_getFirmwareData_pack();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        WatchManager.getInstance().getSeriesNumber(new OnWatchOpCallback<Integer>() {
                            @Override
                            public void onSuccess(Integer integer) {
                                textView_receive.setText(integer + "\n" + textView_receive.getText());
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText(baseError + "\n" + textView_receive.getText());
                            }
                        });
                        WatchManager.getInstance().getVersion(new OnWatchOpCallback<String>() {
                            @Override
                            public void onSuccess(String s) {
                                textView_receive.setText(textView_receive.getText() + s);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText(textView_receive.getText() + "\n" + baseError);
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        firmwareData_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKConfig_pack();
                    }
                    textView_send.setText(Arrays.toString(firmwareData_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(firmwareData_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.find_device:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] findDevice_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        findDevice_pack = BLEBluetoothManager.BLE_COMMAND_a2d_findDevice_pack();
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        findDevice_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKFindDevice_pack(1);
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                        return;
                    }
                    textView_send.setText(Arrays.toString(findDevice_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(findDevice_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_brace:  //syn Smart bracelet Info
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] braceletSet_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        braceletSet_pack = BLEBluetoothManager.BLE_COMMAND_a2d_getBraceletSet_pack();
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        braceletSet_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKConfig_pack();
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                        return;
                    }
                    textView_send.setText(Arrays.toString(braceletSet_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(braceletSet_pack);
                }else {
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_run:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] run_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        run_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(3, simpleDateFormat.format(new Date()));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncStep();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        run_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKBurstRun_pack();
                    }
                    textView_send.setText(Arrays.toString(run_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(run_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_sleep:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] sleep_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        Calendar yesterday = Calendar.getInstance();
                        yesterday.add(Calendar.DAY_OF_YEAR, -1);
                        sleep_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(1, simpleDateFormat.format(yesterday.getTime()));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncSleep();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        sleep_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKBurstSleep_pack();
                    }
                    textView_send.setText(Arrays.toString(sleep_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(sleep_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_heart:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] heart_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        Calendar c = Calendar.getInstance();
                        c.set(Calendar.HOUR_OF_DAY, 0);
                        c.set(Calendar.MINUTE, 0);
                        c.set(Calendar.SECOND, 0);
                        c.set(Calendar.MILLISECOND, -1);
                        heart_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(2, c);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncHeartRate();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        heart_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKHeart_pack();
                    }
                    textView_send.setText(Arrays.toString(heart_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(heart_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_sport:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] sport_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        sport_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(4, simpleDateFormat.format(new Date()));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncSportsRecord();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        sport_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKSportIndex_pack();
                    }
                    textView_send.setText(Arrays.toString(sport_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(sport_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_realRun:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] realRun_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        realRun_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synRealData_pack(3);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");

                        WatchManager.getInstance().registerOnRcspEventListener(new OnRcspEventListener() {
                            @Override
                            public void onHealthDataChange(BluetoothDevice device, HealthData data) {
                                //此处将回调健康数据
                                switch (data.type) {//根据类型不同分类
                                    case 10:               //当前步数（平时佩戴整天的步数）
                                        SportsSteps sportsSteps = new SportsSteps(data.version, data.subMask, data.data);
                                         sportsSteps.getStepNum();    //步数
                                         sportsSteps.getDistance();   //距离
                                         sportsSteps.getCalorie();    //热量
                                        textView_receive.setText(" step: " + sportsSteps.getStepNum() + "\n distance: " + (sportsSteps.getDistance() * 10) + "m\n Calories: " + sportsSteps.getCalorie() + "kCal");
                                        break;
                                }
                            }
                        });
                        //通过掩码获取实时数据，相关掩码位：10
                        int mask = 0x01 << 10;
                        // subMask 表示获取具体哪几项数据，从低位到高位排序，bit0 步数，bit1距离，bit2卡路里
                        byte[] subMask = new byte[]{0x03};
                        //当前数据版本：0
                        byte version = 0;
                        //执行读取健康数据功能并且等待结果回调
                        HealthOpImpl healthOp = new HealthOpImpl(WatchManager.getInstance());
                        healthOp.readHealthData(healthOp.getConnectedDevice(), new HealthDataQuery(version, mask, subMask), new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //成功回调
                                //结果将在OnRcspEventListener#onHealthDataChange回调
                            }
                            @Override
                            public void onFailed(BaseError error) {
                                //失败回调
                                //error - 错误信息
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        realRun_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKCurrentAllRun_pack();
                        // this command will response with IReceiveListener.onReceive(17, true, "xxx,xxx,xxx,...")
                        // see KCTBluetoothService.iReceiveCallback:
                        //     case 0x11:
                        //         }else if(KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP){
                        //
                    }
                    textView_send.setText(Arrays.toString(realRun_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(realRun_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_realHeart:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] realHeart_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        realHeart_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synRealData_pack(2);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        WatchManager.getInstance().getLastHeartRate(new OnWatchOpCallback<HeartRate>() {
                            @Override
                            public void onSuccess(HeartRate heartRate) {
                                textView_receive.setText("" + heartRate);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        realHeart_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKHeart_pack();
                    }
                    textView_send.setText(Arrays.toString(realHeart_pack));
                    textView_receive.setText("");
                    KCTBluetoothManager.getInstance().sendCommand_a2d(realHeart_pack);
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_blood:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] blood_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        blood_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(5, simpleDateFormat.format(new Date()));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncBloodPressure();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        blood_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKPressure_pack();
                    }
                    if(blood_pack != null) {
                        textView_send.setText(Arrays.toString(blood_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(blood_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_oxygen:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] oxygen_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        oxygen_pack = BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(7, simpleDateFormat.format(new Date()));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        SyncTaskManager.getInstance().syncSpO2();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        oxygen_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKOxyen_pack();
                    }
                    if(oxygen_pack != null) {
                        textView_send.setText(Arrays.toString(oxygen_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(oxygen_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_userInfo:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] userInfo_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        HashMap<String, Object> userInfoMap = new HashMap<>();
                        userInfoMap.put("sex", 1);
                        userInfoMap.put("weight", 60);
                        userInfoMap.put("height", 170);
                        userInfoMap.put("age", 18);
                        userInfoMap.put("goal", 6000);
                        userInfo_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setInformation_pack(this, userInfoMap);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        WatchManager watchManager = WatchManager.getInstance();
                        //初始化健康功能实现
                        HealthOpImpl healthOp = new HealthOpImpl(watchManager);
                        //获取缓存的设置状态，使用缓存状态需要先主动获取状态，避免状态不一致，sdk不会自动获取设备的设置状态
//                        healthOp.readHealthSettings(healthOp.getConnectedDevice(), 0x01 << AttrAndFunCode.HEALTH_SETTING_TYPE_USER_INFO, new OnOperationCallback<Boolean>() {
//                            @Override
//                            public void onSuccess(Boolean aBoolean) {
//                                HealthSettingInfo healthSettingInfo = watchManager.getDeviceInfo().getHealthSettingInfo();
//                                UserInfo userInfo = healthSettingInfo.getUserInfo();
//                            }
//                            @Override
//                            public void onFailed(BaseError baseError) {
//                            }
//                        });
                        UserInfo userInfo = new UserInfo(null);
                        userInfo.setSex((byte) UserInfo.SEX_WOMAN); // 0x00:女 0x01:男
                        userInfo.setWeight((short) 60); // kg
                        userInfo.setHeight((short) 171); // cm
                        userInfo.setBirthDay((byte) 1);
                        userInfo.setBirthMonth((byte) 1);
                        userInfo.setBirthYear(1990);
                        //执行配置健康设置信息功能并等待结果回调
                        healthOp.configHealthSettings(healthOp.getConnectedDevice(), userInfo, new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //成功回调
                                //修改成功后，可以重新读取健康设置信息
                                //int mask = 1 << userInfo.toAttr().getType();
                                //healthOp.readHealthSettings(healthOp.getConnectedDevice(), mask, null);
                                textView_receive.setText("ok");
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //失败回调
                                //error - 错误信息
                                textView_receive.setText("" + error);
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        userInfo_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKSynUserInfo_pack(this,10000,1,170,60);
                    }
                    if(userInfo_pack != null) {
                        textView_send.setText(Arrays.toString(userInfo_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(userInfo_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
            case R.id.syn_sysInfo:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] userInfo_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        userInfo_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setSystemData_pack(this);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        WatchManager.getInstance().setLanguage(0, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {
                                textView_receive.setText("" + aBoolean);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText("" + baseError);
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                    if(userInfo_pack != null) {
                        textView_send.setText(Arrays.toString(userInfo_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(userInfo_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_camera:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] camera_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        camera_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setTakePhoto_pack(1);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager.getInstance().setCameraControlStatus(CameraControl.CLOSE, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {
                                textView_receive.setText("" + aBoolean);
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText("" + baseError);
                            }
                        });
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        camera_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKCamera_pack(1);
                    }
                    if(camera_pack != null) {
                        textView_send.setText(Arrays.toString(camera_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(camera_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_unit:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] unit_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        unit_pack =  BLEBluetoothManager.BLE_COMMAND_a2d_setUnit_pack(0,0);
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        unit_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKUnit_pack(0,0);
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if(unit_pack != null) {
                        textView_send.setText(Arrays.toString(unit_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(unit_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_notification:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] call_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
//                        final EditText editText = new EditText(this);
//                        editText.setHint("输入消息内容");
//                        int pix8 = getResources().getDimensionPixelSize(R.dimen.dimen_8dp);
//                        int pix16 = getResources().getDimensionPixelSize(R.dimen.dimen_16dp);
//
//                        final AlertDialog alertDialog = new AlertDialog.Builder(this)
//                                .setTitle("消息内容")
//                                .setView(editText, pix16, pix8, pix16, pix8)
//                                .setCancelable(false)
//                                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
//                                    @Override
//                                    public void onClick(DialogInterface dialog, int which) {
//                                        String msg = editText.getText().toString();
//                                        byte[] data = BLEBluetoothManager.BLE_COMMAND_a2d_sendNotificationData_pack(2, msg);
//                                        if(data != null) {
//                                            textView_send.setText(Arrays.toString(data));
//                                            textView_receive.setText("");
//                                            KCTBluetoothManager.getInstance().sendCommand_a2d(data);
//                                        }
//                                    }
//                                })
//                                .setNegativeButton(android.R.string.cancel, null)
//                                .show();
//                        if(call_pack != null) {
//                            textView_send.setText(Arrays.toString(call_pack));
//                            textView_receive.setText("");
//                            KCTBluetoothManager.getInstance().sendCommand_a2d(call_pack);
//                        }
                        startActivity(new Intent(this, PushNotificationActivity.class));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        NotificationMsg msg = new NotificationMsg()
                                .setAppName("com.tencent.mm")
                                .setFlag(2)
                                .setContent("帅小伙:[1条] 你好，欢迎使用分动圈，乐享运动，助力健康!")
                                .setTitle("测试消息")
                                .setTime(new Date().getTime())
                                .setOp(NotificationMsg.OP_PUSH);
                        watchManager.pushMessageInfo(msg, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //回调成功
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //回调失败
                                //error： 错误信息
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        NotificationData notificationData = new NotificationData();
                        notificationData.setPackageName("com.kct.fundo.factory");
                        notificationData.setAppID("AppID");
                        notificationData.setGroupKey("GroupKey");
                        notificationData.setTag("Tag");
                        notificationData.setTextList(new String[]{"notification title", "notification content", "TextList 2", "TextList 3", "TextList 4", "TextList 5"});
                        notificationData.setTickerText("notification ticker");
//                        notificationData.setGroupKey("");
//                        notificationData.setAppID("4");
//                        notificationData.setTag("");
                        notificationData.setWhen(System.currentTimeMillis());
                        notificationData.setMsgId(121);
                        notificationData.setActionsList(null);
                        NotificationController.getInstance(this).sendNotfications(notificationData);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_call:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] call_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        call_pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendNotificationData_pack(0, "It is call message");
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        // app监听电话状态，收到来电后，获取电话号码和联系人信息，将其组装为通知消息后，可提供给设备展示来电姓名。
                        // AppName 固定为 Telephony
                        // Flag 固定为 5
                        // Title "Incoming Call"，或对应的其他语言的翻译
                        // 内容为：电话号码:姓名，号码和姓名中间是冒号，姓名中出现冒号的需要使用'\'符号进行转义，当然，姓名中有'\'的也需要转义，这个字段的内容总共不能超过127字节（UTF-8）；
                        // Time字段：App收到来电通知时的时间。
                        WatchManager watchManager = WatchManager.getInstance();
                        NotificationMsg msg = new NotificationMsg()
                                .setAppName("Telephony")
                                .setFlag(5)
                                .setTitle("Incoming Call")
                                .setContent("13000000000:张三")
                                .setTime(new Date().getTime())
                                .setOp(NotificationMsg.OP_PUSH);
                        watchManager.pushMessageInfo(msg, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //回调成功
                            }
                            @Override
                            public void onFailed(BaseError error) {
                                //回调失败
                                //error： 错误信息
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        NotificationController.getInstance(this).sendCallMessage("123456789","call","call message",1);
                    }
                    if(call_pack != null) {
                        textView_send.setText(Arrays.toString(call_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(call_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_sms:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] sms_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        sms_pack =  BLEBluetoothManager.BLE_COMMAND_a2d_sendNotificationData_pack(1,"It is sms message");
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        NotificationMsg msg = new NotificationMsg()
                                .setAppName("SMS")
                                .setFlag(1)
                                .setTitle("SMS")
                                .setContent("This is test SMS")
                                .setTime(new Date().getTime())
                                .setOp(NotificationMsg.OP_PUSH);
                        watchManager.pushMessageInfo(msg, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //回调成功
                            }
                            @Override
                            public void onFailed(BaseError error) {
                                //回调失败
                                //error： 错误信息
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        NotificationController.getInstance(this).sendSmsMessage("sms message","123456789");
                    }
                    if(sms_pack != null) {
                        textView_send.setText(Arrays.toString(sms_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(sms_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_clock:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] clock_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        ArrayList<HashMap<String,Object>> list = new ArrayList<>();
                        HashMap<String,Object> clockMap = new HashMap<>();
                        clockMap.put("enable",true);
                        clockMap.put("hour",9);
                        clockMap.put("minute",0);
                        clockMap.put("repeat","1001111");
                        clockMap.put("type",1);

                        HashMap<String,Object> clockMap1 = new HashMap<>();
                        clockMap1.put("enable",true);
                        clockMap1.put("hour",10);
                        clockMap1.put("minute",0);
                        clockMap1.put("repeat","1011010");
                        clockMap1.put("type",1);

                        list.add(clockMap);
                        list.add(clockMap1);
                        clock_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setAlarmClock_pack(list);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        //初始化时钟功能实现类
                        RTCOpImpl rtcOp = new RTCOpImpl(watchManager);
                        //注册Rcsp事件监听器
                        rtcOp.getRcspOp().registerOnRcspEventListener(new OnRcspEventListener() {
                            @Override
                            public void onAlarmListChange(BluetoothDevice device, AlarmListInfo alarmListInfo) {
                                //此处将会回调闹钟列表信息
                            }
                        });
                        //        AlarmBean alarmBean = "通过读取闹钟得到";
                        AlarmBean alarmBean = new AlarmBean();
                        alarmBean.setHour((byte) 13);
                        alarmBean.setMin((byte) 2);
                        alarmBean.setRepeatMode((byte) 0x01); // bit1至bit7分别表示周一至周日。bit0表示每天，所以每天的情况应该使用0x01而不是0xFE。
                        alarmBean.setOpen(true);
                        //执行创建或修改闹钟功能并等待结果回调
                        rtcOp.addOrModifyAlarm(rtcOp.getConnectedDevice(), alarmBean, new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //成功回调,成功设置后重新获取闹钟列表，更新UI
                                //rtcOp.readAlarmList(rtcOp.getConnectedDevice(), null);
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //失败回调
                                //error -- 错误信息
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                    if(clock_pack != null) {
                        textView_send.setText(Arrays.toString(clock_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(clock_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_water:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] water_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        HashMap<String,Object> waterMap = new HashMap<>();
                        waterMap.put("enable",false);
                        waterMap.put("startHour",9);
                        waterMap.put("startMin",0);
                        waterMap.put("endHour",11);
                        waterMap.put("endMin",0);
                        waterMap.put("repeat", "1010111");
                        waterMap.put("interval",30);
                        water_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setDrink_pack(waterMap);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        textView_send.setText("");
                        textView_receive.setText("");
                        WatchManager.getInstance().setDrinkWaterReminder(true, 8, 0, 22, 0, 60, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {
                                textView_receive.setText("ok");
                            }

                            @Override
                            public void onFailed(BaseError baseError) {
                                textView_receive.setText("" + baseError);
                            }
                        });
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                    if(water_pack != null) {
                        textView_send.setText(Arrays.toString(water_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(water_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_longSit:
                startActivity(new Intent(this, LongSitActivity.class));
                break;
            case R.id.syn_noDir:
                if(KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] disturb_pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        HashMap<String, Object> noDisturbMap = new HashMap<>();
                        noDisturbMap.put("enable", false);
                        noDisturbMap.put("startHour", 9);
                        noDisturbMap.put("startMin", 0);
                        noDisturbMap.put("endHour", 11);
                        noDisturbMap.put("endMin", 0);
                        disturb_pack = BLEBluetoothManager.BLE_COMMAND_a2d_setDisturb_pack(noDisturbMap);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                        return;
                    }else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                    if(disturb_pack != null) {
                        textView_send.setText(Arrays.toString(disturb_pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(disturb_pack);
                    }
                }else{
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.firmware_upgrade:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        startActivity(new Intent(this, DfuActivity.class));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        startActivity(new Intent(this, DfuActivity.class));
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_motion_state_device:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_synMotionStateToDevice_pack(0, 1));
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_sport_motion_setting:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_synMotionSetting_pack(50, 1, 100, 1000));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager.getInstance().setGoalStep(10000, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {

                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                    } else {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this,getString(R.string.device_not_connect),Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.gesture_control:
                startActivity(new Intent(this, GestureActivity.class));
                break;
            case R.id.set_night_mode:
                startActivity(new Intent(this, NightModeActivity.class));
                break;
            case R.id.heart_rate_monitoring_setup:
                startActivity(new Intent(this, HeartRateMonitoringActivity.class));
                return true;
            case R.id.syn_bind_device:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_setBindDevice_pack(new byte[]{1, 2, 3, 4, 5, 6}, "AE:12:34:56:DE:88"));
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                return true;
            case R.id.syn_unbind_device:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {

                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_setUnBindDevice_pack());
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.device_reset:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendReset_pack();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.syn_hid_connect:
                KCTBluetoothManager.getInstance().hidConnect(KCTBluetoothManager.getInstance().getConnectDevice());
                break;
            case R.id.syn_hid_disConnect:
                KCTBluetoothManager.getInstance().hidDisConnect(KCTBluetoothManager.getInstance().getConnectDevice());
                break;

            case R.id.push_agps:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        startActivityForResult(new Intent(this, PushAGPSDataActivity.class), 1);
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.custom_clock_dial:
                startActivityForResult(new Intent(this, WatchFaceActivity.class), 2);
                break;

            case R.id.syn_weather:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        selectWeatherDataSet();
//                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_synWeatherData_pack(
//                                new HashMap<String, Object>() {{
//                                    put("lowTem", 5); // 最低气温
//                                    put("highTem", 25); // 最高气温
//                                    put("code", 1); // 天气现象 （0：晴，1：阴，2：雨，3：雪）
//                                    // 根据具体的设备情况，启用以下的功能
////                                    put("curTem", 22); // 当前气温
////                                    put("city", "重庆"); // 地理地址
//                                }},
//                                new HashMap<String, Object>() {{
//                                    put("lowTem", 4);
//                                    put("highTem", 20);
//                                    put("code", 2);
//                                }},
//                                new HashMap<String, Object>() {{
//                                    put("lowTem", 5);
//                                    put("highTem", 25);
//                                    put("code", 3);
//                                }}
//                                // 根据具体设备情况，可以增加更多天数的天气信息
////                                , new HashMap<String, Object>() {{
////                                    put("lowTem", 5);
////                                    put("highTem", 20);
////                                    put("code", 3);
////                                }}
////                                , new HashMap<String, Object>() {{
////                                    put("lowTem", 4);
////                                    put("highTem", 25);
////                                    put("code", 3);
////                                }}
////                                ...
//                                );
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        String province = "省份";
                        String city = "城市";
                        byte weatherCode = 3;//天气编码，参考天气编码表
                        byte temperature = 4;//温度
                        byte humidity = 50;   //湿度
                        byte windPower = 3;  //风力等级
                        byte windDirectionCode = 6; //方向编码，参考方向编码表
                        long time = System.currentTimeMillis(); //时间
                        //构建天气信息
                        PushInfoDataToDeviceCmd.Weather weather = new PushInfoDataToDeviceCmd.Weather(province, city,
                                weatherCode, temperature,
                                humidity, windPower, windDirectionCode,
                                time
                        );
                        //执行同步天气信息功能并等待结果回调
                        watchManager.syncWeatherInfo(weather, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //天气同步成功
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //天气同步失败
                                //error - 错误信息
                            }
                        });

                        Hourly7DayWeather hourlyWeather = new Hourly7DayWeather();
                        hourlyWeather.addHourly(4, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(4, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(5, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(4, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(4, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(3, Hourly7DayWeather.WRITE_CODE_CLOUDY, 0, 50, 1005, 3, 20);
                        hourlyWeather.addHourly(0, Hourly7DayWeather.WRITE_CODE_SNOW, 0, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(-1, 5, Hourly7DayWeather.WRITE_CODE_SNOW, 0, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(0, 3, Hourly7DayWeather.WRITE_CODE_SNOW, 0, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(2, 5, Hourly7DayWeather.WRITE_CODE_CLOUDY, 1, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(2, 6, Hourly7DayWeather.WRITE_CODE_CLOUDY, 1, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(3, 5, Hourly7DayWeather.WRITE_CODE_SUNNY, 1, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(3, 5, Hourly7DayWeather.WRITE_CODE_SUNNY, 2, 50, 1005, 3, 20);
                        hourlyWeather.addDaily(3, 5, Hourly7DayWeather.WRITE_CODE_SUNNY, 1, 50, 1005, 3, 20);
                        WatchManager.getInstance().sendHourly7DayWeather(hourlyWeather, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {

                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd");
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKWeatherData_pack("ChongQing",
                                new HashMap<String, Object>(){{
                                    Calendar calendar = Calendar.getInstance();
                                    int week = calendar.get(Calendar.DAY_OF_WEEK) - 1;
                                    String date = simpleDateFormat.format(calendar.getTime());
                                    put("week", week);
                                    put("date", date);
                                    put("lowTem", 5);
                                    put("highTem", 25);
                                    put("code", 1);
                                }},
                                new HashMap<String, Object>(){{
                                    Calendar calendar = Calendar.getInstance();
                                    calendar.add(Calendar.DAY_OF_YEAR, 1);
                                    int week = calendar.get(Calendar.DAY_OF_WEEK) - 1;
                                    String date = simpleDateFormat.format(calendar.getTime());
                                    put("week", week);
                                    put("date", date);
                                    put("lowTem", 4);
                                    put("highTem", 20);
                                    put("code", 2);
                                }},
                                new HashMap<String, Object>(){{
                                    Calendar calendar = Calendar.getInstance();
                                    calendar.add(Calendar.DAY_OF_YEAR, 2);
                                    int week = calendar.get(Calendar.DAY_OF_WEEK) - 1;
                                    String date = simpleDateFormat.format(calendar.getTime());
                                    put("week", week);
                                    put("date", date);
                                    put("lowTem", 5);
                                    put("highTem", 25);
                                    put("code", 3);
                                }});
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.get_battery:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_getBatteryStatus_pack();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.rename_device_bt_name:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_renameDevice_pack("new name");
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.additional_text:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        showSetAdditionalTextDialog();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }

            case R.id.get_device_sn:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_getDeviceSN_pack();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }

            case R.id.syn_body_temperature_history:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        Calendar today = Calendar.getInstance();
                        today.set(Calendar.HOUR_OF_DAY, 0);
                        today.set(Calendar.MINUTE, 0);
                        today.set(Calendar.SECOND, 0);
                        today.set(Calendar.MILLISECOND, 0);
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_synBodyTemperature_pack(today);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        SyncTaskManager.getInstance().syncBodyTemperature();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.body_temperature_monitoring_conf:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        startActivity(new Intent(this, BodyTemperatureMonitoringActivity.class));
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.push_medicine_remind:
                if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                    startActivity(new Intent(this, MedicineRemindSettingActivity.class));
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }

            case R.id.push_menstrual_cycle:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_setMenstrualCycle(new Date(), 7, 28, 7, true, 0);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager.getInstance().setMenstrualCycle(new Date(), 7, 28, 7, true, 0, new OnWatchOpCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean aBoolean) {

                            }

                            @Override
                            public void onFailed(BaseError baseError) {

                            }
                        });
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.ect:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        startActivity(new Intent(this, EctActivity.class));
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.sync_ecg_history:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(6, "2020-01-01-00-00-00"));
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        SyncTaskManager.getInstance().syncEcg();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKGetECGData_pack());
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;

            case R.id.favoriteContacts:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        try {
                            KCTBluetoothManager.getInstance().favoriteContactsPush(
                                    unused -> Toast.makeText(MainActivity.this, "Success", Toast.LENGTH_SHORT).show(),
                                    throwable -> {
                                        throwable.printStackTrace();
                                        Toast.makeText(MainActivity.this, "Failure", Toast.LENGTH_SHORT).show();
                                    },
                                    new FavoriteContact("a", "10086"),
                                    new FavoriteContact("b", "10010"));
                        } catch (Throwable tr) {
                            tr.printStackTrace();
                            Toast.makeText(MainActivity.this, "Error", Toast.LENGTH_SHORT).show();
                        }
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        List<DeviceContacts> contacts = new ArrayList<>();
                        contacts.add(new DeviceContacts((short) 0, "张三", "13000000000"));
                        contacts.add(new DeviceContacts((short) 0, "李四", "13000000001"));
                        UpdateContactsTask task = new UpdateContactsTask(watchManager,this,contacts);
                        task.setListener(new SimpleTaskListener(){
                            @Override
                            public void onBegin() {
                                //开始传输
                            }

                            @Override
                            public void onError(int code, String msg) {
                                //异常
                            }

                            @Override
                            public void onFinish() {
                                //完成
                            }
                        });
                        task.start();
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.real_ecg:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        startActivity(new Intent(this, RealECGActivity.class));
                    } else {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                }
                break;
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
            if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendAppEcgState_pack(0));
            } else {
                KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKAppECGState_pack(0));
            }
        }

        EventBus.getDefault().unregister(this);
    }


//    private final IDFUProgressCallback mDfuProgressListener = new IDFUProgressCallback() {
//        @Override
//        public void onDeviceConnecting(String deviceAddress) {
//            Log.e(TAG,"onDeviceConnecting");
//        }
//
//        @Override
//        public void onDeviceConnected(String deviceAddress) {
//            Log.e(TAG,"onDeviceConnected");
//        }
//
//        @Override
//        public void onDfuProcessStarting(String deviceAddress) {
//            Log.e(TAG,"onDfuProcessStarting");
//        }
//
//        @Override
//        public void onDfuProcessStarted(String deviceAddress) {
//            Log.e(TAG,"onDfuProcessStarted");
//        }
//
//        @Override
//        public void onEnablingDfuMode(String deviceAddress) {
//            Log.e(TAG,"onEnablingDfuMode");
//        }
//
//        @Override
//        public void onProgressChanged(String deviceAddress, int percent, float speed, float avgSpeed, int currentPart, int partsTotal) {
//            textView_receive.setText("onProgressChanged = " + percent);
//            Log.e(TAG,"onProgressChanged = " + percent);
//            if(percent == 100){
//                KCTBluetoothService.isDFU = false;
//            }
//        }
//
//        @Override
//        public void onFirmwareValidating(String deviceAddress) {
//            Log.e(TAG,"onFirmwareValidating");
//        }
//
//        @Override
//        public void onDeviceDisconnecting(String deviceAddress) {
//            Log.e(TAG,"onDeviceDisconnecting");
//        }
//
//        @Override
//        public void onDeviceDisconnected(String deviceAddress) {
//            Log.e(TAG,"onDeviceDisconnected");
//        }
//
//        @Override
//        public void onDfuCompleted(String deviceAddress) {
//            Log.e(TAG,"onDfuCompleted");
//            KCTBluetoothService.isDFU = false;
//            textView_receive.setText("");
//        }
//
//        @Override
//        public void onDfuAborted(String deviceAddress) {
//            Log.e(TAG,"onDfuAborted");
//        }
//
//        @Override
//        public void onError(String deviceAddress, int error, int errorType, String message) {
//            Log.e(TAG,"onError");
//        }
//    };

    private void selectWeatherDataSet() {
        String[] items = new String[]{"basic", "contain current temperature", "contain geo address", "hourly"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setItems(items, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, final int which) {
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_synWeatherData_pack(
                            new HashMap<String, Object>() {{
                                put("lowTem", 5); // 最低气温
                                put("highTem", 25); // 最高气温
                                put("code", 1); // 天气现象 （0：晴，1：阴，2：雨，3：雪）
                                if (which > 0) {
                                    put("curTem", 22); // 当前气温
                                }
                                if (which == 2) {
                                    put("city", "重庆九龙坡"); // 地理地址
                                }
                                if (which == 3) { // 逐小时数据
                                    put("hourly", new ArrayList<HashMap<String, Object>>() {{
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 6);
                                            put("code", 1); // 阴
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 7);
                                            put("code", 0); // 晴
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 8);
                                            put("code", 1); // 阴
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 9);
                                            put("code", 2); // 雨
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 10);
                                            put("code", 3); // 雪
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 11);
                                            put("code", 4); // 雾
                                        }});
                                        add(new HashMap<String, Object>(){{
                                            put("tem", 12);
                                            put("code", 5); // 云
                                        }});
                                    }});
                                }
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", 4);
                                put("highTem", 20);
                                put("code", 2);
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", -3);
                                put("highTem", -2);
                                put("code", 3);
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", -3);
                                put("highTem", -2);
                                put("code", 3);
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", -2);
                                put("highTem", -2);
                                put("code", 3);
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", -1);
                                put("highTem", -2);
                                put("code", 3);
                            }},
                            new HashMap<String, Object>() {{
                                put("lowTem", -0);
                                put("highTem", -2);
                                put("code", 3);
                            }}
                    );
                    if (pack != null) {
                        textView_send.setText(Arrays.toString(pack));
                        textView_receive.setText("");
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                }
                dialogInterface.dismiss();
            }
        });
        builder.setCancelable(true).show();
    }

    private void showSetAdditionalTextDialog() {
        final EditText editText = new EditText(this);
        editText.setHint("Input Phone Name");
        int pix8 = getResources().getDimensionPixelSize(R.dimen.dimen_8dp);
        int pix16 = getResources().getDimensionPixelSize(R.dimen.dimen_16dp);

        final AlertDialog alertDialog = new AlertDialog.Builder(this)
                .setTitle("set phone name to watch")
                .setView(editText, pix16, pix8, pix16, pix8)
                .setCancelable(false)
                .setPositiveButton(android.R.string.ok, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        alertDialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(final DialogInterface dialog) {
                final Button positiveButton = alertDialog.getButton(AlertDialog.BUTTON_POSITIVE);
                if (positiveButton != null) {
                    positiveButton.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            String text = editText.getText().toString();
                            if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                                if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_setAdditionalText_pack(1, text);
                                    textView_send.setText(Arrays.toString(pack));
                                    textView_receive.setText("");
                                    KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                                    dialog.dismiss();
                                } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK || KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK_SPP) {
                                    Toast.makeText(MainActivity.this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                                }
                            } else {
                                Toast.makeText(MainActivity.this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
                            }
                        }
                    });
                    positiveButton.setEnabled(false);
                    editText.addTextChangedListener(new TextWatcher() {
                        @Override
                        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                        }

                        @Override
                        public void onTextChanged(CharSequence s, int start, int before, int count) {
                        }

                        @Override
                        public void afterTextChanged(Editable s) {
                            positiveButton.setEnabled(s.length() > 0);
                        }
                    });
                }
            }
        });
        alertDialog.show();
    }
}
