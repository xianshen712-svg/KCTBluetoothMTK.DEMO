package com.kct.bluetooth_demo;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TimePicker;
import android.widget.Toast;

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.bluetooth.bean.MedicineRemindItem;
import com.kct.bluetooth.callback.PushFlashDataCallback;
import com.kct.bluetooth.conn.PushFlashDataController;

import java.util.Calendar;
import java.util.Date;
import java.util.concurrent.TimeoutException;

public class MedicineRemindSettingActivity extends AppCompatActivity {

    EditText medicine1, medicine2;
    TimePicker startTimePicker;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_medicine_remind);

        medicine1 = findViewById(R.id.medicine_1);
        medicine2 = findViewById(R.id.medicine_2);
        startTimePicker = findViewById(R.id.start_time);
        setup = findViewById(R.id.setup);
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
                    break;
                }
                if (KCTBluetoothManager.getInstance().getDeviceType() != KCTBluetoothManager.DEVICE_BLE) {
                    Toast.makeText(this, getString(R.string.device_not_support), Toast.LENGTH_SHORT).show();
                }
                try {
                    Calendar calendar = Calendar.getInstance();
                    calendar.set(Calendar.HOUR_OF_DAY, startTimePicker.getCurrentHour());
                    calendar.set(Calendar.MINUTE, startTimePicker.getCurrentMinute());
                    Date timePoint = calendar.getTime();
                    KCTBluetoothManager.getInstance().medicineRemindPush(
                            new Consumer<Void>() {
                                @Override
                                public void accept(Void aVoid) {
                                    Toast.makeText(MedicineRemindSettingActivity.this, "Success", Toast.LENGTH_SHORT).show();
                                }
                            },
                            new Consumer<Throwable>() {
                                @Override
                                public void accept(Throwable throwable) {
                                    throwable.printStackTrace();
                                    Toast.makeText(MedicineRemindSettingActivity.this, "Failure", Toast.LENGTH_SHORT).show();
                                }
                            },
                            new MedicineRemindItem(medicine1.getText().toString(), timePoint),
                            new MedicineRemindItem(medicine2.getText().toString(), timePoint));
                } catch (Throwable tr) {
                    tr.printStackTrace();
                    Toast.makeText(MedicineRemindSettingActivity.this, "Error", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }
}
