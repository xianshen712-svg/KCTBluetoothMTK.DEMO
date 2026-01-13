package com.kct.bluetooth_demo;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.RadioButton;
import android.widget.Toast;

import com.cqkct.jl.WatchManager;
import com.jieli.jl_rcsp.constant.AttrAndFunCode;
import com.jieli.jl_rcsp.impl.HealthOpImpl;
import com.jieli.jl_rcsp.interfaces.OnOperationCallback;
import com.jieli.jl_rcsp.model.base.BaseError;
import com.jieli.jl_rcsp.model.device.health.HealthSettingInfo;
import com.jieli.jl_rcsp.model.device.health.LiftWristDetection;
import com.kct.bluetooth.KCTBluetoothManager;
import com.kct.command.BLEBluetoothManager;

public class GestureActivity extends AppCompatActivity {

    RadioButton left_hand, right_hand;
    CheckBox raiseCheckBox, wristCheckBox;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gesture);

        left_hand = (RadioButton) findViewById(R.id.left_hand);
        right_hand = (RadioButton) findViewById(R.id.right_hand);
        raiseCheckBox = (CheckBox) findViewById(R.id.raise);
        wristCheckBox = (CheckBox) findViewById(R.id.wrist);
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() == KCTBluetoothManager.STATE_CONNECTED) {
                    int hand = left_hand.isChecked() ? 0 : 1;
                    boolean raise = raiseCheckBox.isChecked();
                    boolean wrist = wristCheckBox.isChecked();
                    byte[] pack = null;
                    if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_BLE) {
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_setGestureData_pack(hand, raise, wrist);
                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_JL) {
                        WatchManager watchManager = WatchManager.getInstance();
                        //初始化健康功能实现
                        HealthOpImpl healthOp = new HealthOpImpl(watchManager);
                        //获取缓存的设置状态，使用缓存状态需要先主动获取状态，避免状态不一致，sdk不会自动获取设备的设置状态
//                        healthOp.readHealthSettings(healthOp.getConnectedDevice(), 0x01 << AttrAndFunCode.HEALTH_SETTING_TYPE_LIFT_WRIST_DETECTION, new OnOperationCallback<Boolean>() {
//                            @Override
//                            public void onSuccess(Boolean aBoolean) {
//                                HealthSettingInfo healthSettingInfo = watchManager.getDeviceInfo().getHealthSettingInfo();
//                                LiftWristDetection liftWristDetection = healthSettingInfo.getLiftWristDetection();
//                                //进行修改操作
//                            }
//                            @Override
//                            public void onFailed(BaseError baseError) {
//                            }
//                        });
                        LiftWristDetection liftWristDetection = new LiftWristDetection(null);
                        liftWristDetection.setStartHour((byte) 9);
                        liftWristDetection.setStartMin((byte) 0);
                        liftWristDetection.setEndHour((byte) 21);
                        liftWristDetection.setEndMin((byte) 0);
                        liftWristDetection.setStatus(raise || wrist ? LiftWristDetection.STATUS_CUSTOM_TIME : LiftWristDetection.STATUS_CLOSE);
                        liftWristDetection.setMode(LiftWristDetection.MODE_BRIGHT);
                        //执行配置健康设置信息功能并等待结果回调
                        healthOp.configHealthSettings(healthOp.getConnectedDevice(), liftWristDetection, new OnOperationCallback<Boolean>() {
                            @Override
                            public void onSuccess(Boolean result) {
                                //成功回调
                                //修改成功后，可以重新读取健康设置信息
                                //int mask = 1 << liftWristDetection.toAttr().getType();
                                //healthOp.readHealthSettings(healthOp.getConnectedDevice(), mask, null);
                            }

                            @Override
                            public void onFailed(BaseError error) {
                                //失败回调
                                //error - 错误信息
                            }
                        });

                    } else if (KCTBluetoothManager.getInstance().getDeviceType() == KCTBluetoothManager.DEVICE_MTK) {
                        // 注意，MTK 的抬手亮屏没有独立的接口，APP需要同步设置 【来电翻转静音】 【闹钟静音】 【主菜单晃动翻页】 【晃动接听】 这几个功能。
                        pack = BLEBluetoothManager.BLE_COMMAND_a2d_sendMTKFunction_pack(raise || wrist, true, true, true, true);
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
