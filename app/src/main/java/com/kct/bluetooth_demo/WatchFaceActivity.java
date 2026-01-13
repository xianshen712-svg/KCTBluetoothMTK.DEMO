package com.kct.bluetooth_demo;

import android.Manifest;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.util.Consumer;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.cqkct.fundo.WatchFace.WatchFaceCompatInfo;
import com.cqkct.fundo.WatchFace.WatchFaceItem;
import com.cqkct.fundo.WatchFace.WatchFacePushCallback;
import com.cqkct.fundo.WatchFace.WatchFacePushController;
import com.kct.bluetooth.KCTBluetoothManager;
import com.yalantis.ucrop.UCrop;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.io.File;
import java.io.InputStream;
import java.util.List;

public class WatchFaceActivity extends AppCompatActivity {
    private static final String TAG = WatchFaceActivity.class.getSimpleName();

    private static final int PERMISSIONS_REQUEST_CAMERA_takePhotoByCamera = 1;
    private static final int PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE_loadPhotoFromGallery = 2;

    private static final int ACTIVITY_REQUEST_CODE_takePhotoByCamera = 1;
    private static final int ACTIVITY_REQUEST_CODE_loadPhotoFromGallery = 2;
    private static final int ACTIVITY_REQUEST_CODE_cropBackgroundPhoto = 3;

    private Toast mToast;

    ImageView mPreviewImageView;
    TextView messageTextView;
    Button getCompatButton;
    Button pushFaceButton;
    Button pushWithBgButton;
    Button downloadListButton;
    Button downloadPreviewButton;

    private WatchFaceCompatInfo mWatchFaceCompatInfo;

    private List<WatchFaceItem> mFaceList;
    private WatchFaceItem mFaceItem;

    private Uri backgroundOriginPicUri;
    private Uri backgroundUri;

    private WatchFacePushController mWatchFacePushController;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_watch_face);

        mPreviewImageView = findViewById(R.id.preview);
        messageTextView = findViewById(R.id.message);
        getCompatButton = findViewById(R.id.get_compat);
        pushFaceButton = findViewById(R.id.push_face);
        pushWithBgButton = findViewById(R.id.push_with_bg);
        downloadListButton = findViewById(R.id.download_list);
        downloadPreviewButton = findViewById(R.id.download_preview);

        EventBus.getDefault().register(this);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        switch (requestCode) {
            case PERMISSIONS_REQUEST_CAMERA_takePhotoByCamera:
                // If request is cancelled, the result arrays are empty.
                if (!(grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                    toast("no camera permission");
                } else {
                    backgroundOriginPicUri = takePhotoByCamera();
                }
                break;
            case PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE_loadPhotoFromGallery:
                // If request is cancelled, the result arrays are empty.
                if (!(grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                    toast("no Gallery permission");
                } else {
                    loadPhotoFromGallery();
                }
                break;
            default:
                break;
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        switch (requestCode) {
            case ACTIVITY_REQUEST_CODE_takePhotoByCamera:
                if (resultCode == RESULT_OK && backgroundOriginPicUri != null) {
                    backgroundUri = cropBackgroundPhoto(backgroundOriginPicUri);
                }
                break;
            case ACTIVITY_REQUEST_CODE_loadPhotoFromGallery:
                if (resultCode == RESULT_OK) {
                    backgroundOriginPicUri = data.getData();
                    backgroundUri = cropBackgroundPhoto(backgroundOriginPicUri);
                }
                break;
            case ACTIVITY_REQUEST_CODE_cropBackgroundPhoto:
                if (resultCode == RESULT_OK && backgroundUri != null) {
                    pushWithBackground(backgroundUri);
                }
                break;
        }
    }

    @Override
    protected void onDestroy() {
        if (mWatchFacePushController != null) {
            mWatchFacePushController.cancel();
        }
        EventBus.getDefault().unregister(this);
        super.onDestroy();
    }

    public void onClick(View view) {
        switch (view.getId()) {
            case R.id.get_compat:
                KCTBluetoothManager.getInstance().watchFaceGetCompatInfo(new Consumer<WatchFaceCompatInfo>() {
                    @Override
                    public void accept(WatchFaceCompatInfo watchFaceCompatInfo) {
                        Log.i(TAG, "watchFaceGetCompatInfo: accept: " + watchFaceCompatInfo);
                        mWatchFaceCompatInfo = watchFaceCompatInfo;
                        if (mWatchFaceCompatInfo.supportCustomFace) {
                            // this device support custom watch face
                            downloadListButton.setEnabled(true);
                        } else {
                            downloadListButton.setEnabled(false);
                        }
                    }
                });
                break;

            case R.id.download_list:
                showMessage("Watch face list downloading...");
                new AsyncTask().execute(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            final List<WatchFaceItem> list = KCTBluetoothManager.getInstance().watchFaceDownloadItemList(mWatchFaceCompatInfo);
                            for (WatchFaceItem item : list) {
                                Log.i(TAG, "watchFaceDownloadItemList: item: " + item);
                            }
                            if (downloadPreviewButton != null && !isDestroyed()) {
                                showMessage("Watch face list downloaded.");
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        mFaceList = list;
                                        mFaceItem = null;
                                        for (WatchFaceItem item : mFaceList) {
                                            if (item.supportChangeBackground) {
                                                mFaceItem = item;
                                                break;
                                            }
                                        }
                                        if (mFaceItem == null && !mFaceList.isEmpty()) {
                                            mFaceItem = mFaceList.get(0);
                                        }
                                        downloadPreviewButton.setEnabled(mFaceItem != null);
                                        pushFaceButton.setEnabled(mFaceItem != null);
                                        pushWithBgButton.setEnabled(mFaceItem != null && mFaceItem.supportChangeBackground);
                                    }
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "watchFaceDownloadItemList Exception", e);
                            if (downloadPreviewButton != null && !isDestroyed()) {
                                showMessage("Download watch face list error: " + e);
                            }
                        }
                    }
                });
                break;
            case R.id.download_preview:
                showMessage("Watch face preview downloading...");
                new AsyncTask().execute(new Runnable() {
                    final WatchFaceItem faceItem = mFaceItem;
                    @Override
                    public void run() {
                        try {
                            final File previewImg = makeWatchFacePreviewFile(faceItem);
                            KCTBluetoothManager.getInstance().watchFaceDownloadPreview(faceItem, previewImg);
                            final Bitmap bitmap = BitmapFactory.decodeFile(previewImg.getAbsolutePath());
                            if (mPreviewImageView != null && !isDestroyed()) {
                                showMessage("Watch face preview downloaded.");
                                if (bitmap == null) {
                                    showMessage("Invalid watch face preview");
                                    return;
                                }
                                runOnUiThread(new Runnable() {
                                    @Override
                                    public void run() {
                                        mPreviewImageView.setImageBitmap(bitmap);
                                    }
                                });
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "watchFaceDownloadPreview Exception", e);
                            if (mPreviewImageView != null && !isDestroyed()) {
                                showMessage("Download watch face preview error: " + e);
                            }
                        }
                    }
                });
                break;


            case R.id.push_face:
                if (mFaceItem != null) {
                    pushWatchFace(mFaceItem, null);
                }
                break;
            case R.id.push_with_bg:
                showChoosePicture();
                break;

            case R.id.clear_message:
                messageTextView.setText("");
                break;
        }
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onConnectionState(MessageEvent ev) {
        switch (ev.getMessage()) {
            case MessageEvent.CONNECT_STATE:
                if ((int) ev.getObject() == KCTBluetoothManager.STATE_CONNECT_FAIL) {
                    getCompatButton.setEnabled(false);
                    pushFaceButton.setEnabled(false);
                    pushWithBgButton.setEnabled(false);
                    downloadListButton.setEnabled(false);
                    downloadPreviewButton.setEnabled(false);
                }
                break;
        }
    }


    private void pushWatchFace(WatchFaceItem faceItem, @Nullable Bitmap background) {
        try {
            mWatchFacePushController = KCTBluetoothManager.getInstance().watchFacePush(faceItem, background, new WatchFacePushCallback() {
                @Override
                public void onValidating(WatchFacePushController watchFacePushController) {
                    showMessage("pushWatchFace: onValidating...");
                }

                @Override
                public void onPreparing(WatchFacePushController watchFacePushController) {
                    showMessage("pushWatchFace: onPreparing...");
                }

                @Override
                public void onProgress(WatchFacePushController watchFacePushController, int percent) {
                    showMessage("pushWatchFace: onProgress " + percent + "%");
                }

                @Override
                public void onCancelled(WatchFacePushController watchFacePushController) {
                    mWatchFacePushController = null;
                    showMessage("pushWatchFace: onCancelled");
                }

                @Override
                public void onSuccess(WatchFacePushController watchFacePushController) {
                    mWatchFacePushController = null;
                    showMessage("pushWatchFace: onSuccess");

                    pushWithBgButton.setEnabled(false);

                    // select other watch face Item to next push
                    if (mFaceList.size() > 1) {
                        for (WatchFaceItem item : mFaceList) {
                            if (item != mFaceItem) {
                                mFaceItem = item;
                                break;
                            }
                        }
                        pushFaceButton.setEnabled(mFaceItem != null);
                        mPreviewImageView.setImageBitmap(null);
                        pushWithBgButton.setEnabled(mFaceItem != null && mFaceItem.supportChangeBackground);
                    }
                }

                @Override
                public void onError(WatchFacePushController watchFacePushController, Throwable throwable) {
                    mWatchFacePushController = null;
                    Log.e(TAG, "pushWatchFace: KCTBluetoothManager.getInstance().watchFacePush: onError: " + throwable.getMessage(), throwable);
                    showMessage("pushWatchFace: error: " + throwable.getMessage());
                }
            });
        } catch (Exception e) {
            Log.e(TAG, "pushWatchFace: KCTBluetoothManager.getInstance().watchFacePush: " + e.getMessage(), e);
        }
    }

    private void pushWithBackground(Uri background) {
        InputStream inputStream = null;
        Bitmap bitmap = null;
        try {
            inputStream = getContentResolver().openInputStream(background);
            bitmap = BitmapFactory.decodeStream(inputStream);
        } catch (Exception e) {
            Log.e(TAG, "pushWithBackground: " + e, e);
            showMessage("pushWithBackground: error: " + e);
            return;
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (Throwable ignored) {
                }
            }
        }
        pushWatchFace(mFaceItem, bitmap);
    }

    private File makeWatchFacePreviewFile(WatchFaceItem item) {
        return new File(getExternalCacheDir(), "/watchFace/" + item.faceId + ".preview.png");
    }

    private void showMessage(final CharSequence text) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                messageTextView.append(text);
                messageTextView.append("\n");
            }
        });
    }

    private void showChoosePicture() {
        String[] items = new String[]{"Camera", "Gallery"};
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setSingleChoiceItems(items, 0, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialogInterface, int which) {
                if (which == 0) {
                    if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(WatchFaceActivity.this, Manifest.permission.CAMERA)) {
                            // TODO: show rationale for CAMERA
                        }
                        ActivityCompat.requestPermissions(WatchFaceActivity.this, new String[]{Manifest.permission.CAMERA}, PERMISSIONS_REQUEST_CAMERA_takePhotoByCamera);
                    } else {
                        backgroundOriginPicUri = takePhotoByCamera();
                    }
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        loadPhotoFromGallery();
                    } else
                    if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        if (ActivityCompat.shouldShowRequestPermissionRationale(WatchFaceActivity.this, Manifest.permission.READ_EXTERNAL_STORAGE)) {
                            // TODO: show rationale for READ_EXTERNAL_STORAGE
                        }
                        ActivityCompat.requestPermissions(WatchFaceActivity.this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, PERMISSIONS_REQUEST_READ_EXTERNAL_STORAGE_loadPhotoFromGallery);
                    } else {
                        loadPhotoFromGallery();
                    }
                }
                dialogInterface.dismiss();
            }
        });
        builder.setCancelable(true).show();
    }

    private Uri takePhotoByCamera() {
        File outputFile = new File(getExternalCacheDir(), "camera.jpg");
        if (outputFile.exists()) {
            outputFile.delete();
        }
        Uri imageUri;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // Android 7.0 support: FileProvider
            imageUri = FileProvider.getUriForFile(this,
                    getPackageName() + ".fileprovider", // authorities of provider
                    outputFile);
        } else {
            imageUri = Uri.fromFile(outputFile);
        }
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.putExtra(MediaStore.EXTRA_OUTPUT, imageUri);
        startActivityForResult(intent, ACTIVITY_REQUEST_CODE_takePhotoByCamera);
        return imageUri;
    }

    private void loadPhotoFromGallery() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Intent intent = new Intent(MediaStore.ACTION_PICK_IMAGES);
            startActivityForResult(intent, ACTIVITY_REQUEST_CODE_loadPhotoFromGallery);
        } else {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setType("image/*");
            startActivityForResult(intent, ACTIVITY_REQUEST_CODE_loadPhotoFromGallery);
        }
    }

    private Uri cropBackgroundPhoto(Uri fromUri) {
        UCrop.Options options = new UCrop.Options();
        options.setToolbarColor(getResources().getColor(R.color.colorPrimary));
        options.setStatusBarColor(getResources().getColor(R.color.colorPrimaryDark));
        options.setShowCropFrame(false);
        options.setShowCropGrid(false);
        options.setCompressionQuality(100);
        options.setHideBottomControls(false);
        options.setFreeStyleCropEnabled(false);
        options.setToolbarTitle("Crop Background");
        options.setCircleDimmedLayer(mWatchFaceCompatInfo.isCircleScreen != null ? mWatchFaceCompatInfo.isCircleScreen : false);
        Uri toUir = Uri.fromFile(new File(getExternalCacheDir(), "background.jpg"));
        UCrop.of(fromUri, toUir)
                .withAspectRatio(1, 1)
                .withMaxResultSize(mWatchFaceCompatInfo.screenW, mWatchFaceCompatInfo.screenH)
                .withOptions(options)
                .start(this, ACTIVITY_REQUEST_CODE_cropBackgroundPhoto);
        return toUir;
    }


    private static class AsyncTask extends android.os.AsyncTask<Runnable, Void, Object> {
        @Override
        protected Object doInBackground(Runnable... runnables) {
            for (Runnable runnable : runnables) {
                runnable.run();
            }
            return null;
        }
    }

    private void toast(CharSequence text) {
        if (mToast == null) {
            mToast = Toast.makeText(this, text, Toast.LENGTH_SHORT);
        } else {
            mToast.setText(text);
        }
        mToast.show();
    }
}