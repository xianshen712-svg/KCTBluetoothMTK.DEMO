package com.kct.bluetooth_demo;

import android.os.Bundle;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.lifecycle.Lifecycle;

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;
import com.lien.watchalgorithm.ecg.EcgTest;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.text.SimpleDateFormat;
import java.util.Date;

public class RealECGActivity extends AppCompatActivity {
    private static final String TAG = RealECGActivity.class.getSimpleName();

    SimpleDateFormat simpleDateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    AppCompatTextView timeView;
    RealECGWaveView ecgWaveView;
    AppCompatTextView avgHeartView;
    AppCompatTextView detectionResultView;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_real_ecg);

        timeView = findViewById(R.id.time);
        ecgWaveView = findViewById(R.id.ecg_view);
        avgHeartView = findViewById(R.id.avg_heart_rate);
        detectionResultView = findViewById(R.id.detection_result);

        EventBus.getDefault().register(this);

        // 从设备同步
        // 这个命令发送后，等待 KCTBluetoothService 里面 0x01110B00，完成后会发送 MessageEvent.RealECGFileData 的EventBus事件。
        KCTBluetoothManager.getInstance().sendCommand_a2d(BLEBluetoothManager.BLE_COMMAND_a2d_synData_pack(6, "2020-01-01-00-00-00"));
    }

    @Subscribe(threadMode = ThreadMode.MAIN, sticky = true)
    public void onRealECGFileData(MessageEvent.RealECGFileData ev) {
        timeView.setText(simpleDateFormat.format(new Date(ev.timestampSeconds * 1000L)));
        ecgWaveView.onStreamData(ev.ecgFileData, 0);
        avgHeartView.setText(String.valueOf(ev.hartRate));
        EcgTest.getInstance(this).analysisHeartRate(ev.ecgFileData, data -> {
            Log.i(TAG, "analysis result: " + data);
            runOnUiThread(() -> {
                if (getLifecycle().getCurrentState().isAtLeast(Lifecycle.State.CREATED)) {
                    detectionResultView.setText(data);
                }
            });

        });
    }
}
