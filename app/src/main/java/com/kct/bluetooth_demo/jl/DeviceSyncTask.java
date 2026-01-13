package com.kct.bluetooth_demo.jl;

import com.cqkct.jl.WatchManager;

/**
 * @author zqjasonZhong
 * @email zhongzhuocheng@zh-jieli.com
 * @desc  设备同步任务基类
 * @since 2021/11/25
 */
public abstract class DeviceSyncTask extends AbstractSyncTask {
    protected final WatchManager mWatchManager = WatchManager.getInstance();

    public DeviceSyncTask(SyncTaskFinishListener finishListener) {
        super(finishListener);
    }
}
