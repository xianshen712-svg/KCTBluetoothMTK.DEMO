package com.kct.bluetooth_demo;

import android.app.ProgressDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.bluetooth.callback.PushFlashDataCallback;
import com.kct.bluetooth.conn.PushFlashDataController;
import com.kct.command.BLEBluetoothManager;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.List;

public class PushAGPSDataActivity extends AppCompatActivity {
    private static final String TAG = PushAGPSDataActivity.class.getSimpleName();

    private static final int FILE_SELECT_CODE_FOR_AGPS = 1;

    private static final int FLASH_DATA_TYPE = 0; // AGPS type is 0

    private Toast mToast;

    TextView messageTextView;
    Button get_agps_data_version;
    Button write_agps_data;

    private byte[] flash_data;
    private int current_flash_version;
    private PushFlashDataController mPushFlashDataController;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agps);

        messageTextView = findViewById(R.id.message);
        get_agps_data_version = findViewById(R.id.get_agps_data_version);
        write_agps_data = findViewById(R.id.write_agps_data);

        EventBus.getDefault().register(this);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case FILE_SELECT_CODE_FOR_AGPS:
                if (resultCode == RESULT_OK) {
                    // read selected file
                    InputStream inputStream = null;
                    try {
                        Uri selectedFileUri = data.getData();
                        Log.i(TAG, "selectedFileUri: " + selectedFileUri);
                        if (selectedFileUri == null) {
                            showMessage("no file select");
                            return;
                        }
                        ParcelFileDescriptor parcelFileDescriptor = getContentResolver().openFileDescriptor(selectedFileUri, "r");
                        if (parcelFileDescriptor == null) {
                            showMessage("cannot open selected file (" + selectedFileUri + ")");
                            return;
                        }
                        long fileSize = parcelFileDescriptor.getStatSize();
                        if (fileSize > 1024 * 1024 * 2 /* 2M */) {
                            showMessage("file too big!");
                            return;
                        }
                        inputStream = new ParcelFileDescriptor.AutoCloseInputStream(parcelFileDescriptor);

                        byte[] buf = new byte[(int) fileSize];
                        int n, total = 0;
                        while ((n = inputStream.read(buf, total, buf.length - total)) > 0) {
                            total += n;
                        }

                        flash_data = buf;

                        onAGPSDataReady();
                    } catch (Exception e) {
                        Log.e(TAG, "select AGPS file error", e);
                        showMessage("select AGPS file error: " + e.getMessage());
                        return;
                    } finally {
                        if (inputStream != null) {
                            try {
                                inputStream.close();
                            } catch (IOException e) {
                                e.printStackTrace();
                            }
                        }
                    }
                }
                break;
        }
    }

    @Override
    protected void onDestroy() {
        if (mPushFlashDataController != null) {
            mPushFlashDataController.cancel();
        }
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.get_agps_data_version:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    // APP 可以通过 FLASH 数据的版本号，做一些逻辑，来减少写入数据的次数。
                    // 比如已经将最新的AGPS数据写入了设备（假设这次的AGPS数据的版本号是1），过了一段时间又触发到了AGPS数据更新的流程，但实际并没有新的AGPS数据（AGPS数据的版本号依然是1），
                    // 我们可以通过这个接口获取当前设备上AGPS数据的版本，如果版本号是1，就不必再传输AGPS数据了。

                    byte[] cmdData = BLEBluetoothManager.BLE_COMMAND_a2d_inquireFlashCommand_pack(FLASH_DATA_TYPE);
                    KCTBluetoothManager.getInstance().sendCommand_a2d(cmdData);
                }
                break;
            case R.id.write_agps_data:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    // 先准备好 AGPS 数据。(KCTBluetoothManager.getAGPS_data())
                    // 然后使用 KCTBluetoothManager.getInstance().sendFlashData 开始传输AGPS数据

                    String[] items = new String[]{"select file", "download"};
                    AlertDialog.Builder builder = new AlertDialog.Builder(this);
                    builder.setItems(items, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialogInterface, final int which) {
                            if (which == 0) {
                                selectFile();
                            } else {
                                downloadFile();
                            }
                            dialogInterface.dismiss();
                        }
                    });
                    builder.setCancelable(true).show();
                }
                break;

            case R.id.clear_message:
                messageTextView.setText("");
                break;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onConnectionState(MessageEvent ev) {
        switch (ev.getMessage()) {
            case MessageEvent.CONNECT_STATE:
                if ((int) ev.getObject() == KCTBluetoothManager.STATE_CONNECT_FAIL) {
                    get_agps_data_version.setEnabled(false);
                    write_agps_data.setEnabled(false);
                }
                break;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onFlashCommandInquireDataVersionResponse(Event.FlashCommand.InquireDataVersionResponse ev) {
        if (ev.dataType == FLASH_DATA_TYPE) {
            current_flash_version = ev.version;
            showMessage("AGPS data version: " + current_flash_version);
            write_agps_data.setEnabled(true);
        }
    }


    private void selectFile() {
        // 先选择 AGPS 文件
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        PackageManager packageManager = getPackageManager();
        List<ResolveInfo> activities = packageManager.queryIntentActivities(intent, 0);
        boolean isIntentSafe = activities.size() > 0;
        if (isIntentSafe) {
            startActivityForResult(intent, FILE_SELECT_CODE_FOR_AGPS);
        } else {
            toast("install a file manager app first");
        }
    }

    private void downloadFile() {
        new DownloadAGPSDataAsyncTask(this).execute();
    }


    private void showMessage(final CharSequence text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                messageTextView.append(text);
                messageTextView.append("\n");
            }
        });
    }

    private void onAGPSDataReady() {
        // 开始推送flash数据
        try {
            mPushFlashDataController = KCTBluetoothManager.getInstance().pushFlashData(FLASH_DATA_TYPE, current_flash_version + 1, flash_data, new PushFlashDataCallback() {
                private long mOriginSize;
                private long mPushSize;
                ////////////////////////////////////
                // 计算传输速率用
                long sentSizePerSec;
                long totalSentSize;
                long startSendTime;
                long lastPercentShowTime;
                ////////////////////////////////////

                @Override
                public void onPrePush(PushFlashDataController pushFlashDataController, long originSize, long pushSize) {
                    startSendTime = SystemClock.elapsedRealtime(); // 计算传输速度有用到
                    mOriginSize = originSize;
                    mPushSize = pushSize;
                }

                @Override
                public void onProgress(PushFlashDataController controller, int packTotal, int packCurrent, long sizeTotal, long sizeSent) {
                    long now = SystemClock.elapsedRealtime();
                    sentSizePerSec += sizeSent - totalSentSize;
                    totalSentSize = sizeSent;
                    long diffTime = now - lastPercentShowTime;
                    if (diffTime >= 1000) {
                        float speed = sentSizePerSec * 1.0f / (diffTime / 1000.0f);
                        float avgSpeed = totalSentSize * 1.0f / ((now - startSendTime) / 1000.0f);
                        showMessage(String.format("total %d, sent %d. sped %.02f, avg %.02f", packTotal, packCurrent, speed, avgSpeed));
                        lastPercentShowTime = now;
                        sentSizePerSec = 0;
                    }
                }

                @Override
                public void onCancelled(PushFlashDataController controller) {
                    mPushFlashDataController = null;
                }

                @Override
                public void onSuccess(PushFlashDataController controller) {
                    mPushFlashDataController = null;
                    float elapsedTime = (SystemClock.elapsedRealtime() - startSendTime) / 1000f;
                    showMessage("FLASH发送: 完成");
                    showMessage("AGPS 写入完成");
                    showMessage(String.format("实际: 用时 %.02f 秒，传输了 %d 字节，平均速率: %.02f", elapsedTime, mPushSize, mPushSize / elapsedTime));
                    showMessage(String.format("效果: 用时 %.02f 秒，传输了 %d 字节，平均速率: %.02f", elapsedTime, mOriginSize, mOriginSize / elapsedTime));
                }

                @Override
                public void onError(PushFlashDataController controller, Throwable throwable) {
                    mPushFlashDataController = null;
                    showMessage("FLASH发送: 失败 " + throwable.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "pushFlashData error", e);
            showMessage("推送FLASH数据: 失败 " + e.getMessage());
        }
    }

    private static class DownloadAGPSDataAsyncTask extends AsyncTask<Void, Void, Object[]> {
        private WeakReference<PushAGPSDataActivity> mA;

        DownloadAGPSDataAsyncTask(PushAGPSDataActivity a) {
            mA = new WeakReference<>(a);
        }

        @Override
        protected void onPreExecute() {
            PushAGPSDataActivity a = mA.get();
            if (a == null) {
                return;
            }
            a.showMessage("AGPS data downloading...");
            a.showProgressDialog("AGPS data downloading...");
        }

        /**
         * @param voids
         * @return { success, error_message }
         */
        @Override
        protected Object[] doInBackground(Void... voids) {
            PushAGPSDataActivity a = mA.get();
            if (a == null) {
                return new Object[]{false, ""};
            }

            try {
                // download
                a.flash_data = KCTBluetoothManager.getInstance().getAGPS_data();
                return new Object[]{true, ""};
            } catch (Exception e) {
                Log.w(TAG, "KCTBluetoothManager.getInstance().getAGPS_data()", e);
                return new Object[]{false, e.getMessage()};
            }
        }

        @Override
        protected void onPostExecute(Object[] downloadResult) {
            PushAGPSDataActivity a = mA.get();
            if (a == null) {
                return;
            }
            a.dismissProgressDialog();

            if ((boolean) downloadResult[0]) {
                if (a.flash_data == null) {
                    a.showMessage("this device NO GPS chip?");
                } else {
                    a.showMessage("AGPS data download success");
                    // switch device to DUF mode to upgrade
                    a.onAGPSDataReady();
                }
            } else {
                a.showMessage("AGPS data download failure: " + downloadResult[1]);
            }
        }
    }

    private void toast(CharSequence text) {
        if (mToast == null) {
            mToast = Toast.makeText(this, text, Toast.LENGTH_SHORT);
        } else {
            mToast.setText(text);
        }
        mToast.show();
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

    private synchronized void dismissProgressDialog() {
        if (null != progressDialog && progressDialog.isShowing()) {
            progressDialog.dismiss();
        }
    }
}
