package com.kct.bluetooth_demo;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TimePicker;
import android.widget.Toast;

import com.cqkct.jl.WatchManager;
import com.jieli.jl_rcsp.constant.AttrAndFunCode;
import com.jieli.jl_rcsp.impl.HealthOpImpl;
import com.jieli.jl_rcsp.interfaces.OnOperationCallback;
import com.jieli.jl_rcsp.model.base.BaseError;
import com.jieli.jl_rcsp.model.device.health.HealthSettingInfo;
import com.jieli.jl_rcsp.model.device.health.SedentaryReminder;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;

import java.util.HashMap;

public class LongSitActivity extends AppCompatActivity {

    TimePicker startTimePicker, endTimePicker;
    CheckBox repeatSunCheckBox, repeatMonCheckBox, repeatTueCheckBox, repeatWedCheckBox, repeatThuCheckBox, repeatFriCheckBox, repeatSatCheckBox;
    EditText intervalEditText;
    EditText thresholdEditText;
    CheckBox enableCheckBox;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_long_sit);

        startTimePicker = findViewById(R.id.start_time);
        endTimePicker = findViewById(R.id.end_time);
        repeatSunCheckBox = findViewById(R.id.repeat_sun);
        repeatMonCheckBox = findViewById(R.id.repeat_mon);
        repeatTueCheckBox = findViewById(R.id.repeat_tue);
        repeatWedCheckBox = findViewById(R.id.repeat_wed);
        repeatThuCheckBox = findViewById(R.id.repeat_thu);
        repeatFriCheckBox = findViewById(R.id.repeat_fri);
        repeatSatCheckBox = findViewById(R.id.repeat_sat);
        intervalEditText = findViewById(R.id.interval);
        thresholdEditText = findViewById(R.id.threshold);
        enableCheckBox = findViewById(R.id.enable);
        setup = findViewById(R.id.setup);

        startTimePicker.setIs24HourView(true);
        startTimePicker.setCurrentHour(7);
        startTimePicker.setCurrentMinute(0);
        endTimePicker.setIs24HourView(true);
        endTimePicker.setCurrentHour(22);
        endTimePicker.setCurrentMinute(0);

        intervalEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void afterTextChanged(Editable editable) {
                setup.setEnabled(editable.length() != 0 && thresholdEditText.getText().length() != 0);
            }
        });

        thresholdEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }

            @Override
            public void afterTextChanged(Editable s) {
                setup.setEnabled(s.length() != 0 && intervalEditText.getText().length() != 0);
            }
        });
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        HashMap<String, Object> longSitMap = new HashMap<>();
                        longSitMap.put("enable", enableCheckBox.isChecked());
                        longSitMap.put("start", startTimePicker.getCurrentHour());
                        longSitMap.put("end", endTimePicker.getCurrentHour());
                        longSitMap.put("time", Integer.valueOf(intervalEditText.getText().toString()));
                        longSitMap.put("threshold", Integer.valueOf(thresholdEditText.getText().toString()));

                        CheckBox[] repeatCheckBoxs = new CheckBox[]{repeatMonCheckBox, repeatTueCheckBox, repeatWedCheckBox, repeatThuCheckBox, repeatFriCheckBox, repeatSatCheckBox, repeatSunCheckBox};
                        String repeat = "";
                        for (CheckBox checkBox : repeatCheckBoxs) {
                            repeat += checkBox.isChecked() ? "1" : "0";
                        }

                        longSitMap.put("repeat", repeat);

                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_setSedentary_pack(longSitMap);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        //初始化健康功能实现
                        HealthOpImpl healthOp = new HealthOpImpl(watchManager);
                        //获取缓存的设置状态，使用缓存状态需要先主动获取状态，避免状态不一致，sdk不会自动获取设备的设置状态
//                        healthOp.readHealthSettings(healthOp.getConnectedDevice(), 0x01 << AttrAndFunCode.HEALTH_SETTING_TYPE_SEDENTARY_REMINDER, new OnOperationCallback<Boolean>() {
//                            @Override
//                            public void onSuccess(Boolean aBoolean) {
//                                HealthSettingInfo healthSettingInfo = watchManager.getDeviceInfo().getHealthSettingInfo();
//                                SedentaryReminder sedentaryReminder = healthSettingInfo.getSedentaryReminder();
//                                //进行修改操作
//                            }
//                            @Override
//                            public void onFailed(BaseError baseError) {
//                            }
//                        });
                        SedentaryReminder sedentaryReminder = new SedentaryReminder(null);
                        sedentaryReminder.setStartHour(startTimePicker.getCurrentHour().byteValue());
                        sedentaryReminder.setStartMin(startTimePicker.getCurrentMinute().byteValue());
                        sedentaryReminder.setEndHour(endTimePicker.getCurrentHour().byteValue());
                        sedentaryReminder.setEndMin(endTimePicker.getCurrentMinute().byteValue());
                        sedentaryReminder.setStatus((byte) (enableCheckBox.isChecked() ? 1 : 0));
                        sedentaryReminder.setMode((byte) 1);
                        //执行配置健康设置信息功能并等待结果回调
                        healthOp.configHealthSettings(healthOp.getConnectedDevice(), sedentaryReminder, new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //成功回调
                                //修改成功后，可以重新读取健康设置信息
                                //int mask = 1 << sedentaryReminder.toAttr().getType();
                                //healthOp.readHealthSettings(healthOp.getConnectedDevice(), mask, null);
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //失败回调
                                //error - 错误信息
                            }
                        });

                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    }
                    if (pack != null) {
                        KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    }
                } else {
                    Toast.makeText(this, R.string.device_not_connect, Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }
}
