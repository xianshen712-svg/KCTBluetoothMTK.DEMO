package com.kct.bluetooth_demo;

import android.app.Activity;

import com.cqkct.fundo.dfu.DfuBaseService;

public class DfuService extends DfuBaseService {

    @Override
    protected boolean isDebug() {
        return false;
    }

    @Override
    protected Class<? extends Activity> getNotificationTarget() {
        return DfuNotificationActivity.class;
    }
}
