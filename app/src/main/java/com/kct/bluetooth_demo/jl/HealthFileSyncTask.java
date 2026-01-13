package com.kct.bluetooth_demo.jl;

import android.util.Log;

import com.cqkct.jl.bean.BloodPressure;
import com.cqkct.jl.bean.BloodPressureFile;
import com.cqkct.jl.bean.BloodSugar;
import com.cqkct.jl.bean.BloodSugarFile;
import com.cqkct.jl.bean.BodyTemperature;
import com.cqkct.jl.bean.BodyTemperatureFile;
import com.cqkct.jl.bean.Ecg;
import com.cqkct.jl.bean.EcgFile;
import com.cqkct.jl.bean.HealthFile;
import com.cqkct.jl.bean.HeartRate;
import com.cqkct.jl.bean.HeartRateFile;
import com.cqkct.jl.bean.SleepFile;
import com.cqkct.jl.bean.SpO2;
import com.cqkct.jl.bean.SpO2File;
import com.cqkct.jl.bean.SportsRecord;
import com.cqkct.jl.bean.SportsRecordFile;
import com.cqkct.jl.bean.StepsFile;
import com.jieli.jl_rcsp.util.CHexConver;

import java.util.List;

public class HealthFileSyncTask extends SmallFileSyncTask {
    private static final String TAG = HealthFileSyncTask.class.getSimpleName();

    public HealthFileSyncTask(int type, SyncTaskFinishListener finishListener) {
        super(type, finishListener);
    }

    @Override
    protected boolean isInLocal(byte[] data) {
        // TODO: select from local database
        return false;
    }

    @Override
    protected void saveToDb(byte[] data) {
        Log.d(TAG, "saveToDb: data =  " + CHexConver.byte2HexStr(data));
        HealthFile healthFile = null;
        try {
            healthFile = HealthFile.valueOf(data);
        } catch (Throwable tr) {
            Log.w(TAG, "saveToDb: " + tr, tr);
        }
        if (healthFile != null) {
            switch (healthFile.getType()) {
                case HealthFile.TYPE_STEP:
                    StepsFile stepsFile = (StepsFile) healthFile;
                    List<StepsFile.Steps> stepsList = stepsFile.getItems();
                    // TODO: save data
                    for (StepsFile.Steps steps : stepsList) {
                        Log.i(TAG, "TYPE_STEP: data=" + steps.getDate() + ", steps=" + steps.getSteps() + ", distance=" + (steps.getDistance() / 100.0) + "Km, calorie=" + steps.getCalorie() + "Kcal");
                    }
                    break;
                case HealthFile.TYPE_HEART_RATE:
                    HeartRateFile heartRateFile = (HeartRateFile) healthFile;
                    List<HeartRate> heartRateList = heartRateFile.getItems();
                    // TODO: save data
                    for (HeartRate heartRate: heartRateList) {
                        Log.i(TAG, "TYPE_HEART_RATE: data=" + heartRate.getDate() + ", heartRate=" + heartRate.getHeartRate());
                    }
                    break;
                case HealthFile.TYPE_SpO2:
                    SpO2File spO2File = (SpO2File) healthFile;
                    List<SpO2> spO2List = spO2File.getItems();
                    // TODO: save data
                    for (SpO2 spO2: spO2List) {
                        Log.i(TAG, "TYPE_SpO2: data=" + spO2.getDate() + ", SpO2=" + spO2.getSpO2());
                    }
                    break;
                case HealthFile.TYPE_SLEEP:
                    SleepFile sleepFile = (SleepFile) healthFile;
                    List<SleepFile.Sleep> sleepList = sleepFile.getItems();
                    // TODO: save data
                    for (SleepFile.Sleep item: sleepList) {
                        Log.i(TAG, "TYPE_SLEEP: " + item.getStartTime() + " -> " + item.getEndTime() + " " + SleepFile.Sleep.typeToString(item.getType()));
                    }
                    break;
                case HealthFile.TYPE_SPORTS_RECORD:
                    SportsRecordFile sportsRecordFile = (SportsRecordFile) healthFile;
                    // TODO: save data
                    for (SportsRecord item: sportsRecordFile.getItems()) {
                        Log.i(TAG, "TYPE_SPORTS_RECORD: " + item);
                    }
                    break;
                case HealthFile.TYPE_BODY_TEMPERATURE:
                    BodyTemperatureFile bodyTemperatureFile = (BodyTemperatureFile) healthFile;
                    // TODO: save data
                    for (BodyTemperature item: bodyTemperatureFile.getItems()) {
                        Log.i(TAG, "TYPE_BODY_TEMPERATURE: " + item);
                    }
                    break;
                case HealthFile.TYPE_BLOOD_PRESSURE:
                    BloodPressureFile bloodPressureFile = (BloodPressureFile) healthFile;
                    // TODO: save data
                    for (BloodPressure item: bloodPressureFile.getItems()) {
                        Log.i(TAG, "TYPE_BLOOD_PRESSURE: " + item);
                    }
                    break;
                case HealthFile.TYPE_BLOOD_SUGAR:
                    BloodSugarFile bloodSugarFile = (BloodSugarFile) healthFile;
                    // TODO: save data
                    for (BloodSugar item: bloodSugarFile.getItems()) {
                        Log.i(TAG, "TYPE_BLOOD_SUGAR: " + item);
                    }
                    break;
                case HealthFile.TYPE_ECG:
                    EcgFile ecgFile = (EcgFile) healthFile;
                    // TODO: save data
                    for (Ecg item: ecgFile.getItems()) {
                        Log.i(TAG, "TYPE_ECG: " + item);
                    }
                    break;
            }
        }
    }
}
