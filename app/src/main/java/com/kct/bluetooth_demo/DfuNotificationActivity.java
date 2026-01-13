package com.kct.bluetooth_demo;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

public class DfuNotificationActivity extends AppCompatActivity {
    private static final String TAG = DfuNotificationActivity.class.getSimpleName();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dfu);

        findViewById(R.id.device_version_label).setVisibility(View.GONE);
        findViewById(R.id.device_current_version).setVisibility(View.GONE);
        findViewById(R.id.server_version_label).setVisibility(View.GONE);
        findViewById(R.id.server_version).setVisibility(View.GONE);
        findViewById(R.id.upgrade).setVisibility(View.GONE);
        findViewById(R.id.select_file_to_upgrade).setVisibility(View.GONE);
        TextView statusView = findViewById(R.id.status_message);
        TextView percentView = findViewById(R.id.percent);
        ProgressBar progressBar = findViewById(R.id.firmware_progressbar);

        Intent intent = getIntent();
        String address = intent.getStringExtra(DfuService.EXTRA_DEVICE_ADDRESS);
        String name = intent.getStringExtra(DfuService.EXTRA_DEVICE_NAME);
        int progress = intent.getIntExtra(DfuService.EXTRA_PROGRESS, 0);
        Log.i(TAG, "intent: address=" + address + " name=" + name + " progress=" + progress);

        String statusStr = "";
        int percent = 0;
        switch (progress) {
            case DfuService.PROGRESS_CONNECTING:
                statusStr = "Connecting...";
                break;
            case DfuService.PROGRESS_STARTING:
                statusStr = "Starting DFU...";
                break;
            case DfuService.PROGRESS_ENABLING_DFU_MODE:
                statusStr = "Starting bootloader...";
                break;
            case DfuService.PROGRESS_VALIDATING:
                statusStr = "Validating...";
                break;
            case DfuService.PROGRESS_DISCONNECTING:
                statusStr = "Disconnecting...";
                break;
            case DfuService.PROGRESS_COMPLETED:
                statusStr = "Done";
                break;
            case DfuService.PROGRESS_ABORTED:
                statusStr = "Aborted";
                break;
            case DfuService.PROGRESS_DFU_MODE_ADDRESS:
                break;
            default:
                // progress is in percents
                statusStr = "Uploading...";
                percent = progress;
                break;
        }

        statusView.setText(statusStr);
        percentView.setText(percent + "%");
        progressBar.setProgress(percent);
    }
}
