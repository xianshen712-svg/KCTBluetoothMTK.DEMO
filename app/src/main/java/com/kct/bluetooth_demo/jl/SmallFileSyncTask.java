package com.kct.bluetooth_demo.jl;

import android.util.Log;

import com.jieli.jl_rcsp.task.SimpleTaskListener;
import com.jieli.jl_rcsp.task.smallfile.QueryFileTask;
import com.jieli.jl_rcsp.task.smallfile.ReadFileTask;

import java.util.Collections;
import java.util.List;

/**
 * @author : chensenhua
 * @e-mail : chensenhua@zh-jieli.com
 * @date : 2021/11/1
 * @desc :
 */
public abstract class SmallFileSyncTask extends DeviceSyncTask {
    private final int type;


    public SmallFileSyncTask(int type, SyncTaskFinishListener finishListener) {
        super(finishListener);
        this.type = type;
    }

    public int getType() {
        return type;
    }

    @Override
    public void start() {
        listFile();
    }

    private void listFile() {
        QueryFileTask task = new QueryFileTask(mWatchManager, new QueryFileTask.Param((byte) type));
        task.setListener(new SimpleTaskListener() {
            @Override
            public void onFinish() {
                super.onFinish();
                Log.i(tag, "get file list ok " + getClass().getSimpleName());
                List<QueryFileTask.File> list = task.getFiles();
                Collections.reverse(list);//倒序，从后面往回读
                readFileInfoRecursion(list);
            }

            @Override
            public void onError(int code, String msg) {
                super.onError(code, msg);
                Log.w(tag, "get file list fail");
                if (finishListener != null) {
                    finishListener.onFinish();
                }
            }
        });
        task.start();
    }


    private void readFileInfoRecursion(List<QueryFileTask.File> list) {
        if (list.size() < 1) {
            //结束
            if (finishListener != null) {
                finishListener.onFinish();
            }
            return;
        }
        readFileHeader(list.get(0), new SimpleTaskListener() {
            @Override
            public void onFinish() {
                list.remove(0);
                readFileInfoRecursion(list);
            }

            @Override
            public void onError(int code, String msg) {
                Log.w(tag, "get file record fail: code = " + code + " msg = " + msg);
                if (finishListener != null) {
                    finishListener.onFinish();
                }
            }
        });
    }


    private void readFileHeader(QueryFileTask.File file, final SimpleTaskListener simpleTaskListener) {
        int size = 30;
        ReadFileTask readFileTask = new ReadFileTask(mWatchManager, new ReadFileTask.Param(file.type, file.id, size, 0));
        readFileTask.setListener(new SimpleTaskListener() {
            @Override
            public void onError(int code, String msg) {
                super.onError(code, msg);
                Log.w(tag, "get file head fail: code = " + code + " msg = " + msg);
                if (simpleTaskListener != null) {
                    simpleTaskListener.onError(code, msg);
                }
            }

            @Override
            public void onFinish() {
                //todo 和本地数据库比对
                byte[] data = readFileTask.getReadData();
                if (isInLocal(data)) {
                    Log.i(tag, "the file already exists in local, file id = " + file.id);
                    //如果本地数据库存在，则直接退出
                    if (finishListener != null) {
                        finishListener.onFinish();
                    }
                } else {
                    readFileData(file, simpleTaskListener);
                }

            }
        });
        readFileTask.start();
    }


    private void readFileData(QueryFileTask.File file, SimpleTaskListener simpleTaskListener) {
        ReadFileTask readFileTask = new ReadFileTask(mWatchManager, new ReadFileTask.Param(file.type, file.id, file.size, 0));
        readFileTask.setListener(new SimpleTaskListener() {
            @Override
            public void onError(int code, String msg) {
                Log.w(tag, "get file content fail: code = " + code + " msg = " + msg);
                if (simpleTaskListener != null) {
                    simpleTaskListener.onError(code, msg);
                }
            }

            @Override
            public void onFinish() {
                Log.i(tag, "get file content ok");

                byte[] data = readFileTask.getReadData();
                //  todo 保存到数据库
                saveToDb(data);
                if (simpleTaskListener != null) {
                    simpleTaskListener.onFinish();
                }
            }
        });

        readFileTask.start();
    }

    /**
     * 和本地数据库比对
     */
    protected abstract boolean isInLocal(byte[] data);

    /**
     * 保存到数据
     */
    protected abstract void saveToDb(byte[] data);

}
