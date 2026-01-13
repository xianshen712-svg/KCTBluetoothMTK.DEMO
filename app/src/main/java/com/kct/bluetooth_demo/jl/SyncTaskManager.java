package com.kct.bluetooth_demo.jl;

import android.util.Log;

import com.cqkct.jl.bean.HealthFile;

import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * @author : chensenhua
 * @e-mail : chensenhua@zh-jieli.com
 * @date : 2021/6/15
 * @desc :
 */
public class SyncTaskManager implements SyncTaskFinishListener {
    private static final String TAG = SyncTaskManager.class.getSimpleName();


    private volatile static SyncTaskManager instance;


    public static SyncTaskManager getInstance() {
        if (null == instance) {
            synchronized (SyncTaskManager.class) {
                if (null == instance) {
                    instance = new SyncTaskManager();
                }
            }
        }
        return instance;
    }


    private final Queue<SyncTask> syncTasks = new LinkedBlockingQueue<>();


    public void destroy() {
        synchronized(syncTasks) {
            syncTasks.clear();
        }
        instance = null;
    }

    @Override
    public void onFinish() {
        synchronized(syncTasks) {
            SyncTask syncTask = syncTasks.poll();
            if (syncTask == null)
                return;
            Log.i(TAG, "task " + syncTask.getClass().getSimpleName() + " end");
            startTask();
        }
    }

    public void addTask(SyncTask task) {
        if (task == null || isInOta()) {
            return;
        }
        synchronized (syncTasks) {
            syncTasks.add(task);
            //只有一个task的时候执行该任务
            if (syncTasks.size() == 1) {
                startTask();
            }
        }
    }


    public boolean hasTask(Class clazz) {
        if (clazz == null) {
            return false;
        }
        synchronized (syncTasks) {
            if (syncTasks.isEmpty()) {
                return false;
            }
            for (SyncTask task : syncTasks) {
                if (task.getClass().getCanonicalName().equals(clazz.getCanonicalName())) {
                    return true;
                }
            }
        }
        return false;
    }

    private void startTask() {
        if (isInOta()) {
            return;
        }
        SyncTask syncTask = syncTasks.peek();
        if (syncTask == null) {
            Log.i(TAG, "no more syncTask");
            return;
        }
        Log.i(TAG, "start SyncTask " + syncTask.getClass().getSimpleName());
        syncTask.start();
    }

    private boolean isInOta() {
        // TODO:
        return false;
    }


    /**
     * 同步计步历史
     */
    public void syncStep() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_STEP, SyncTaskManager.this));
    }


    /**
     * 同步心率历史
     */
    public void syncHeartRate() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_HEART_RATE, SyncTaskManager.this));
    }


    /**
     * 同步血氧历史
     */
    public void syncSpO2() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_SpO2, SyncTaskManager.this));
    }


    /**
     * 同步睡眠数据
     */
    public void syncSleep() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_SLEEP, SyncTaskManager.this));
    }


    /**
     * 同步运动记录
     */
    public void syncSportsRecord() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_SPORTS_RECORD, SyncTaskManager.this));
    }


    /**
     * 同步体温历史
     */
    public void syncBodyTemperature() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_BODY_TEMPERATURE, SyncTaskManager.this));
    }

    /**
     * 同步血压历史
     */
    public void syncBloodPressure() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_BLOOD_PRESSURE, SyncTaskManager.this));
    }

    /**
     * 同步血糖历史
     */
    public void syncBloodSugar() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_BLOOD_SUGAR, SyncTaskManager.this));
    }

    /**
     * 同步ECG
     */
    public void syncEcg() {
        addTask(new HealthFileSyncTask(HealthFile.TYPE_ECG, SyncTaskManager.this));
    }


}
