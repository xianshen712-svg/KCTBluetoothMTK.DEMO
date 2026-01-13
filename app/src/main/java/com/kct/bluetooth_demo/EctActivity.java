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
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.Locale;

public class EctActivity extends AppCompatActivity {

    TextView ectStatus;
    EditText editText;
    Button send, cancel;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ect);

        TextView title = findViewById(R.id.title);
        title.setText("ECT");
        ectStatus = findViewById(R.id.ect_status);
        editText = findViewById(R.id.ect_message);
        send = findViewById(R.id.send_ect_message);
        cancel = findViewById(R.id.cancel_ect);



        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {

            }

            @Override
            public void afterTextChanged(Editable editable) {
                send.setEnabled(editable.length() != 0);
            }
        });


        EventBus.getDefault().register(this);

        if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
            Toast.makeText(this, getString(R.string.device_not_connect), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onSOS(Event.SOS ev) {
        if (ev.canceled) {
            ectStatus.setText("canceled " + System.currentTimeMillis());
        } else {
            ectStatus.setText("calling " + System.currentTimeMillis());
        }
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.send_ect_message:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_setAdditionalText_pack(2, editText.getText().toString());
                    KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                } else {
                    Toast.makeText(this, R.string.device_not_connect, Toast.LENGTH_SHORT).show();
                }
                break;
            case R.id.cancel_ect:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_cancelSOS();
                    KCTBluetoothManager.getInstance().sendCommand_a2d(pack, false);
                } else {
                    Toast.makeText(this, R.string.device_not_connect, Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }
}
