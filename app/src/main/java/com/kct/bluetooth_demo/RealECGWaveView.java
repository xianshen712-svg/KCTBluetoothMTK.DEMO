package com.kct.bluetooth_demo;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Point;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class RealECGWaveView extends View {
    public static class EcgViewData {
        private Integer ecgPoint;
        private byte pnSQA;
        private boolean nIsPACE;

        public Integer getEcgPoint() {
            return ecgPoint;
        }

        public void setEcgPoint(Integer ecgPoint) {
            this.ecgPoint = ecgPoint;
        }

        public int getPnSQA() {
            return pnSQA;
        }

        public void setPnSQA(byte pnSQA) {
            this.pnSQA = pnSQA;
        }

        public boolean isnIsPACE() {
            return nIsPACE;
        }

        public void setnIsPACE(boolean nIsPACE) {
            this.nIsPACE = nIsPACE;
        }
    }


    private static final String TAG = RealECGWaveView.class.getSimpleName();
    public static final int MODE_ONE = 0; //只显示一屏数据
    public static final int MODE_MORE = 1; //可以显示多屏数据
    private static final int DEFAULT_BIG_GRID_COUNT_Y = 6;
    private Context mContext;
    private int mScreenWidth;
    private int mScreenHeight;
    private float mXDpi;
    private float mYDpi;
    private int mDensityDpi;
    private int mViewWidth;
    private int mViewHeight;

    private Paint mWavePaint; //波形画笔
    private Paint mSmallGridPaint; //网格画笔（细线）
    private Paint mBigGridPaint; //网格画笔（粗线）
    private Paint mRulerPaint; //标尺画笔
    private Path mRulerPath;
    private Path mWavePath;
    private float mBigGridLineStrokeWidth = 3f; //网格 粗线线宽
    private float mSmallGridLineStrokeWidth = 1f; //网格 细线线宽
    private float mRulerLineStrokeWidth = 4f; //标尺线宽
    private float mWaveLineStrokeWidth = 5f; //波形线宽
    private int mBackgroundColor = 0xffffffff;
    private int mGridLineColor = 0xFF84b7d7;
    private int mWaveLineColor = 0xffff0000;
    private int mRulerLineColor = 0xFF000000;

    private int mTotalBigGridCountY; // 大格子在竖直方向最多绘制多少个
    private int mEachGridCount = 5; // 一个大格子有几个横向竖向的小格子
    private int mBigGridIndexY; // 表示从第几个大格子上面开始绘制
    private int mVisibleAreaDataCount; //每屏的心电波形数据点数
    private float mEachMmPixels; //每毫米像素点数 单位：pixels/mm
    private float mEachSpacePixels; //两点之间的像素点数 单位：pixels/次
    private float mEachSpace; //两个数据点之间的距离 单位：mm
    private float mBaseLineY; //y轴基线位置
    private float mSpeed = 25f; //走速 单位：mm/s
    private int mSampleRate = 125; // 采样率 单位：次/秒
    private float mReferValue = 4.8828f; // 绘制参考值
    private float mGain = 10; // 增益 单位：mv/mm
    private boolean mShowGrid = true; //是否显示网格
    private boolean mShowRuler = true; //是否显示标尺

    private boolean mTouchEnabled = true;
    private boolean mScrollingX;
    private float mDownX;
    private float mDownY;
    private float mDistanceX; //横向滑动距离
    private float mDistanceY; //纵向滑动距离
    private int mMoveDataCount;//移动的数据长度
    private int mDataIndex; // 布局开始绘制的点
    private int mTotalDataCount; // 布局一共多少个数据点

    private int mShowMode = MODE_MORE;
    private boolean mShowEdgeGrid = false; //是否显示边缘grid线
    private List<EcgViewData> mDrawingTotalBuff; //存储波形画图数据全部
    private OnLimitListener mLimitListener;

    public void setOnLimitListener(OnLimitListener listener) {
        mLimitListener = listener;
    }

    public void setEachGridCount(int eachGridCount) {
        mEachGridCount = eachGridCount;
    }

    public void setSpeed(float speed) {
        mSpeed = speed;
    }

    public void setSampleRate(int sampleRate) {
        mSampleRate = sampleRate;
    }

    public void setGain(float gain) {
        mGain = gain;
    }

    public void setShowGrid(boolean showGrid) {
        mShowGrid = showGrid;
    }

    public void setShowRuler(boolean showRuler) {
        mShowRuler = showRuler;
    }

    public void setTouchEnabled(boolean touchEnabled) {
        mTouchEnabled = touchEnabled;
    }

    public void setShowMode(int showMode) {
        mShowMode = showMode;
    }

    public void setShowEdgeGrid(boolean showEdgeGrid) {
        mShowEdgeGrid = showEdgeGrid;
        initDefaultWidthAndHeight();
        requestLayout();
        invalidate();
    }

    public void setVisibleAreaDataCount(int visibleAreaDataCount) {
        mVisibleAreaDataCount = visibleAreaDataCount;
        if (mVisibleAreaDataCount < 2) {
            Log.d(TAG, "visibleAreaDataCount < 2, too small");
            return;
        }
        initDrawX();
    }

    public RealECGWaveView(Context context) {
        this(context, null);
    }

    public RealECGWaveView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public RealECGWaveView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        mContext = context;
        init(context);
    }

    private void init(Context context) {
        initPath();
        initValue(context);
        initPaint(context);
    }

    private void initPath() {
        mRulerPath = new Path();
        mWavePath = new Path();
    }

    private void initValue(Context context) {
        DisplayMetrics dm = new DisplayMetrics();
        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        display.getMetrics(dm);
        Point outSize = new Point();
        display.getRealSize(outSize);
        mScreenWidth = outSize.x;
        mScreenHeight = outSize.y;
        mXDpi = dm.xdpi;
        mYDpi = dm.ydpi;
        mDensityDpi = dm.densityDpi;
        Log.d(TAG, "initValue mScreenWidth =" + mScreenWidth + ", mScreenHeight = " + mScreenHeight);
        Log.d(TAG, "initValue mXDpi =" + mXDpi + ", mYDpi = " + mYDpi);
        Log.d(TAG, "initValue mDensityDpi =" + mDensityDpi);
        mEachMmPixels = mXDpi / 25.4f; //每毫米的像素点数,一个格子多少个像素点，用来画网格 pixels/inch => pixels/mm
        initDefaultWidthAndHeight();
    }

    private void initDefaultWidthAndHeight() {
        mViewWidth = Math.round(mScreenWidth - mBigGridLineStrokeWidth);
        float defaultRecoup = mShowEdgeGrid ? mBigGridLineStrokeWidth : -mBigGridLineStrokeWidth / 2;
        mViewHeight = Math.round(DEFAULT_BIG_GRID_COUNT_Y * mEachGridCount * mEachMmPixels + defaultRecoup);
    }

    private void initPaint(Context context) {
        //绘制网格     细 画笔
        mSmallGridPaint = new Paint();
        mSmallGridPaint.setStyle(Paint.Style.STROKE);
        mSmallGridPaint.setStrokeWidth(mSmallGridLineStrokeWidth);
        mSmallGridPaint.setFlags(Paint.ANTI_ALIAS_FLAG);//反锯齿标志
        mSmallGridPaint.setColor(mGridLineColor);

        //绘制网格     粗 画笔
        mBigGridPaint = new Paint();
        mBigGridPaint.setStyle(Paint.Style.STROKE);
        mBigGridPaint.setStrokeWidth(mBigGridLineStrokeWidth);
        mBigGridPaint.setFlags(Paint.ANTI_ALIAS_FLAG);//反锯齿标志
        mBigGridPaint.setColor(mGridLineColor);

        //绘制标尺 画笔
        mRulerPaint = new Paint();
        mRulerPaint.setStyle(Paint.Style.STROKE);
        mRulerPaint.setStrokeWidth(mRulerLineStrokeWidth);
        mRulerPaint.setFlags(Paint.ANTI_ALIAS_FLAG);//反锯齿标志
        mRulerPaint.setColor(mRulerLineColor);//-0x1000000

        //波形画笔
        mWavePaint = new Paint();
        mWavePaint.setStyle(Paint.Style.STROKE);
        mWavePaint.setStrokeWidth(mWaveLineStrokeWidth);
        mWavePaint.setFlags(Paint.ANTI_ALIAS_FLAG);//反锯齿标志
        mWavePaint.setColor(mWaveLineColor);
    }

    private void initDraw() {
        if (mShowMode == MODE_ONE) {
            //只显示一屏数据，把完整数据显示出来
            mVisibleAreaDataCount = mTotalDataCount;
        } else {
            //多屏显示数据，分页显示数据
            mVisibleAreaDataCount = (int) (mViewWidth / mEachMmPixels / mSpeed * mSampleRate); //每屏幕的波形数据点数
        }
        Log.d(TAG, "mVisibleAreaDataCount = " + mVisibleAreaDataCount);
        initDrawX();
        initDrawY();
    }

    private void initDrawX() {
        if (mVisibleAreaDataCount < 2) {
            Log.d(TAG, "mVisibleAreaDataCount < 2, too small");
            return;
        }
        mEachSpacePixels = mViewWidth * 1f / (mVisibleAreaDataCount - 1); //两点之间间隔的像素点数
        mEachSpace = mEachSpacePixels / mEachMmPixels; //计算两个数据点之间的间距
    }

    private void initDrawY() {
        mTotalBigGridCountY = (int) (mViewHeight / (mEachMmPixels * mEachGridCount));
        mBigGridIndexY = mTotalBigGridCountY / 2 + 1;
        mBaseLineY = mEachMmPixels * mEachGridCount * mBigGridIndexY; //波形基线
        mBaseLineY = mViewHeight / 2f;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        mViewWidth = getSize(mViewWidth, widthMeasureSpec);
        mViewHeight = getSize(mViewHeight, heightMeasureSpec);
        setMeasuredDimension(mViewWidth, mViewHeight);
        Log.d(TAG, "onMeasure mViewWidth = " + mViewWidth + ", mViewHeight = " + mViewHeight);
        initDraw();
    }

    private int getSize(int size, int measureSpec) {
        int result = size;
        int specMode = MeasureSpec.getMode(measureSpec);
        int specSize = MeasureSpec.getSize(measureSpec);

        switch (specMode) {
            case MeasureSpec.UNSPECIFIED:
                result = size;
                break;
            case MeasureSpec.AT_MOST:
                result = Math.min(size, specSize);
                break;
            case MeasureSpec.EXACTLY:
                result = specSize;
                break;
        }
        return result;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.save();
        canvas.translate(mShowEdgeGrid ? mBigGridLineStrokeWidth / 2 : -mBigGridLineStrokeWidth / 2, mShowEdgeGrid ? mBigGridLineStrokeWidth / 2 : -mBigGridLineStrokeWidth / 2);
        drawView(canvas);
        canvas.restore();
    }

    private void drawView(Canvas canvas) {
        drawBg(canvas);
        drawGrid(canvas);
        drawRuler(canvas);
        drawContent(canvas);
    }

    private void drawBg(Canvas canvas) {
        try {
            //Log.d(TAG, "绘制背景……");
            canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            canvas.drawColor(mBackgroundColor); //设置背景色
        } catch (Throwable tr) {
            Log.d(TAG, "drawBg error = " + tr);
        }
    }

    private void drawGrid(Canvas canvas) {
        try {
            if (!mShowGrid) {
                return;
            }
            //Log.d(TAG, "绘制网格……");
            //开始画横线
            int lineCount = 0;
            //横线
            float lineValue = 0f;
            while (lineValue < mViewHeight) {
                if (lineCount % mEachGridCount == 0) {
                    canvas.drawLine(0f, lineValue, mViewWidth, lineValue, mBigGridPaint); //加粗线
                    lineCount = 0;
                } else {
                    canvas.drawLine(0f, lineValue, mViewWidth, lineValue, mSmallGridPaint); //不加粗
                }
                lineCount++;
                lineValue = (lineValue + mEachMmPixels);
            }
            //开始画竖线
            lineCount = 0;
            //竖线
            lineValue = 0f;
            while (lineValue < mViewWidth) {
                if (lineCount % mEachGridCount == 0) {
                    canvas.drawLine(lineValue, 0f, lineValue, mViewHeight, mBigGridPaint); //加粗线
                    lineCount = 0;
                } else {
                    canvas.drawLine(lineValue, 0f, lineValue, mViewHeight, mSmallGridPaint); //不加粗
                }
                lineCount++;
                lineValue = (lineValue + mEachMmPixels);
            }
        } catch (Throwable tr) {
            Log.d(TAG, "drawGrid error = " + tr);
        }
    }

    private void drawRuler(Canvas canvas) {
        try {
            if (!mShowRuler) {
                return;
            }
            //Log.d(TAG, "绘制标尺……");
            //绘制标尺
            if (mRulerPath == null) {
                mRulerPath = new Path();
            } else {
                mRulerPath.reset();
            }
            int rulerBigGridCountY = 2;
            if (mTotalBigGridCountY <= 3) {
                rulerBigGridCountY = 1;
            }
            mRulerPath.moveTo(mEachMmPixels * mEachGridCount, mEachMmPixels * mBigGridIndexY * mEachGridCount);
            mRulerPath.lineTo(mEachMmPixels * (mEachGridCount + 1), mEachMmPixels * mBigGridIndexY * mEachGridCount);
            mRulerPath.lineTo(mEachMmPixels * (mEachGridCount + 1), mEachMmPixels * (mBigGridIndexY - rulerBigGridCountY) * mEachGridCount);
            mRulerPath.lineTo(mEachMmPixels * (mEachGridCount + 3), mEachMmPixels * (mBigGridIndexY - rulerBigGridCountY) * mEachGridCount);
            mRulerPath.lineTo(mEachMmPixels * (mEachGridCount + 3), mEachMmPixels * mBigGridIndexY * mEachGridCount);
            mRulerPath.lineTo(mEachMmPixels * (mEachGridCount + 4), mEachMmPixels * mBigGridIndexY * mEachGridCount);
            canvas.drawPath(mRulerPath, mRulerPaint);
        } catch (Throwable tr) {
            Log.d(TAG, "drawRuler: error = " + tr);
        }
    }

    private void drawContent(Canvas canvas) {
        try {
            if (mDrawingTotalBuff == null || mDrawingTotalBuff.size() <= 0) {
                return;
            }
            //Log.d(TAG, "绘制内容……");
            if (mWavePath == null) {
                mWavePath = new Path();
            } else {
                mWavePath.reset();
            }
            int tempDataIndex = mDataIndex;
            if (mShowMode == MODE_ONE) {
                tempDataIndex = 0;
            }
            for (int i = tempDataIndex; i < tempDataIndex + mVisibleAreaDataCount; i++) {
                if (i < 0 || i >= mDrawingTotalBuff.size()) {
                    break;
                }
                //未画满一屏波形数据清除进程，再打开app，会报空指针，
                //原因：new每屏心电数据大小的数组，未画满一屏波形数据，后面未画的数组里面未给赋值，因此是空的
                EcgViewData ecgViewData = mDrawingTotalBuff.get(i);
                if (ecgViewData == null) {
                    break;
                }
                Integer ecgPoint = ecgViewData.getEcgPoint();
                if (ecgPoint == null) {
                    break;
                }
                //画波形,如果是开始的点是（0,0）点，要画到基线上
                float mv = ecgPoint * 1f / 1000; //毫伏
                float y = -(mEachMmPixels * mv * mReferValue * mGain);
                y = y + mBaseLineY;
                int index = i - tempDataIndex;// index范围: 0 到 mVisibleAreaDataCount - 1
                if (index == 0) {
                    mWavePath.moveTo(0, y);
                } else {
                    mWavePath.lineTo(mEachSpacePixels * index, y);
                }
            }
            canvas.drawPath(mWavePath, mWavePaint);
        } catch (Throwable tr) {
            Log.d(TAG, "drawContent error = " + tr);
        }
    }


    /**
     * 实时设置数据信息
     *
     * @param data 原始数据
     * @param type 数据类型 1: P8  0: 粒恩ECG
     */
    public void onStreamData(byte[] data, int type) {
        if (data == null || data.length <= 0) {
            return;
        }
        if (type == 1) { // P8 设备
            int len = data.length / 4;
            if (mDrawingTotalBuff == null) {
                mDrawingTotalBuff = new ArrayList<>(len);
            } else {
                mDrawingTotalBuff.clear();
            }
            for (int i = 0; i < len; i++) {
                EcgViewData outPointsInfo = new EcgViewData();
                outPointsInfo.setEcgPoint(((data[i * 4] & 0xFF) << 24)
                        | ((data[i * 4 + 1] & 0xFF) << 16)
                        | ((data[i * 4 + 2] & 0xFF) << 8)
                        | (data[i * 4 + 3] & 0xFF));
                mDrawingTotalBuff.add(outPointsInfo);
            }
            mSampleRate = 256;
            mReferValue = 0.3814697f;
            mTotalDataCount = len;
            initDraw();
            postInvalidate();
        } else if (type == 0) {// 粒恩ECG
            int len = data.length / 2;
            if (mDrawingTotalBuff == null) {
                mDrawingTotalBuff = new ArrayList<>(len);
            } else {
                mDrawingTotalBuff.clear();
            }
            for (int i = 0; i < len; i++) {
                EcgViewData outPointsInfo = new EcgViewData();
                byte byte1 = data[i * 2];
                byte byte2 = data[i * 2 + 1];
                if ((byte1 & 0x80) == 0x80) {
                    outPointsInfo.setPnSQA((byte) 1);
                } else {
                    outPointsInfo.setPnSQA((byte) 0);
                }
                outPointsInfo.setnIsPACE((byte1 & 0x40) > 0);
                outPointsInfo.setEcgPoint((byte1 & 0x0F) * 256 + (byte2 & 0xFF));
                if ((byte1 & 0x08) == 0x08) {
                    outPointsInfo.setEcgPoint(outPointsInfo.getEcgPoint() - 4096);
                }
                mDrawingTotalBuff.add(outPointsInfo);
            }
            mSampleRate = 125;
            mReferValue = 4.8828f;
            mTotalDataCount = len;
            initDraw();
            postInvalidate();
        }
    }

    public void onStreamData(List<EcgViewData> ecgViewDataList, int type) {
        if (ecgViewDataList == null || ecgViewDataList.size() <= 0) {
            return;
        }
        if (mDrawingTotalBuff == null) {
            mDrawingTotalBuff = new ArrayList<>();
        }  else {
            mDrawingTotalBuff.clear();
        }
        mDrawingTotalBuff.addAll(ecgViewDataList);
        if (type == 1) { // P8 设备
            mSampleRate = 256;
            mReferValue = 0.3814697f;
            mTotalDataCount = mDrawingTotalBuff.size();
            initDraw();
            postInvalidate();
        } else if (type == 0) {// 粒恩ECG
            mSampleRate = 125;
            mReferValue = 4.8828f;
            mTotalDataCount = mDrawingTotalBuff.size();
            initDraw();
            postInvalidate();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!mTouchEnabled || mShowMode == MODE_ONE) {
            return super.onTouchEvent(event);
        }
        float x = event.getX();
        float y = event.getY();
        switch (event.getAction()) {
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                mDownX = x;
                mDownY = y;
                break;
            case MotionEvent.ACTION_UP:
                getParent().requestDisallowInterceptTouchEvent(false);
                mDownX = 0f;
                mDownY = 0f;
                break;
            case MotionEvent.ACTION_MOVE:
                getParent().requestDisallowInterceptTouchEvent(true);
                mDistanceX = x - mDownX; //横向滑动的距离
                mDistanceY = y - mDownY; //纵向滑动的距离
                boolean isLeft = x - mDownX > 0; // 左滑
                //判断当前用户是否滑动手指
                int touchSlop = ViewConfiguration.get(getContext()).getScaledPagingTouchSlop();
                mScrollingX = Math.abs(mDistanceX) >= touchSlop && Math.abs(mDistanceX) > Math.abs(mDistanceY);
                mDownX = x;
                mDownY = y;

                mMoveDataCount = (int) (mDistanceX / mEachSpacePixels); //移动多少个数据点
                //计算应取数据起始字节位置
                mDataIndex = mDataIndex - mMoveDataCount;
                if (isLeft) {
                    //起始位置不能小于0
                    if (mDataIndex < 0) {
                        mDataIndex = 0;
                        if (mLimitListener != null) {
                            mLimitListener.onStartLimit();
                        }
                    }
                } else {
                    //最大起始下标不能超过总长度 - 控件可容纳数据长度
                    int endLimit = mTotalDataCount - mVisibleAreaDataCount;
                    if (endLimit < 0) {
                        endLimit = 0;
                    }
                    if (mDataIndex > endLimit) {
                        mDataIndex = endLimit;
                        if (mLimitListener != null) {
                            mLimitListener.onEndLimit();
                        }
                    }
                }
                postInvalidate();
                break;
        }
        //true 当前view消费事件，其他控件将无法接收到点击事件
        //false 当前view不消费事件，事件往其他控件传递，其他控件可监听到点击事件
        return true;
    }


    public void nextPage() {
        if (mShowMode == MODE_ONE) {
            Log.d(TAG, "nextPage: mShowMode == MODE_ONE, not support this option");
            return;
        }
        mDataIndex += mVisibleAreaDataCount;
        if (mDataIndex > mTotalDataCount - mVisibleAreaDataCount) {
            mDataIndex = mTotalDataCount - mVisibleAreaDataCount;
            if (mLimitListener != null) {
                mLimitListener.onEndLimit();
            }
        }
        postInvalidate();
    }

    public void prePage() {
        if (mShowMode == MODE_ONE) {
            Log.d(TAG, "nextPage: mShowMode == MODE_ONE, not support this option");
            return;
        }
        mDataIndex -= mVisibleAreaDataCount;
        if (mDataIndex < 0) {
            mDataIndex = 0;
            if (mLimitListener != null) {
                mLimitListener.onStartLimit();
            }
        }
        postInvalidate();
    }

    /**
     * 移动监听
     */
    public interface OnLimitListener {
        /**
         * 移动到最开始
         */
        void onStartLimit();

        /**
         * 移动到最末尾
         */
        void onEndLimit();
    }

    /**
     * 释放资源
     */
    public void release() {
        mDrawingTotalBuff = null;
        mLimitListener = null;
        invalidate();
    }
}
