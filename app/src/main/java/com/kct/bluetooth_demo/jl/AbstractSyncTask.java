package com.kct.bluetooth_demo.jl;

/**
 * @author : chensenhua
 * @e-mail : chensenhua@zh-jieli.com
 * @date : 2021/11/1
 * @desc :
 */
public abstract class AbstractSyncTask implements SyncTask {
    protected final String tag = getClass().getSimpleName();

    protected SyncTaskFinishListener finishListener;

    public AbstractSyncTask(SyncTaskFinishListener finishListener) {
        this.finishListener = finishListener;
    }

    @Override
    public void setFinishListener(SyncTaskFinishListener finishListener) {
        this.finishListener = finishListener;
    }
}
