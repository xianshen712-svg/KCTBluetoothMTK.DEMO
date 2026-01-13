package com.kct.bluetooth_demo;

import android.os.Bundle;
import androidx.annotation.Nullable;
import androidx.core.util.Consumer;
import androidx.appcompat.app.AppCompatActivity;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import com.kct.bluetooth.KCTBluetoothManager;

public class PushNotificationActivity extends AppCompatActivity {

    EditText typeOrPackageName, title, content;
    Button setup;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_push_notification);

        typeOrPackageName = findViewById(R.id.msg_type_or_package_name);
        title = findViewById(R.id.msg_title);
        content = findViewById(R.id.msg_message);
        setup = findViewById(R.id.setup);
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.setup:
                if (KCTBluetoothManager.getInstance().getConnectState() != KCTBluetoothManager.STATE_CONNECTED) {
                    break;
                }
                try {
                    String typeOrPackageNameStr = typeOrPackageName.getText().toString();
                    String titleStr = title.getText().toString();
                    String contentStr = content.getText().toString();
                    if (TextUtils.isEmpty(typeOrPackageNameStr) || TextUtils.isEmpty(titleStr) || TextUtils.isEmpty(contentStr)) {
                        Toast.makeText(getApplicationContext(), "Plase complete the input", Toast.LENGTH_SHORT).show();
                    }
                    Integer type = null;
                    String packageName = null;
                    try {
                        byte t = Byte.parseByte(typeOrPackageNameStr);
                        type = (int) t;
                    } catch (Throwable tr) {
                        packageName = typeOrPackageNameStr;
                    }
                    KCTBluetoothManager.getInstance().sendNotification(type, packageName, titleStr, contentStr, new Consumer<Boolean>() {
                        @Override
                        public void accept(Boolean aBoolean) {
                            Toast.makeText(getApplicationContext(), "push " + ((aBoolean != null && aBoolean) ? "success" : "failure"), Toast.LENGTH_SHORT).show();
                        }
                    });
                } catch (Throwable tr) {
                    tr.printStackTrace();
                    Toast.makeText(PushNotificationActivity.this, "Error", Toast.LENGTH_SHORT).show();
                }
                break;
        }
    }
}
