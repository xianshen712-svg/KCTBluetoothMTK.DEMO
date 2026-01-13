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

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.HashMap;
import java.util.Locale;

public class HeartRateMonitoringActivity extends AppCompatActivity {

    TimePicker startTimePicker, endTimePicker;
    EditText intervalEditText;
    CheckBox enableCheckBox;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heart_rate_monitoring);

        startTimePicker = (TimePicker) findViewById(R.id.start_time);
        endTimePicker = (TimePicker) findViewById(R.id.end_time);
        intervalEditText = (EditText) findViewById(R.id.interval);
        enableCheckBox = (CheckBox) findViewById(R.id.enable);
        setup = (Button) findViewById(R.id.setup);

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
                setup.setEnabled(editable.length() != 0);
            }
        });

        startTimePicker.setEnabled(false);
        endTimePicker.setEnabled(false);
        intervalEditText.setEnabled(false);
        enableCheckBox.setEnabled(false);
        setup.setEnabled(false);

        EventBus.getDefault().register(this);

        if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
            if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_getBraceletSet_pack();
                KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                // wait BraceletSettings event
            } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                startTimePicker.setEnabled(true);
                endTimePicker.setEnabled(true);
                intervalEditText.setEnabled(true);
                enableCheckBox.setEnabled(true);
                setup.setEnabled(true);
            }
        } else {
            Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onBraceletSettings(Event.BraceletSettings ev) {
        if (ev.heartRateMonitoring != null) {
            boolean enable = (boolean) ev.heartRateMonitoring.get("enable");
            int startHour = (int) ev.heartRateMonitoring.get("startHour");
            int startMin = (int) ev.heartRateMonitoring.get("startMin");
            int endHour = (int) ev.heartRateMonitoring.get("endHour");
            int endMin = (int) ev.heartRateMonitoring.get("endMin");
            int interval = (int) ev.heartRateMonitoring.get("interval");
            enableCheckBox.setChecked(enable);
            startTimePicker.setCurrentHour(startHour);
            startTimePicker.setCurrentMinute(startMin);
            endTimePicker.setCurrentHour(endHour);
            endTimePicker.setCurrentMinute(endMin);
            intervalEditText.setText(String.format(Locale.getDefault(), "%d", interval));
        }
        startTimePicker.setEnabled(true);
        endTimePicker.setEnabled(true);
        intervalEditText.setEnabled(true);
        enableCheckBox.setEnabled(true);
        setup.setEnabled(true);
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        HashMap<String,Object> autoHeartMap = new HashMap<>();
                        autoHeartMap.put("enable", enableCheckBox.isChecked());
                        autoHeartMap.put("startHour", startTimePicker.getCurrentHour());
                        autoHeartMap.put("startMin", startTimePicker.getCurrentMinute());
                        autoHeartMap.put("endHour", endTimePicker.getCurrentHour());
                        autoHeartMap.put("endMin", endTimePicker.getCurrentMinute());
                        autoHeartMap.put("interval", Integer.valueOf(intervalEditText.getText().toString()));
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_setAutoHeartData_pack(autoHeartMap);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        Toast.makeText(this,getString(R.string.device_not_support),Toast.LENGTH_SHORT).show();
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKAutoHeart_pack(enableCheckBox.isChecked(),
                                startTimePicker.getCurrentHour(), startTimePicker.getCurrentMinute(),
                                endTimePicker.getCurrentHour(), endTimePicker.getCurrentMinute(),
                                Integer.valueOf(intervalEditText.getText().toString()));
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
