package com.kct.bluetooth_demo;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.Body;
import retrofit2.http.POST;

public class EctActivity extends AppCompatActivity {
    private static final String TAG = "EctActivity";
    // 后端接口基础地址（需替换为实际地址）
    private static final String BASE_URL = "https://your-server-domain.com/";

    TextView ectStatus;
    TextView heartRateStatus;
    TextView logView;
    EditText editText;
    Button send, cancel;
    private ApiService apiService;

    // 后端数据上传实体类
    public static class DeviceData {
        public String deviceId; // 蓝牙设备ID
        public String type;     // 数据类型：sos/cancel_sos/heart_rate
        public String content;  // 内容（SOS文本/心率值）
        public long timestamp;  // 时间戳

        public DeviceData(String deviceId, String type, String content, long timestamp) {
            this.deviceId = deviceId;
            this.type = type;
            this.content = content;
            this.timestamp = timestamp;
        }
    }

    // Retrofit接口定义
    public interface ApiService {
        @POST("api/device/upload") // 后端上传接口路径
        Call<BaseResponse> uploadDeviceData(@Body DeviceData data);
    }

    // 后端响应基类
    public static class BaseResponse {
        public int code;
        public String msg;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ect);

        // 初始化UI控件
        TextView title = findViewById(R.id.title);
        title.setText("ECT");
        ectStatus = findViewById(R.id.ect_status);
        heartRateStatus = findViewById(R.id.heart_rate_status);
        logView = findViewById(R.id.log_view);
        editText = findViewById(R.id.ect_message);
        send = findViewById(R.id.send_ect_message);
        cancel = findViewById(R.id.cancel_ect);

        // 输入框监听：为空时禁用发送按钮
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence charSequence, int i, int i1, int i2) {}

            @Override
            public void onTextChanged(CharSequence charSequence, int i, int i1, int i2) {}

            @Override
            public void afterTextChanged(Editable editable) {
                send.setEnabled(editable.length() != 0);
            }
        });

        // 初始化Retrofit（对接后端）
        initRetrofit();

        // 注册EventBus（监听SOS/心率事件）
        EventBus.getDefault().register(this);

        // 校验蓝牙连接状态
        checkBluetoothConnectState();
    }

    /**
     * 初始化Retrofit网络请求
     */
    private void initRetrofit() {
        // 日志拦截器（调试用）
        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(message -> {
            Log.d(TAG, "Http Log: " + message);
            appendLog("Http Log: " + message);
        });
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        OkHttpClient client = new OkHttpClient.Builder()
                .addInterceptor(logging)
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.SECONDS)
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        apiService = retrofit.create(ApiService.class);
    }

    /**
     * 校验蓝牙连接状态
     */
    private void checkBluetoothConnectState() {
        if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
            String tip = getString(R.string.device_not_connect);
            Toast.makeText(this, tip, Toast.LENGTH_SHORT).show();
            appendLog(tip);
        } else {
            appendLog("蓝牙设备已连接，设备ID：" + KCTBluetoothManager.getInstance().getBtAddress());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        EventBus.getDefault().unregister(this);
    }

    /**
     * 监听SOS状态事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onSOS(Event.SOS ev) {
        long timestamp = System.currentTimeMillis();
        String status = ev.canceled ? "canceled" : "calling";
        String content = ev.canceled ? "SOS已取消" : editText.getText().toString();
        // 更新UI
        ectStatus.setText(status + " " + timestamp);
        appendLog("SOS状态变更：" + status + "，时间戳：" + timestamp);

        // 上传SOS数据到后端
        uploadDataToServer(
                KCTBluetoothManager.getInstance().getBtAddress(),
                ev.canceled ? "cancel_sos" : "sos",
                content,
                timestamp
        );
    }

    /**
     * 监听心率数据事件（需与蓝牙SDK的心率事件匹配）
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onHeartRate(Event.HeartRate ev) {
        // 假设Event.HeartRate包含心率值属性：ev.getHeartRate()
        int heartRate = ev.getHeartRate();
        long timestamp = System.currentTimeMillis();
        // 更新UI
        heartRateStatus.setText(String.format(Locale.ENGLISH, "Heart Rate: %d bpm", heartRate));
        appendLog("心率数据更新：" + heartRate + " bpm，时间戳：" + timestamp);

        // 上传心率数据到后端
        uploadDataToServer(
                KCTBluetoothManager.getInstance().getBtAddress(),
                "heart_rate",
                String.valueOf(heartRate),
                timestamp
        );
    }

    /**
     * 点击事件：发送ECT消息/取消ECT
     */
    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.send_ect_message:
                if (checkBluetoothConnectStateAndTip()) {
                    // 打包并发送ECT附加文本指令
                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_setAdditionalText_pack(2, editText.getText().toString());
                    KCTBluetoothManager.getInstance().sendCommand_a2d(pack);
                    appendLog("发送ECT附加文本：" + editText.getText().toString());
                }
                break;
            case R.id.cancel_ect:
                if (checkBluetoothConnectStateAndTip()) {
                    // 打包并发送取消SOS指令
                    byte[] pack = BLEBluetoothManager.BLE_COMMAND_a2d_cancelSOS();
                    KCTBluetoothManager.getInstance().sendCommand_a2d(pack, false);
                    appendLog("发送取消SOS指令");
                }
                break;
        }
    }

    /**
     * 校验蓝牙连接状态并提示
     */
    private boolean checkBluetoothConnectStateAndTip() {
        if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
            Toast.makeText(this, R.string.device_not_connect, Toast.LENGTH_SHORT).show();
            return false;
        }
        return true;
    }

    /**
     * 上传数据到后端服务器
     */
    private void uploadDataToServer(String deviceId, String type, String content, long timestamp) {
        if (apiService == null) {
            appendLog("Retrofit未初始化，跳过数据上传");
            return;
        }
        DeviceData data = new DeviceData(deviceId, type, content, timestamp);
        apiService.uploadDeviceData(data).enqueue(new Callback<BaseResponse>() {
            @Override
            public void onResponse(Call<BaseResponse> call, Response<BaseResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    appendLog("数据上传成功：" + response.body().msg);
                } else {
                    appendLog("数据上传失败：响应异常，code=" + response.code());
                }
            }

            @Override
            public void onFailure(Call<BaseResponse> call, Throwable t) {
                appendLog("数据上传失败：" + t.getMessage());
                Log.e(TAG, "uploadDataToServer error", t);
            }
        });
    }

    /**
     * 追加日志到UI
     */
    private void appendLog(String log) {
        runOnUiThread(() -> {
            String currentLog = logView.getText().toString();
            logView.setText(currentLog + "\n" + log);
        });
    }
}