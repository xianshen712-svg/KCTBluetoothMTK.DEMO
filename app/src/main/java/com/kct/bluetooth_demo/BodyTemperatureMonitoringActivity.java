package com.kct.bluetooth_demo;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Locale;

public class BodyTemperatureMonitoringActivity extends AppCompatActivity {

    TimePicker startTimePicker, endTimePicker;
    EditText intervalEditText;
    CheckBox enableCheckBox;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_heart_rate_monitoring);

        TextView title = findViewById(R.id.title);
        title.setText("Body Temperature Monitoring");
        startTimePicker = findViewById(R.id.start_time);
        endTimePicker = findViewById(R.id.end_time);
        intervalEditText = findViewById(R.id.interval);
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
                byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_getBodyTemperatureMonitoringConf_pack();
                KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                // wait BodyTemperatureMonitoringConf event
            } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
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
    public void onBodyTemperatureMonitoringConf(Event.BodyTemperatureMonitoringConf ev) {
        if (ev.supported) {
            enableCheckBox.setChecked(ev.enable);
            startTimePicker.setCurrentHour(ev.startHour);
            startTimePicker.setCurrentMinute(ev.startMinute);
            endTimePicker.setCurrentHour(ev.endHour);
            endTimePicker.setCurrentMinute(ev.endMinute);
            intervalEditText.setText(String.format(Locale.getDefault(), "%d", ev.interval));
        } else {
            Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
        }
        startTimePicker.setEnabled(ev.supported);
        endTimePicker.setEnabled(ev.supported);
        intervalEditText.setEnabled(ev.supported);
        enableCheckBox.setEnabled(ev.supported);
        setup.setEnabled(ev.supported);
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        boolean enable = enableCheckBox.isChecked();
                        int startHour = startTimePicker.getCurrentHour();
                        int startMin = startTimePicker.getCurrentMinute();
                        int endHour = endTimePicker.getCurrentHour();
                        int endMin = endTimePicker.getCurrentMinute();
                        int interval = Integer.parseInt(intervalEditText.getText().toString());
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_setBodyTemperatureMonitoringConf_pack(enable, startHour, startMin, endHour, endMin, interval);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                        Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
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
